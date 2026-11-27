package com.cnro.graph;

import com.cnro.model.Connection;
import com.cnro.model.Router;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("NetworkGraph Data Structure Tests")
public class NetworkGraphTest {

    private NetworkGraph graph;

    @BeforeEach
    public void setUp() {
        graph = new NetworkGraph();
    }

    @Test
    @DisplayName("Empty graph initializes with zero nodes and edges")
    public void testEmptyGraph() {
        assertEquals(0, graph.getRouterCount());
        assertEquals(0, graph.getConnectionCount());
        assertTrue(graph.getRouters().isEmpty());
        assertTrue(graph.getAllConnections().isEmpty());
    }

    @Test
    @DisplayName("Adding routers successfully updates vertex collection")
    public void testAddRouter() {
        Router r1 = new Router("R1", "Gateway Router");
        graph.addRouter(r1);

        assertEquals(1, graph.getRouterCount());
        assertNotNull(graph.getRouter("R1"));
        assertEquals("Gateway Router", graph.getRouter("R1").getName());
    }

    @Test
    @DisplayName("Adding duplicate router ID throws IllegalArgumentException")
    public void testDuplicateRouterThrows() {
        graph.addRouter(new Router("R1", "Router 1"));
        assertThrows(IllegalArgumentException.class, () -> graph.addRouter(new Router("R1", "Duplicate R1")));
    }

    @Test
    @DisplayName("Adding null or empty router ID throws IllegalArgumentException")
    public void testInvalidRouterThrows() {
        assertThrows(IllegalArgumentException.class, () -> graph.addRouter(null));
        assertThrows(IllegalArgumentException.class, () -> new Router("", "Invalid"));
    }

    @Test
    @DisplayName("Undirected connections add bidirectional adjacency and single physical link")
    public void testAddConnection() {
        graph.addRouter(new Router("R1", "Router 1"));
        graph.addRouter(new Router("R2", "Router 2"));

        graph.addConnection("R1", "R2", 10.5);

        assertEquals(1, graph.getConnectionCount());
        assertTrue(graph.hasConnection("R1", "R2"));
        assertTrue(graph.hasConnection("R2", "R1"));

        List<Connection> r1Conns = graph.getConnectionsFrom("R1");
        assertEquals(1, r1Conns.size());
        assertEquals("R2", r1Conns.get(0).getDestination().getId());
        assertEquals(10.5, r1Conns.get(0).getWeight());

        List<Connection> r2Conns = graph.getConnectionsFrom("R2");
        assertEquals(1, r2Conns.size());
        assertEquals("R1", r2Conns.get(0).getDestination().getId());
    }

    @Test
    @DisplayName("Adding connection with non-existent router throws IllegalArgumentException")
    public void testConnectionWithNonExistentRouter() {
        graph.addRouter(new Router("R1", "Router 1"));
        assertThrows(IllegalArgumentException.class, () -> graph.addConnection("R1", "R99", 5.0));
    }

    @Test
    @DisplayName("Self-connection throws IllegalArgumentException")
    public void testSelfConnectionThrows() {
        graph.addRouter(new Router("R1", "Router 1"));
        assertThrows(IllegalArgumentException.class, () -> graph.addConnection("R1", "R1", 5.0));
    }

    @Test
    @DisplayName("Adding duplicate connection updates edge weight without creating duplicate links")
    public void testUpdateConnectionWeight() {
        graph.addRouter(new Router("R1", "Router 1"));
        graph.addRouter(new Router("R2", "Router 2"));

        graph.addConnection("R1", "R2", 10.0);
        assertEquals(1, graph.getConnectionCount());

        graph.addConnection("R1", "R2", 25.0);
        assertEquals(1, graph.getConnectionCount());

        assertEquals(25.0, graph.getConnectionsFrom("R1").get(0).getWeight());
    }

    @Test
    @DisplayName("Removing a connection removes it bidirectionally")
    public void testRemoveConnection() {
        graph.addRouter(new Router("R1", "Router 1"));
        graph.addRouter(new Router("R2", "Router 2"));
        graph.addConnection("R1", "R2", 15.0);

        assertTrue(graph.removeConnection("R1", "R2"));
        assertEquals(0, graph.getConnectionCount());
        assertFalse(graph.hasConnection("R1", "R2"));
        assertFalse(graph.hasConnection("R2", "R1"));
    }

    @Test
    @DisplayName("Removing a router removes incident connections from neighbors")
    public void testRemoveRouter() {
        graph.addRouter(new Router("R1", "Router 1"));
        graph.addRouter(new Router("R2", "Router 2"));
        graph.addRouter(new Router("R3", "Router 3"));

        graph.addConnection("R1", "R2", 10.0);
        graph.addConnection("R2", "R3", 5.0);

        assertTrue(graph.removeRouter("R2"));
        assertEquals(2, graph.getRouterCount());
        assertEquals(0, graph.getConnectionCount());
        assertTrue(graph.getConnectionsFrom("R1").isEmpty());
        assertTrue(graph.getConnectionsFrom("R3").isEmpty());
    }

    @Test
    @DisplayName("Graph density and average degree compute correctly")
    public void testDensityAndDegree() {
        graph.addRouter(new Router("R1", "Router 1"));
        graph.addRouter(new Router("R2", "Router 2"));
        graph.addRouter(new Router("R3", "Router 3"));

        graph.addConnection("R1", "R2", 10.0);
        graph.addConnection("R2", "R3", 5.0);
        graph.addConnection("R3", "R1", 7.0);

        // Complete graph K3: density = 1.0, avg degree = 2.0
        assertEquals(1.0, graph.getDensity(), 0.001);
        assertEquals(2.0, graph.getAverageDegree(), 0.001);
    }
}
