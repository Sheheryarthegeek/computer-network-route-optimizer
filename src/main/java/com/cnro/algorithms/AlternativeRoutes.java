
package com.cnro.algorithms;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;

import java.util.*;

public class AlternativeRoutes {

    private final Dijkstra dijkstra = new Dijkstra();

    /**
     * Finds up to k shortest loopless routes between two routers.
     */
    public List<RouteResult> findKShortestPaths(
            NetworkGraph graph,
            String sourceId,
            String destinationId,
            int k) {

        if (graph == null) {
            throw new IllegalArgumentException(
                    "Network graph cannot be null."
            );
        }

        if (graph.getRouter(sourceId) == null ||
                graph.getRouter(destinationId) == null) {
            throw new IllegalArgumentException(
                    "Source or destination router does not exist."
            );
        }

        if (k < 1) {
            throw new IllegalArgumentException(
                    "The number of routes must be at least 1."
            );
        }

        // A stores the accepted shortest routes.
        List<RouteResult> acceptedRoutes = new ArrayList<>();

        // B stores alternative routes waiting to be considered.
        PriorityQueue<RouteResult> candidates =
                new PriorityQueue<>(
                        Comparator.comparingDouble(
                                RouteResult::getTotalCost
                        )
                );

        // Prevent the same route from being added more than once.
        Set<String> knownRoutes = new HashSet<>();

        // Find the first shortest route using Dijkstra.
        RouteResult shortestRoute =
                dijkstra.findShortestPath(
                        graph,
                        sourceId,
                        destinationId
                );

        if (shortestRoute.getPath().isEmpty()) {
            return acceptedRoutes;
        }

        acceptedRoutes.add(shortestRoute);
        knownRoutes.add(createRouteKey(shortestRoute.getPath()));

        // Generate the remaining k - 1 routes.
        for (int routeIndex = 1;
             routeIndex < k;
             routeIndex++) {

            RouteResult previousRoute =
                    acceptedRoutes.get(routeIndex - 1);

            List<Router> previousPath =
                    previousRoute.getPath();

            // Try every router in the previous route as a spur point.
            for (int spurIndex = 0;
                 spurIndex < previousPath.size() - 1;
                 spurIndex++) {

                Router spurRouter = previousPath.get(spurIndex);

                // Root path: source up to the spur router.
                List<Router> rootPath = new ArrayList<>(
                        previousPath.subList(0, spurIndex + 1)
                );

                Set<EdgeKey> bannedEdges = new HashSet<>();

                // Temporarily remove connections used by accepted
                // routes that share the same root path.
                for (RouteResult accepted : acceptedRoutes) {

                    List<Router> acceptedPath =
                            accepted.getPath();

                    if (acceptedPath.size() > spurIndex &&
                            hasSameRoot(
                                    acceptedPath,
                                    rootPath
                            )) {

                        Router from = acceptedPath.get(spurIndex);
                        Router to = acceptedPath.get(spurIndex + 1);

                        bannedEdges.add(
                                new EdgeKey(from.getId(), to.getId())
                        );
                    }
                }

                // Temporarily remove earlier root routers so that
                // the new route cannot contain a loop.
                Set<String> bannedRouters = new HashSet<>();

                for (int i = 0; i < spurIndex; i++) {
                    bannedRouters.add(
                            rootPath.get(i).getId()
                    );
                }

                // Build a temporary graph without the banned items.
                NetworkGraph temporaryGraph =
                        createTemporaryGraph(
                                graph,
                                bannedRouters,
                                bannedEdges
                        );

                // Find a route from the spur router to the destination.
                RouteResult spurRoute =
                        dijkstra.findShortestPath(
                                temporaryGraph,
                                spurRouter.getId(),
                                destinationId
                        );

                if (spurRoute.getPath().isEmpty()) {
                    continue;
                }

                // Combine root path and spur path.
                List<Router> totalPath = new ArrayList<>(rootPath);

                List<Router> spurPath = spurRoute.getPath();

                // Skip the first spur router because it is already
                // present at the end of the root path.
                totalPath.addAll(
                        spurPath.subList(1, spurPath.size())
                );

                String routeKey = createRouteKey(totalPath);

                if (!knownRoutes.contains(routeKey)) {

                    double totalCost =
                            calculatePathCost(graph, totalPath);

                    RouteResult candidate =
                            new RouteResult(totalPath, totalCost);

                    candidates.add(candidate);
                    knownRoutes.add(routeKey);
                }
            }

            // No more alternative routes are available.
            if (candidates.isEmpty()) {
                break;
            }

            // The lowest-cost candidate becomes the next accepted route.
            acceptedRoutes.add(candidates.poll());
        }

        return Collections.unmodifiableList(acceptedRoutes);
    }

    /**
     * Checks whether two paths share the same root prefix.
     */
    private boolean hasSameRoot(
            List<Router> path,
            List<Router> rootPath) {

        if (path.size() < rootPath.size()) {
            return false;
        }

        for (int i = 0; i < rootPath.size(); i++) {

            if (!path.get(i).getId().equals(
                    rootPath.get(i).getId())) {
                return false;
            }
        }

        return true;
    }

    /**
     * Creates a temporary graph while excluding selected routers
     * and connections.
     */
    private NetworkGraph createTemporaryGraph(
            NetworkGraph originalGraph,
            Set<String> bannedRouters,
            Set<EdgeKey> bannedEdges) {

        NetworkGraph temporaryGraph = new NetworkGraph();

        // Copy routers except those temporarily excluded.
        for (Router router : originalGraph.getRouters()) {

            if (!bannedRouters.contains(router.getId())) {
                temporaryGraph.addRouter(router);
            }
        }

        // Copy connections except excluded connections.
        for (Connection connection :
                originalGraph.getAllConnections()) {

            String sourceId =
                    connection.getSource().getId();

            String destinationId =
                    connection.getDestination().getId();

            EdgeKey edgeKey =
                    new EdgeKey(sourceId, destinationId);

            if (!bannedEdges.contains(edgeKey) &&
                    !bannedRouters.contains(sourceId) &&
                    !bannedRouters.contains(destinationId)) {

                temporaryGraph.addConnection(
                        sourceId,
                        destinationId,
                        connection.getWeight()
                );
            }
        }

        return temporaryGraph;
    }

    /**
     * Calculates the total cost of a complete route
     * using the original network.
     */
    private double calculatePathCost(
            NetworkGraph graph,
            List<Router> path) {

        double totalCost = 0.0;

        for (int i = 0; i < path.size() - 1; i++) {

            String currentId = path.get(i).getId();
            String nextId = path.get(i + 1).getId();

            boolean connectionFound = false;

            for (Connection connection :
                    graph.getConnectionsFrom(currentId)) {

                if (connection.getDestination().getId()
                        .equals(nextId)) {

                    totalCost += connection.getWeight();
                    connectionFound = true;
                    break;
                }
            }

            if (!connectionFound) {
                throw new IllegalStateException(
                        "Connection not found between " +
                        currentId + " and " + nextId
                );
            }
        }

        return totalCost;
    }

    /**
     * Creates a unique representation of a route.
     */
    private String createRouteKey(List<Router> path) {

        StringBuilder key = new StringBuilder();

        for (Router router : path) {
            key.append(router.getId()).append("->");
        }

        return key.toString();
    }

    /**
     * Represents an undirected connection.
     * R1-R2 and R2-R1 are treated as the same connection.
     */
    private static class EdgeKey {

        private final String first;
        private final String second;

        public EdgeKey(String routerA, String routerB) {

            if (routerA.compareTo(routerB) <= 0) {
                first = routerA;
                second = routerB;
            } else {
                first = routerB;
                second = routerA;
            }
        }

        @Override
        public boolean equals(Object object) {

            if (this == object) {
                return true;
            }

            if (!(object instanceof EdgeKey)) {
                return false;
            }

            EdgeKey other = (EdgeKey) object;

            return first.equals(other.first) &&
                    second.equals(other.second);
        }

        @Override
        public int hashCode() {
            return Objects.hash(first, second);
        }
    }
}
