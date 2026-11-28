package com.cnro.algorithms;

import com.cnro.model.Router;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Encapsulates the outcome of a shortest-path or alternative route calculation.
 */
public class RouteResult {

    private final List<Router> path;
    private final double totalCost;
    private final String algorithm;
    private final int rank;
    private final double costDeltaPercent;

    public RouteResult(List<Router> path, double totalCost) {
        this(path, totalCost, "Dijkstra", 1, 0.0);
    }

    public RouteResult(List<Router> path, double totalCost, String algorithm, int rank, double costDeltaPercent) {
        this.path = path != null ? List.copyOf(path) : Collections.emptyList();
        this.totalCost = totalCost;
        this.algorithm = algorithm != null ? algorithm : "Dijkstra";
        this.rank = rank;
        this.costDeltaPercent = costDeltaPercent;
    }

    public List<Router> getPath() {
        return path;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public int getHopCount() {
        return Math.max(0, path.size() - 1);
    }

    public boolean isRouteFound() {
        return !path.isEmpty() && !Double.isInfinite(totalCost);
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public int getRank() {
        return rank;
    }

    public double getCostDeltaPercent() {
        return costDeltaPercent;
    }

    /**
     * Formats path as human-readable string: "R1 -> R2 -> R3".
     */
    public String getPathString() {
        if (!isRouteFound()) {
            return "No route found";
        }
        return path.stream().map(Router::getId).collect(Collectors.joining(" -> "));
    }

    public String getPathDescription() {
        return getPathString();
    }

    public static RouteResult notFound(String algorithm) {
        return new RouteResult(Collections.emptyList(), Double.POSITIVE_INFINITY, algorithm, 0, 0.0);
    }

    @Override
    public String toString() {
        if (!isRouteFound()) {
            return "No route found (" + algorithm + ")";
        }
        return "Route #" + rank + ": " + getPathString()
                + " | Cost: " + String.format("%.2f", totalCost)
                + " | Hops: " + getHopCount()
                + " | Algorithm: " + algorithm;
    }
}
