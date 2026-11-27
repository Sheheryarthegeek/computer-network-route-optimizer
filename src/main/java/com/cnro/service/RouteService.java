package com.cnro.service;

import com.cnro.algorithms.AlternativeRoutes;
import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.RouteResult;
import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.RouteRecord;
import com.cnro.storage.LocalStorage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Core routing domain service managing graph models, shortest-path calculation,
 * alternative route discovery, and history synchronization.
 */
public class RouteService {

    private final Dijkstra dijkstra = new Dijkstra();
    private final AlternativeRoutes alternativeRoutes = new AlternativeRoutes();
    private final LocalStorage localStorage;

    private NetworkGraph activeGraph;
    private String networkContextName;

    private RouteResult currentRoute;
    private List<RouteResult> currentAlternatives = Collections.emptyList();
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

    public void setGraph(NetworkGraph graph, String contextName) {
        if (graph == null) return;
        this.activeGraph = graph;
        this.networkContextName = contextName != null ? contextName : "Custom Topology";
        this.currentRoute = null;
        this.currentAlternatives = Collections.emptyList();
        notifyGraphChanged();
    }

    public void resetToSampleNetwork() {
        setGraph(SampleNetwork.createNetwork(), "Sample Network (5 Nodes)");
    }

    /**
     * Calculates the optimal shortest path and up to 3 alternative paths.
     */
    public RouteResult calculateRoute(String sourceId, String destinationId) {
        if (activeGraph == null) {
            throw new IllegalStateException("No active network graph configured.");
        }

        RouteResult result = dijkstra.findShortestPath(activeGraph, sourceId, destinationId);
        this.currentRoute = result;

        if (result.isRouteFound()) {
            this.currentAlternatives = alternativeRoutes.findKShortestPaths(activeGraph, sourceId, destinationId, 3);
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
        } else {
            this.currentAlternatives = Collections.emptyList();
        }

        notifyRouteChanged();
        return result;
    }

    public RouteResult getCurrentRoute() {
        return currentRoute;
    }

    public void setCurrentRoute(RouteResult route) {
        this.currentRoute = route;
        notifyRouteChanged();
    }

    public List<RouteResult> getCurrentAlternatives() {
        return currentAlternatives;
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
