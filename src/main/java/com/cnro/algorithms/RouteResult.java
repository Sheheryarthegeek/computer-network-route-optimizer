
package com.cnro.algorithms;

import com.cnro.model.Router;

import java.util.List;

public class RouteResult {

    private final List<Router> path;
    private final double totalCost;

    public RouteResult(List<Router> path, double totalCost) {
        this.path = List.copyOf(path);
        this.totalCost = totalCost;
    }

    // Returns the routers in the calculated route.
    public List<Router> getPath() {
        return path;
    }

    // Returns the total cost of the route.
    public double getTotalCost() {
        return totalCost;
    }

    // Returns the number of connections in the route.
    public int getHopCount() {
        return Math.max(0, path.size() - 1);
    }

    // Checks whether a route was found.
    public boolean isRouteFound() {
        return !path.isEmpty();
    }

    @Override
    public String toString() {

        if (!isRouteFound()) {
            return "No route found.";
        }

        return "Route: " + path
                + " | Total Cost: " + totalCost
                + " | Hops: " + getHopCount();
    }
}
