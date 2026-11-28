package com.cnro.graph;

import com.cnro.model.Router;
import com.cnro.network.IpIntelligence;
import com.cnro.network.IpIntelligenceService;
import com.cnro.network.NetworkMeasurement;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds a dynamic NetworkGraph from observed traceroute hop measurements.
 * <p>
 * Scientific Note: Traceroute RTT reflects cumulative round-trip time from the probing host
 * to the intermediate router. Edge weights in this generated graph represent "estimated link cost"
 * derived from incremental RTT changes, rather than direct physical link latency.
 */
public class DynamicGraphBuilder {

    private final IpIntelligenceService intelligenceService;

    public DynamicGraphBuilder() {
        this(new IpIntelligenceService());
    }

    public DynamicGraphBuilder(IpIntelligenceService intelligenceService) {
        this.intelligenceService = intelligenceService;
    }

    /**
     * Builds a NetworkGraph connecting strictly consecutive responding hops.
     *
     * @param hops Discovered hop measurements from a traceroute probe.
     * @return Generated live NetworkGraph topology.
     */
    public NetworkGraph build(List<NetworkMeasurement.Hop> hops) {
        NetworkGraph graph = new NetworkGraph();
        if (hops == null || hops.isEmpty()) {
            return graph;
        }

        // Map hop number -> router ID
        Map<Integer, String> hopRouterIds = new HashMap<>();

        // 1. Add vertex for each responding hop
        for (NetworkMeasurement.Hop hop : hops) {
            if (!hop.hasResponded() || hop.getIpAddress() == null || hop.getIpAddress().equals("No response")) {
                continue;
            }

            String routerId = "H" + hop.getHopNumber();
            IpIntelligence intel = intelligenceService.getIntelligence(hop.getIpAddress(), hop.getHopNumber());
            String routerName = intel.getFriendlyLabel();

            if (graph.getRouter(routerId) == null) {
                // simulated = false for real live probed routers
                Router router = new Router(routerId, routerName, hop.getIpAddress(), false, intel);
                graph.addRouter(router);
            }

            hopRouterIds.put(hop.getHopNumber(), routerId);
        }

        // 2. Connect strictly consecutive responding hops (hop N and hop N+1)
        // If an intermediate hop timed out, we NEVER invent an edge across the gap.
        for (int i = 0; i < hops.size() - 1; i++) {
            NetworkMeasurement.Hop currentHop = hops.get(i);
            NetworkMeasurement.Hop nextHop = hops.get(i + 1);

            // Both must have responded and must be strictly consecutive in hop sequence
            if (!currentHop.hasResponded() || !nextHop.hasResponded()) {
                continue;
            }

            if (nextHop.getHopNumber() != currentHop.getHopNumber() + 1) {
                continue; // Gap detected; skip cross-gap link
            }

            String sourceId = hopRouterIds.get(currentHop.getHopNumber());
            String destId = hopRouterIds.get(nextHop.getHopNumber());

            if (sourceId == null || destId == null || sourceId.equals(destId)) {
                continue;
            }

            double prevRtt = currentHop.getLatencyMs();
            double currRtt = nextHop.getLatencyMs();

            if (prevRtt < 0 || currRtt < 0) {
                continue;
            }

            // Estimated link cost: RTT delta or minimum floor cost of 0.5 ms
            double delta = currRtt - prevRtt;
            double estimatedCost = delta > 0 ? Math.max(0.5, delta) : 1.0;

            if (!graph.hasConnection(sourceId, destId)) {
                graph.addConnection(sourceId, destId, Math.round(estimatedCost * 100.0) / 100.0);
            }
        }

        return graph;
    }
}
