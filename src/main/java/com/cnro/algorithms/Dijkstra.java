
package com.cnro.algorithms;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;

import java.util.*;

public class Dijkstra {

    public RouteResult findShortestPath(
            NetworkGraph graph,
            String sourceId,
            String destinationId) {

        // Validate the graph.
        if (graph == null) {
            throw new IllegalArgumentException(
                    "Network graph cannot be null."
            );
        }

        // Check whether both routers exist.
        Router source = graph.getRouter(sourceId);
        Router destination = graph.getRouter(destinationId);

        if (source == null || destination == null) {
            throw new IllegalArgumentException(
                    "Source or destination router does not exist."
            );
        }

        // Store the shortest known distance to each router.
        Map<String, Double> distances = new HashMap<>();

        // Store the previous router for path reconstruction.
        Map<String, String> previous = new HashMap<>();

        // Priority Queue processes the lowest-cost router first.
        PriorityQueue<NodeDistance> priorityQueue =
                new PriorityQueue<>(
                        Comparator.comparingDouble(
                                NodeDistance::getDistance
                        )
                );

        // Initialize every router with infinity.
        for (Router router : graph.getRouters()) {
            distances.put(
                    router.getId(),
                    Double.POSITIVE_INFINITY
            );
        }

        // Starting router has a distance of zero.
        distances.put(sourceId, 0.0);

        priorityQueue.add(new NodeDistance(sourceId, 0.0));

        // Main Dijkstra loop.
        while (!priorityQueue.isEmpty()) {

            NodeDistance current = priorityQueue.poll();

            String currentId = current.getRouterId();
            double currentDistance = current.getDistance();

            // Ignore outdated queue entries.
            if (currentDistance > distances.get(currentId)) {
                continue;
            }

            // Destination reached with its shortest known distance.
            if (currentId.equals(destinationId)) {
                break;
            }

            // Examine all neighboring routers.
            for (Connection connection :
                    graph.getConnectionsFrom(currentId)) {

                String neighborId =
                        connection.getDestination().getId();

                double weight = connection.getWeight();

                // Calculate the new possible distance.
                double newDistance = currentDistance + weight;

                // Update if a cheaper route is found.
                if (newDistance < distances.get(neighborId)) {

                    distances.put(neighborId, newDistance);

                    previous.put(neighborId, currentId);

                    priorityQueue.add(
                            new NodeDistance(neighborId, newDistance)
                    );
                }
            }
        }

        // If destination is unreachable, return an empty result.
        if (Double.isInfinite(distances.get(destinationId))) {
            return new RouteResult(
                    Collections.emptyList(),
                    Double.POSITIVE_INFINITY
            );
        }

        // Reconstruct the shortest path.
        List<Router> path = new ArrayList<>();

        String currentId = destinationId;

        while (currentId != null) {

            path.add(graph.getRouter(currentId));

            currentId = previous.get(currentId);
        }

        // Reverse because reconstruction starts at destination.
        Collections.reverse(path);

        return new RouteResult(
                path,
                distances.get(destinationId)
        );
    }

    // Stores a router and its current distance for the Priority Queue.
    private static class NodeDistance {

        private final String routerId;
        private final double distance;

        public NodeDistance(String routerId, double distance) {
            this.routerId = routerId;
            this.distance = distance;
        }

        public String getRouterId() {
            return routerId;
        }

        public double getDistance() {
            return distance;
        }
    }
}
