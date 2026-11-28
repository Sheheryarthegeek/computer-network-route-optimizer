package com.cnro.algorithms;

import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the proposal-required BFS and DFS connectivity traversals.
 * Expected orders are deterministic: neighbours are explored in
 * adjacency-list insertion order. For the sample network the adjacency
 * lists are R1:[R2,R4,R5], R2:[R1,R3,R4], R3:[R2,R5], R4:[R5,R1,R2],
 * R5:[R3,R4,R1] (from SampleNetwork's connection insertion sequence).
 */
@DisplayName("Graph Traversal Tests (BFS & DFS — proposal requirements 6 & 7)")
public class GraphTraversalTest {

    @Test
    @DisplayName("BFS from R1 visits the sample network level by level")
    public void testBfsOrderSampleNetwork() {
        GraphTraversal.TraversalResult result =
                GraphTraversal.bfs(SampleNetwork.createNetwork(), "R1");

        assertEquals(List.of("R1", "R2", "R4", "R5", "R3"), result.getVisitOrder());
        assertEquals("R1 -> R2 -> R4 -> R5 -> R3", result.getVisitOrderString());
        assertEquals(5, result.getVisitedCount());
        assertTrue(result.isGraphConnected());
        assertTrue(result.getUnreachedIds().isEmpty());
        assertEquals("BFS", result.getAlgorithm());
    }

    @Test
    @DisplayName("BFS parent map records the discovery tree")
    public void testBfsParents() {
        GraphTraversal.TraversalResult result =
                GraphTraversal.bfs(SampleNetwork.createNetwork(), "R1");
        Map<String, String> parents = result.getParentByNode();

        assertFalse(parents.containsKey("R1"), "The source has no parent");
        assertEquals("R1", parents.get("R2"));
        assertEquals("R1", parents.get("R4"));
        assertEquals("R1", parents.get("R5"));
        assertEquals("R2", parents.get("R3"));
    }

    @Test
    @DisplayName("BFS discovers routers in non-decreasing hop distance from the source")
    public void testBfsLevelProperty() {
        GraphTraversal.TraversalResult result =
                GraphTraversal.bfs(SampleNetwork.createNetwork(), "R1");

        int previousDepth = -1;
        for (String nodeId : result.getVisitOrder()) {
            int depth = 0;
            String cursor = nodeId;
            while (result.getParentByNode().containsKey(cursor)) {
                cursor = result.getParentByNode().get(cursor);
                depth++;
            }
            assertTrue(depth >= previousDepth,
                    "BFS visit order must respect levels: " + nodeId + " at depth " + depth);
            previousDepth = depth;
        }
    }

    @Test
    @DisplayName("DFS from R1 dives depth-first along the first branch")
    public void testDfsOrderSampleNetwork() {
        GraphTraversal.TraversalResult result =
                GraphTraversal.dfs(SampleNetwork.createNetwork(), "R1");

        assertEquals(List.of("R1", "R2", "R3", "R5", "R4"), result.getVisitOrder());
        assertEquals("DFS", result.getAlgorithm());
        assertTrue(result.isGraphConnected());

        Map<String, String> parents = result.getParentByNode();
        assertEquals("R1", parents.get("R2"));
        assertEquals("R2", parents.get("R3"));
        assertEquals("R3", parents.get("R5"));
        assertEquals("R5", parents.get("R4"));
    }

    @Test
    @DisplayName("BFS from a different source (R3) produces its own correct order")
    public void testBfsFromR3() {
        GraphTraversal.TraversalResult result =
                GraphTraversal.bfs(SampleNetwork.createNetwork(), "R3");
        assertEquals(List.of("R3", "R2", "R5", "R1", "R4"), result.getVisitOrder());
    }

    @Test
    @DisplayName("Every traversal-tree edge is a real connection in the graph")
    public void testTreeEdgesAreRealEdges() {
        NetworkGraph graph = SampleNetwork.createNetwork();
        for (GraphTraversal.TraversalResult result : List.of(
                GraphTraversal.bfs(graph, "R1"), GraphTraversal.dfs(graph, "R1"))) {
            assertEquals(result.getVisitedCount() - 1, result.getTreeEdges().size(),
                    "A traversal tree over n visited nodes has exactly n-1 edges");
            for (String[] edge : result.getTreeEdges()) {
                assertTrue(graph.hasConnection(edge[0], edge[1]),
                        "Tree edge " + edge[0] + "->" + edge[1] + " must exist in the graph");
            }
        }
    }

    @Test
    @DisplayName("Disconnected graph: only the source component is visited, the rest is reported unreached")
    public void testDisconnectedGraph() {
        NetworkGraph graph = new NetworkGraph();
        graph.addRouter(new Router("A", "Node A"));
        graph.addRouter(new Router("B", "Node B"));
        graph.addRouter(new Router("C", "Node C"));
        graph.addRouter(new Router("D", "Node D"));
        graph.addRouter(new Router("E", "Node E"));
        graph.addConnection("A", "B", 3.0);
        graph.addConnection("C", "D", 4.0);
        // E is fully isolated.

        GraphTraversal.TraversalResult bfs = GraphTraversal.bfs(graph, "A");
        assertEquals(List.of("A", "B"), bfs.getVisitOrder());
        assertEquals(List.of("C", "D", "E"), bfs.getUnreachedIds());
        assertFalse(bfs.isGraphConnected());
        assertEquals(5, bfs.getTotalRouterCount());

        GraphTraversal.TraversalResult dfs = GraphTraversal.dfs(graph, "C");
        assertEquals(List.of("C", "D"), dfs.getVisitOrder());
        assertEquals(List.of("A", "B", "E"), dfs.getUnreachedIds());
    }

    @Test
    @DisplayName("DFS on a linear chain walks the chain in order")
    public void testDfsLinearChain() {
        NetworkGraph graph = new NetworkGraph();
        for (String id : List.of("A", "B", "C", "D")) {
            graph.addRouter(new Router(id, "Node " + id));
        }
        graph.addConnection("A", "B", 1.0);
        graph.addConnection("B", "C", 1.0);
        graph.addConnection("C", "D", 1.0);

        assertEquals(List.of("A", "B", "C", "D"), GraphTraversal.dfs(graph, "A").getVisitOrder());
        assertEquals(List.of("A", "B", "C", "D"), GraphTraversal.bfs(graph, "A").getVisitOrder());
    }

    @Test
    @DisplayName("Single-router graph traverses to just itself")
    public void testSingleNode() {
        NetworkGraph graph = new NetworkGraph();
        graph.addRouter(new Router("ONLY", "Lonely"));
        GraphTraversal.TraversalResult result = GraphTraversal.bfs(graph, "ONLY");
        assertEquals(List.of("ONLY"), result.getVisitOrder());
        assertTrue(result.isGraphConnected());
        assertTrue(result.getTreeEdges().isEmpty());
    }

    @Test
    @DisplayName("Unknown or null source is rejected with a clear exception")
    public void testInvalidSourceRejected() {
        NetworkGraph graph = SampleNetwork.createNetwork();
        assertThrows(IllegalArgumentException.class, () -> GraphTraversal.bfs(graph, "R99"));
        assertThrows(IllegalArgumentException.class, () -> GraphTraversal.dfs(graph, null));
        assertThrows(IllegalArgumentException.class, () -> GraphTraversal.bfs(null, "R1"));
    }

    @Test
    @DisplayName("Traversals ignore weights: a heavy direct link does not change visit order")
    public void testTraversalsIgnoreWeights() {
        NetworkGraph graph = new NetworkGraph();
        graph.addRouter(new Router("S", "Source"));
        graph.addRouter(new Router("X", "Heavy neighbour"));
        graph.addRouter(new Router("Y", "Light neighbour"));
        graph.addConnection("S", "X", 999.0);
        graph.addConnection("S", "Y", 0.5);

        // Adjacency order (insertion) decides, not the weights: X before Y.
        assertEquals(List.of("S", "X", "Y"), GraphTraversal.bfs(graph, "S").getVisitOrder());
    }
}
