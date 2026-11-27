package com.cnro.algorithms;

import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Dijkstra's Algorithm Tests")
public class DijkstraTest {

    private Dijkstra dijkstra;
    private NetworkGraph sampleGraph;

    @BeforeEach
    public void setUp() {
        dijkstra = new Dijkstra();
        sampleGraph = SampleNetwork.createNetwork();
    }

    @Test
    @DisplayName("Shortest path from R1 to R5 on sample network is direct link (Cost 12.0, 1 Hop)")
    public void testShortestPathR1toR5() {
        RouteResult result = dijkstra.findShortestPath(sampleGraph, "R1", "R5");

        assertTrue(result.isRouteFound());
        assertEquals(12.0, result.getTotalCost(), 0.001);
        assertEquals(1, result.getHopCount());

        List<Router> path = result.getPath();
        assertEquals(2, path.size());
        assertEquals("R1", path.get(0).getId());
        assertEquals("R5", path.get(1).getId());
    }

    @Test
    @DisplayName("Shortest path from R2 to R5 chooses R2 -> R3 -> R5 (Cost 13.0, 2 Hops)")
    public void testShortestPathR2toR5() {
        // Path choices:
        // R2 -> R3 -> R5: 5 + 8 = 13.0
        // R2 -> R4 -> R5: 10 + 7 = 17.0
        // R2 -> R1 -> R5: 10 + 12 = 22.0
        RouteResult result = dijkstra.findShortestPath(sampleGraph, "R2", "R5");

        assertTrue(result.isRouteFound());
        assertEquals(13.0, result.getTotalCost(), 0.001);
        assertEquals(2, result.getHopCount());

        List<Router> path = result.getPath();
        assertEquals(3, path.size());
        assertEquals("R2", path.get(0).getId());
        assertEquals("R3", path.get(1).getId());
        assertEquals("R5", path.get(2).getId());
    }

    @Test
    @DisplayName("Shortest path from router to itself returns cost 0.0 and single node path")
    public void testSameSourceAndDestination() {
        RouteResult result = dijkstra.findShortestPath(sampleGraph, "R1", "R1");

        assertTrue(result.isRouteFound());
        assertEquals(0.0, result.getTotalCost(), 0.001);
        assertEquals(0, result.getHopCount());
        assertEquals(1, result.getPath().size());
        assertEquals("R1", result.getPath().get(0).getId());
    }

    @Test
    @DisplayName("Unreachable destination in disconnected graph returns route not found")
    public void testDisconnectedGraphReturnsNotFound() {
        NetworkGraph disconnected = new NetworkGraph();
        disconnected.addRouter(new Router("A", "Router A"));
        disconnected.addRouter(new Router("B", "Router B"));
        disconnected.addRouter(new Router("Isolated", "Isolated Router"));
        disconnected.addConnection("A", "B", 5.0);

        RouteResult result = dijkstra.findShortestPath(disconnected, "A", "Isolated");

        assertFalse(result.isRouteFound());
        assertTrue(Double.isInfinite(result.getTotalCost()));
        assertTrue(result.getPath().isEmpty());
    }

    @Test
    @DisplayName("Null graph or missing router IDs throw IllegalArgumentException")
    public void testInvalidInputsThrow() {
        assertThrows(IllegalArgumentException.class, () -> dijkstra.findShortestPath(null, "R1", "R5"));
        assertThrows(IllegalArgumentException.class, () -> dijkstra.findShortestPath(sampleGraph, null, "R5"));
        assertThrows(IllegalArgumentException.class, () -> dijkstra.findShortestPath(sampleGraph, "R1", null));
        assertThrows(IllegalArgumentException.class, () -> dijkstra.findShortestPath(sampleGraph, "R1", "NonExistent"));
    }
}
