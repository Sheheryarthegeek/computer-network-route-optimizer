package com.cnro.algorithms;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Breadth-First Search (BFS) and Depth-First Search (DFS) traversals over
 * a {@link NetworkGraph}, as required by the CNRO project proposal for
 * exploring network connectivity.
 *
 * <p>Both traversals ignore edge weights (they explore the graph's
 * connectivity structure, not its costs) and visit neighbours in
 * adjacency-list insertion order, which makes the resulting visit order
 * deterministic for a given graph. Only the connected component that
 * contains the source router is visited; routers in other components are
 * reported as unreached so a disconnected network is demonstrated
 * honestly instead of being silently skipped.</p>
 *
 * <p>Complexity (adjacency-list graph with V routers and E connections):
 * BFS and DFS each run in O(V + E) time and O(V) additional space.</p>
 */
public final class GraphTraversal {

    private GraphTraversal() {
    }

    /**
     * Outcome of one traversal: the exact order in which routers were
     * first visited, the traversal tree (each visited router's parent —
     * the router it was discovered from), and the routers that were never
     * reached because they sit in a different connected component.
     */
    public static final class TraversalResult {
        private final String algorithm;
        private final String sourceId;
        private final List<String> visitOrder;
        private final Map<String, String> parentByNode;
        private final List<String> unreachedIds;
        private final int totalRouterCount;

        TraversalResult(String algorithm, String sourceId, List<String> visitOrder,
                        Map<String, String> parentByNode, List<String> unreachedIds,
                        int totalRouterCount) {
            this.algorithm = algorithm;
            this.sourceId = sourceId;
            this.visitOrder = List.copyOf(visitOrder);
            this.parentByNode = Collections.unmodifiableMap(new LinkedHashMap<>(parentByNode));
            this.unreachedIds = List.copyOf(unreachedIds);
            this.totalRouterCount = totalRouterCount;
        }

        public String getAlgorithm() {
            return algorithm;
        }

        public String getSourceId() {
            return sourceId;
        }

        /** Router IDs in first-visit order, starting with the source. */
        public List<String> getVisitOrder() {
            return visitOrder;
        }

        /** Visited router ID -> the router it was discovered from (source has no entry). */
        public Map<String, String> getParentByNode() {
            return parentByNode;
        }

        /** Routers never reached from the source (other components), in graph order. */
        public List<String> getUnreachedIds() {
            return unreachedIds;
        }

        public int getVisitedCount() {
            return visitOrder.size();
        }

        public int getTotalRouterCount() {
            return totalRouterCount;
        }

        /** True when every router in the graph was reached from the source. */
        public boolean isGraphConnected() {
            return unreachedIds.isEmpty();
        }

        /**
         * The traversal-tree edges as "parent -> child" pairs. Every pair
         * is a real connection in the graph — a node is only ever
         * discovered across an existing edge.
         */
        public List<String[]> getTreeEdges() {
            List<String[]> edges = new ArrayList<>();
            for (String nodeId : visitOrder) {
                String parent = parentByNode.get(nodeId);
                if (parent != null) {
                    edges.add(new String[]{parent, nodeId});
                }
            }
            return edges;
        }

        /** Human-readable visit order, e.g. "R1 -> R2 -> R4 -> R5 -> R3". */
        public String getVisitOrderString() {
            return String.join(" -> ", visitOrder);
        }
    }

    /**
     * Breadth-First Search from {@code sourceId}: explores the network
     * level by level using a FIFO queue, so routers are visited in order
     * of increasing hop distance from the source.
     *
     * @throws IllegalArgumentException if the graph is null or the source
     *                                  router does not exist in it
     */
    public static TraversalResult bfs(NetworkGraph graph, String sourceId) {
        requireSource(graph, sourceId);

        List<String> visitOrder = new ArrayList<>();
        Map<String, String> parentByNode = new LinkedHashMap<>();
        Set<String> visited = new LinkedHashSet<>();

        Deque<String> queue = new ArrayDeque<>();
        visited.add(sourceId);
        queue.addLast(sourceId);

        while (!queue.isEmpty()) {
            String current = queue.removeFirst();
            visitOrder.add(current);
            for (Connection connection : graph.getConnectionsFrom(current)) {
                String neighbour = connection.getDestination().getId();
                if (visited.add(neighbour)) {
                    parentByNode.put(neighbour, current);
                    queue.addLast(neighbour);
                }
            }
        }

        return buildResult("BFS", graph, sourceId, visitOrder, parentByNode, visited);
    }

    /**
     * Depth-First Search from {@code sourceId}: follows each branch as
     * deep as it goes before backtracking. Implemented recursively so the
     * visit order matches the textbook definition exactly.
     *
     * @throws IllegalArgumentException if the graph is null or the source
     *                                  router does not exist in it
     */
    public static TraversalResult dfs(NetworkGraph graph, String sourceId) {
        requireSource(graph, sourceId);

        List<String> visitOrder = new ArrayList<>();
        Map<String, String> parentByNode = new LinkedHashMap<>();
        Set<String> visited = new LinkedHashSet<>();

        dfsVisit(graph, sourceId, null, visited, visitOrder, parentByNode);

        return buildResult("DFS", graph, sourceId, visitOrder, parentByNode, visited);
    }

    private static void dfsVisit(NetworkGraph graph, String nodeId, String parentId,
                                 Set<String> visited, List<String> visitOrder,
                                 Map<String, String> parentByNode) {
        visited.add(nodeId);
        visitOrder.add(nodeId);
        if (parentId != null) {
            parentByNode.put(nodeId, parentId);
        }
        for (Connection connection : graph.getConnectionsFrom(nodeId)) {
            String neighbour = connection.getDestination().getId();
            if (!visited.contains(neighbour)) {
                dfsVisit(graph, neighbour, nodeId, visited, visitOrder, parentByNode);
            }
        }
    }

    private static TraversalResult buildResult(String algorithm, NetworkGraph graph, String sourceId,
                                               List<String> visitOrder, Map<String, String> parentByNode,
                                               Set<String> visited) {
        List<String> unreached = new ArrayList<>();
        for (Router router : graph.getRouters()) {
            if (!visited.contains(router.getId())) {
                unreached.add(router.getId());
            }
        }
        return new TraversalResult(algorithm, sourceId, visitOrder, parentByNode,
                unreached, graph.getRouterCount());
    }

    private static void requireSource(NetworkGraph graph, String sourceId) {
        if (graph == null) {
            throw new IllegalArgumentException("Graph cannot be null.");
        }
        if (sourceId == null || !graph.hasRouter(sourceId)) {
            throw new IllegalArgumentException("Source router does not exist in the graph: " + sourceId);
        }
    }
}
