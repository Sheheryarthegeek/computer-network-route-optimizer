package com.cnro.service;

import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.RouteResult;
import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.RouteRecord;
import com.cnro.model.Router;
import com.cnro.storage.LocalStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Core routing domain service managing graph models, shortest-path calculation,
 * and history synchronization.
 */
public class RouteService {

    private final Dijkstra dijkstra = new Dijkstra();
    private final LocalStorage localStorage;

    private NetworkGraph activeGraph;
    private String networkContextName;

    private RouteResult currentRoute;
    private int sessionCalculationCount = 0;

    private final List<Runnable> graphChangeListeners = new ArrayList<>();
    private final List<Runnable> routeChangeListeners = new ArrayList<>();

    public RouteService(LocalStorage localStorage) {
        this.localStorage = localStorage;
        this.activeGraph = SampleNetwork.createNetwork();
        this.networkContextName = "Sample Network (5 Nodes)";
    }

    public NetworkGraph getActiveGraph() {
        return activeGraph;
    }

    public String getNetworkContextName() {
        return networkContextName;
    }

    public RouteResult getLastRoute() {
        return currentRoute;
    }

    public void setGraph(NetworkGraph graph, String contextName) {
        if (graph == null) return;
        this.activeGraph = graph;
        this.networkContextName = contextName != null ? contextName : "Custom Topology";
        this.currentRoute = null;
        notifyGraphChanged();
    }

    /** Backwards-compatible alias used by the Simulator page. */
    public void setActiveGraph(NetworkGraph graph, String contextName) {
        setGraph(graph, contextName);
    }

    public void resetToSampleNetwork() {
        setGraph(SampleNetwork.createNetwork(), "Sample Network (5 Nodes)");
    }

    /**
     * Calculates the optimal shortest path using Dijkstra's algorithm.
     */
    public RouteResult calculateRoute(String sourceId, String destinationId) {
        if (activeGraph == null) {
            throw new IllegalStateException("No active network graph configured.");
        }

        RouteResult result = dijkstra.findShortestPath(activeGraph, sourceId, destinationId);
        this.currentRoute = result;

        if (result.isRouteFound()) {
            this.sessionCalculationCount++;

            // Record to persistent storage
            if (localStorage != null) {
                RouteRecord record = RouteRecord.fromRoute(
                        sourceId,
                        destinationId,
                        result.getPathString(),
                        result.getTotalCost(),
                        result.getHopCount(),
                        result.getAlgorithm(),
                        networkContextName
                );
                localStorage.appendRoute(record);
            }
        }

        notifyRouteChanged();
        return result;
    }

    /**
     * Splits a stored path string ("R1 -> R2 -> R5") into router IDs.
     */
    public static List<String> parsePathText(String pathText) {
        List<String> ids = new ArrayList<>();
        if (pathText == null || pathText.isBlank()) {
            return ids;
        }
        for (String part : pathText.split("->")) {
            String id = part.trim();
            if (!id.isEmpty()) {
                ids.add(id);
            }
        }
        return ids;
    }

    /**
     * Restores a historical route record as the current route so it can be
     * visualized again. Succeeds only when every router of the stored path
     * still exists in the active graph and every consecutive pair is still
     * connected; the cost is recomputed from the CURRENT graph's edge
     * weights rather than trusting the stored figure, which may predate
     * topology edits.
     *
     * @return the restored route, or empty if it cannot be restored
     * faithfully on the active graph.
     */
    public Optional<RouteResult> restoreRoute(RouteRecord record) {
        if (record == null || activeGraph == null) {
            return Optional.empty();
        }
        List<String> ids = parsePathText(record.getPathText());
        if (ids.isEmpty()) {
            return Optional.empty();
        }

        List<Router> path = new ArrayList<>();
        for (String id : ids) {
            Router router = activeGraph.getRouter(id);
            if (router == null) {
                return Optional.empty();
            }
            path.add(router);
        }

        double cost = 0.0;
        for (int i = 0; i < path.size() - 1; i++) {
            String from = path.get(i).getId();
            String to = path.get(i + 1).getId();
            Double weight = null;
            for (Connection c : activeGraph.getConnectionsFrom(from)) {
                if (c.getDestination().getId().equals(to)) {
                    weight = c.getWeight();
                    break;
                }
            }
            if (weight == null) {
                return Optional.empty();
            }
            cost += weight;
        }

        RouteResult restored = new RouteResult(
                path, cost, record.getAlgorithm() + " (restored)", 1, 0.0);
        this.currentRoute = restored;
        notifyRouteChanged();
        return Optional.of(restored);
    }

    public RouteResult getCurrentRoute() {
        return currentRoute;
    }

    public void setCurrentRoute(RouteResult route) {
        this.currentRoute = route;
        notifyRouteChanged();
    }

    public int getSessionCalculationCount() {
        return sessionCalculationCount;
    }

    public void addGraphChangeListener(Runnable listener) {
        if (listener != null) graphChangeListeners.add(listener);
    }

    public void addRouteChangeListener(Runnable listener) {
        if (listener != null) routeChangeListeners.add(listener);
    }

    private void notifyGraphChanged() {
        for (Runnable r : graphChangeListeners) {
            try {
                r.run();
            } catch (Exception ignored) {
            }
        }
    }

    private void notifyRouteChanged() {
        for (Runnable r : routeChangeListeners) {
            try {
                r.run();
            } catch (Exception ignored) {
            }
        }
    }
}
