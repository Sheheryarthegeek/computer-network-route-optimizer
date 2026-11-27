package com.cnro.algorithms;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;

import java.util.*;

/**
 * Yen's K-Shortest Loopless Paths Algorithm.
 * Computes up to k distinct, ranked alternative routes between source and destination.
 */
public class AlternativeRoutes {

    private final Dijkstra dijkstra = new Dijkstra();

    /**
     * Finds up to k shortest loopless routes between two routers.
     *
     * @param graph         The network graph topology.
     * @param sourceId      Identifier of source router.
     * @param destinationId Identifier of destination router.
     * @param k             Maximum number of alternative routes to discover (must be >= 1).
     * @return Ordered list of alternative RouteResult objects ranked from best to kth.
     */
    public List<RouteResult> findKShortestPaths(
            NetworkGraph graph,
            String sourceId,
            String destinationId,
            int k) {

        if (graph == null) {
            throw new IllegalArgumentException("Network graph cannot be null.");
        }

        if (sourceId == null || destinationId == null) {
            throw new IllegalArgumentException("Source and destination router IDs cannot be null.");
        }

        if (graph.getRouter(sourceId) == null || graph.getRouter(destinationId) == null) {
            throw new IllegalArgumentException("Source or destination router does not exist in graph.");
        }

        if (k < 1) {
            throw new IllegalArgumentException("The number of routes requested (k) must be at least 1.");
        }

        if (sourceId.equals(destinationId)) {
            Router r = graph.getRouter(sourceId);
            return List.of(new RouteResult(List.of(r), 0.0, "Dijkstra", 1, 0.0));
        }

        // A: stores accepted shortest routes
        List<RouteResult> acceptedRoutes = new ArrayList<>();

        // B: min-heap candidate routes waiting for consideration
        PriorityQueue<RouteResult> candidates = new PriorityQueue<>(
                Comparator.comparingDouble(RouteResult::getTotalCost)
        );

        // Deduplicate generated candidate routes
        Set<String> knownRoutes = new HashSet<>();

        // 1. Find optimal shortest route via Dijkstra
        RouteResult optimalRoute = dijkstra.findShortestPath(graph, sourceId, destinationId);

        if (!optimalRoute.isRouteFound()) {
            return Collections.emptyList();
        }

        acceptedRoutes.add(new RouteResult(optimalRoute.getPath(), optimalRoute.getTotalCost(), "Yen's K-Shortest", 1, 0.0));
        knownRoutes.add(createRouteKey(optimalRoute.getPath()));

        final double baseOptimalCost = optimalRoute.getTotalCost();

        // 2. Discover remaining (k - 1) alternative routes
        for (int routeIndex = 1; routeIndex < k; routeIndex++) {
            RouteResult previousRoute = acceptedRoutes.get(routeIndex - 1);
            List<Router> previousPath = previousRoute.getPath();

            // Iterate through every router in previous route as a spur node (except destination)
            for (int spurIndex = 0; spurIndex < previousPath.size() - 1; spurIndex++) {
                Router spurRouter = previousPath.get(spurIndex);

                // Root path: source up to spur router (inclusive)
                List<Router> rootPath = new ArrayList<>(previousPath.subList(0, spurIndex + 1));

                Set<EdgeKey> bannedEdges = new HashSet<>();

                // Ban edges used by previously accepted routes sharing the identical root path
                for (RouteResult accepted : acceptedRoutes) {
                    List<Router> acceptedPath = accepted.getPath();
                    if (acceptedPath.size() > spurIndex && hasSameRoot(acceptedPath, rootPath)) {
                        Router from = acceptedPath.get(spurIndex);
                        Router to = acceptedPath.get(spurIndex + 1);
                        bannedEdges.add(new EdgeKey(from.getId(), to.getId()));
                    }
                }

                // Ban preceding root nodes to guarantee loopless property
                Set<String> bannedRouters = new HashSet<>();
                for (int i = 0; i < spurIndex; i++) {
                    bannedRouters.add(rootPath.get(i).getId());
                }

                // Temporary subgraph without banned nodes and edges
                NetworkGraph temporaryGraph = createTemporaryGraph(graph, bannedRouters, bannedEdges);

                // Shortest spur path from spur router to destination
                if (temporaryGraph.getRouter(spurRouter.getId()) != null &&
                    temporaryGraph.getRouter(destinationId) != null) {

                    RouteResult spurRoute = dijkstra.findShortestPath(
                            temporaryGraph, spurRouter.getId(), destinationId
                    );

                    if (spurRoute.isRouteFound()) {
                        // Concatenate root path and spur path
                        List<Router> totalPath = new ArrayList<>(rootPath);
                        List<Router> spurPath = spurRoute.getPath();
                        totalPath.addAll(spurPath.subList(1, spurPath.size()));

                        String routeKey = createRouteKey(totalPath);
                        if (!knownRoutes.contains(routeKey)) {
                            double totalCost = calculatePathCost(graph, totalPath);
                            double delta = baseOptimalCost > 0 ? ((totalCost - baseOptimalCost) / baseOptimalCost) * 100.0 : 0.0;
                            candidates.add(new RouteResult(totalPath, totalCost, "Yen's K-Shortest", acceptedRoutes.size() + 1, delta));
                            knownRoutes.add(routeKey);
                        }
                    }
                }
            }

            if (candidates.isEmpty()) {
                break; // No more loopless paths exist
            }

            RouteResult bestCandidate = candidates.poll();
            acceptedRoutes.add(new RouteResult(
                    bestCandidate.getPath(),
                    bestCandidate.getTotalCost(),
                    "Yen's K-Shortest",
                    acceptedRoutes.size() + 1,
                    bestCandidate.getCostDeltaPercent()
            ));
        }

        return Collections.unmodifiableList(acceptedRoutes);
    }

    private boolean hasSameRoot(List<Router> path, List<Router> rootPath) {
        if (path.size() < rootPath.size()) {
            return false;
        }
        for (int i = 0; i < rootPath.size(); i++) {
            if (!path.get(i).getId().equals(rootPath.get(i).getId())) {
                return false;
            }
        }
        return true;
    }

    private NetworkGraph createTemporaryGraph(
            NetworkGraph originalGraph,
            Set<String> bannedRouters,
            Set<EdgeKey> bannedEdges) {

        NetworkGraph temporaryGraph = new NetworkGraph();

        for (Router router : originalGraph.getRouters()) {
            if (!bannedRouters.contains(router.getId())) {
                temporaryGraph.addRouter(new Router(router.getId(), router.getName(), router.getIpAddress()));
            }
        }

        for (Connection connection : originalGraph.getAllConnections()) {
            String sourceId = connection.getSource().getId();
            String destinationId = connection.getDestination().getId();
            EdgeKey edgeKey = new EdgeKey(sourceId, destinationId);

            if (!bannedEdges.contains(edgeKey) &&
                !bannedRouters.contains(sourceId) &&
                !bannedRouters.contains(destinationId)) {

                temporaryGraph.addConnection(sourceId, destinationId, connection.getWeight());
            }
        }

        return temporaryGraph;
    }

    private double calculatePathCost(NetworkGraph graph, List<Router> path) {
        double totalCost = 0.0;
        for (int i = 0; i < path.size() - 1; i++) {
            String currentId = path.get(i).getId();
            String nextId = path.get(i + 1).getId();
            boolean found = false;

            for (Connection c : graph.getConnectionsFrom(currentId)) {
                if (c.getDestination().getId().equals(nextId)) {
                    totalCost += c.getWeight();
                    found = true;
                    break;
                }
            }

            if (!found) {
                throw new IllegalStateException("Link missing between " + currentId + " and " + nextId);
            }
        }
        return totalCost;
    }

    private String createRouteKey(List<Router> path) {
        StringBuilder key = new StringBuilder();
        for (Router r : path) {
            key.append(r.getId()).append("->");
        }
        return key.toString();
    }

    private static class EdgeKey {
        private final String first;
        private final String second;

        public EdgeKey(String a, String b) {
            if (a.compareTo(b) <= 0) {
                first = a;
                second = b;
            } else {
                first = b;
                second = a;
            }
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof EdgeKey other)) return false;
            return first.equals(other.first) && second.equals(other.second);
        }

        @Override
        public int hashCode() {
            return Objects.hash(first, second);
        }
    }
}
