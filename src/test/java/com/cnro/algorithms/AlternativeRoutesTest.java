package com.cnro.algorithms;

import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Yen's K-Shortest Loopless Paths Algorithm Tests")
public class AlternativeRoutesTest {

    private AlternativeRoutes yen;
    private NetworkGraph sampleGraph;

    @BeforeEach
    public void setUp() {
        yen = new AlternativeRoutes();
        sampleGraph = SampleNetwork.createNetwork();
    }

    @Test
    @DisplayName("Sample network R1 -> R5 produces correct 3 ranked loopless paths")
    public void testR1toR5ThreeShortestPaths() {
        List<RouteResult> routes = yen.findKShortestPaths(sampleGraph, "R1", "R5", 3);

        assertEquals(3, routes.size());

        // Route 1 (Best): R1 -> R5 (Cost 12.0)
        RouteResult r1 = routes.get(0);
        assertEquals(12.0, r1.getTotalCost(), 0.001);
        assertEquals(1, r1.getHopCount());
        assertEquals("R1 -> R5", r1.getPathString());

        // Route 2: R1 -> R4 -> R5 (Cost 15 + 7 = 22.0)
        RouteResult r2 = routes.get(1);
        assertEquals(22.0, r2.getTotalCost(), 0.001);
        assertEquals(2, r2.getHopCount());
        assertEquals("R1 -> R4 -> R5", r2.getPathString());
        assertTrue(r2.getTotalCost() >= r1.getTotalCost());

        // Route 3: R1 -> R2 -> R3 -> R5 (Cost 10 + 5 + 8 = 23.0)
        RouteResult r3 = routes.get(2);
        assertEquals(23.0, r3.getTotalCost(), 0.001);
        assertEquals(3, r3.getHopCount());
        assertEquals("R1 -> R2 -> R3 -> R5", r3.getPathString());
        assertTrue(r3.getTotalCost() >= r2.getTotalCost());
    }

    @Test
    @DisplayName("Every alternative route is strictly loopless (no repeated routers)")
    public void testStrictlyLooplessProperty() {
        List<RouteResult> routes = yen.findKShortestPaths(sampleGraph, "R1", "R5", 3);

        for (RouteResult result : routes) {
            Set<String> visited = new HashSet<>();
            for (Router r : result.getPath()) {
                assertFalse(visited.contains(r.getId()), "Loop detected in route: " + result.getPathString());
                visited.add(r.getId());
            }
        }
    }

    @Test
    @DisplayName("Requesting k=1 returns only the optimal Dijkstra path")
    public void testKEqualsOne() {
        List<RouteResult> routes = yen.findKShortestPaths(sampleGraph, "R1", "R5", 1);
        assertEquals(1, routes.size());
        assertEquals(12.0, routes.get(0).getTotalCost(), 0.001);
    }

    @Test
    @DisplayName("Requesting k greater than total available paths returns all possible loopless paths without error")
    public void testKLargerThanAvailablePaths() {
        // Topology with only 1 possible path: A -> B
        NetworkGraph simple = new NetworkGraph();
        simple.addRouter(new Router("A", "Node A"));
        simple.addRouter(new Router("B", "Node B"));
        simple.addConnection("A", "B", 10.0);

        List<RouteResult> routes = yen.findKShortestPaths(simple, "A", "B", 5);
        assertEquals(1, routes.size());
        assertEquals("A -> B", routes.get(0).getPathString());
    }

    @Test
    @DisplayName("Unreachable destination returns empty list")
    public void testUnreachableReturnsEmpty() {
        NetworkGraph disconnected = new NetworkGraph();
        disconnected.addRouter(new Router("A", "Node A"));
        disconnected.addRouter(new Router("B", "Node B"));

        List<RouteResult> routes = yen.findKShortestPaths(disconnected, "A", "B", 3);
        assertTrue(routes.isEmpty());
    }

    @Test
    @DisplayName("Invalid parameters throw IllegalArgumentException")
    public void testInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () -> yen.findKShortestPaths(null, "R1", "R5", 3));
        assertThrows(IllegalArgumentException.class, () -> yen.findKShortestPaths(sampleGraph, "R1", "R5", 0));
        assertThrows(IllegalArgumentException.class, () -> yen.findKShortestPaths(sampleGraph, "R1", "R5", -2));
        assertThrows(IllegalArgumentException.class, () -> yen.findKShortestPaths(sampleGraph, "R1", "Unknown", 3));
    }
}
