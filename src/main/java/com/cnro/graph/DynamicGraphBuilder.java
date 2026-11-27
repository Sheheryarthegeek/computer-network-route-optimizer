
package com.cnro.graph;

import com.cnro.model.Router;
import com.cnro.network.NetworkMeasurement;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DynamicGraphBuilder {

    public NetworkGraph build(List<NetworkMeasurement.Hop> hops) {

        NetworkGraph graph = new NetworkGraph();

        Map<Integer, String> routerIds = new HashMap<>();

        // Create a node for every responding hop.
        for (NetworkMeasurement.Hop hop : hops) {

            if (!hop.hasResponded()
                    || hop.getIpAddress() == null
                    || hop.getIpAddress().equals("No response")) {
                continue;
            }

            String routerId =
                    "IP_" + hop.getIpAddress().replace('.', '_');

            if (graph.getRouter(routerId) == null) {

                graph.addRouter(
                        new Router(routerId, hop.getIpAddress())
                );
            }

            routerIds.put(hop.getHopNumber(), routerId);
        }

        // Connect consecutive responding hops.
        for (int i = 1; i < hops.size(); i++) {

            NetworkMeasurement.Hop previous = hops.get(i - 1);
        NetworkMeasurement.Hop current = hops.get(i);

            if (!previous.hasResponded()
                    || !current.hasResponded()) {
                continue;
            }

            String sourceId =
                    routerIds.get(previous.getHopNumber());

            String destinationId =
                    routerIds.get(current.getHopNumber());

            if (sourceId == null || destinationId == null
                    || sourceId.equals(destinationId)) {
                continue;
            }

            double previousRtt = previous.getLatencyMs();
            double currentRtt = current.getLatencyMs();

            if (previousRtt < 0 || currentRtt < 0) {
                continue;
            }

            // Non-negative estimated cost.
            double estimatedCost =
                    Math.max(0.1, Math.abs(currentRtt - previousRtt));

            graph.addConnection(
                    sourceId,
                    destinationId,
                    estimatedCost
            );
        }

        return graph;
    }
}
