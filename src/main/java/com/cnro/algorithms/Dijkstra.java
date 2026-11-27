package com.cnro.algorithms;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;

import java.util.*;

/**
 * Dijkstra's Single-Source Shortest Path Algorithm for weighted graphs.
 * Employs a Min-PriorityQueue for O((V + E) log V) time complexity.
 */
public class Dijkstra {

    public RouteResult findShortestPath(NetworkGraph graph, String sourceId, String destinationId) {
        if (graph == null) {
            throw new IllegalArgumentException("Network graph cannot be null.");
        }

        if (sourceId == null || destinationId == null) {
            throw new IllegalArgumentException("Source and destination router IDs cannot be null.");
        }

        Router source = graph.getRouter(sourceId);
        Router destination = graph.getRouter(destinationId);

        if (source == null || destination == null) {
            throw new IllegalArgumentException(
                    "Source or destination router does not exist in graph (source: " + sourceId + ", dest: " + destinationId + ")."
            );
        }

        // Trivial case: source is same as destination
        if (sourceId.equals(destinationId)) {
            return new RouteResult(List.of(source), 0.0, "Dijkstra", 1, 0.0);
        }

        // Minimum known distance from source to each router ID
        Map<String, Double> distances = new HashMap<>();

        // Predecessor router mapping for path reconstruction
        Map<String, String> previous = new HashMap<>();

        // Min-PriorityQueue ordered by distance from source
        PriorityQueue<NodeDistance> pq = new PriorityQueue<>(Comparator.comparingDouble(NodeDistance::getDistance));

        // Initialize all distances to positive infinity
        for (Router r : graph.getRouters()) {
            distances.put(r.getId(), Double.POSITIVE_INFINITY);
        }

        distances.put(sourceId, 0.0);
        pq.add(new NodeDistance(sourceId, 0.0));

        while (!pq.isEmpty()) {
            NodeDistance current = pq.poll();
            String currentId = current.getRouterId();
            double currentDistance = current.getDistance();

            // Skip stale priority queue entries
            if (currentDistance > distances.get(currentId)) {
                continue;
            }

            // Early exit if destination is reached
            if (currentId.equals(destinationId)) {
                break;
            }

            // Relax all outgoing edges
            for (Connection connection : graph.getConnectionsFrom(currentId)) {
                String neighborId = connection.getDestination().getId();
                double weight = connection.getWeight();
                double newDist = currentDistance + weight;

                if (newDist < distances.get(neighborId)) {
                    distances.put(neighborId, newDist);
                    previous.put(neighborId, currentId);
                    pq.add(new NodeDistance(neighborId, newDist));
                }
            }
        }

        // Destination unreachable
        double finalCost = distances.get(destinationId);
        if (Double.isInfinite(finalCost)) {
            return RouteResult.notFound("Dijkstra");
        }

        // Reconstruct path backward from destination to source
        List<Router> path = new ArrayList<>();
        String curr = destinationId;
        while (curr != null) {
            path.add(graph.getRouter(curr));
            curr = previous.get(curr);
        }
        Collections.reverse(path);

        return new RouteResult(path, finalCost, "Dijkstra", 1, 0.0);
    }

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
