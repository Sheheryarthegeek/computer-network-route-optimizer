package com.cnro.algorithms;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Honesty tests for alternative routes: on topologies where only one
 * loopless path exists (exactly what a traceroute discovers — a linear
 * chain), Yen's algorithm must return that single route and nothing
 * else. Alternative routes are never invented.
 */
@DisplayName("Yen's Algorithm on Linear (Traceroute-Shaped) Topologies")
public class YenLinearTopologyTest {

    private static NetworkGraph chain(String... ids) {
        NetworkGraph g = new NetworkGraph();
        for (String id : ids) {
            g.addRouter(new Router(id, "Node " + id));
        }
        for (int i = 0; i < ids.length - 1; i++) {
            g.addConnection(ids[i], ids[i + 1], 5.0);
        }
        return g;
    }

    @Test
    @DisplayName("Linear chain A-B-C-D yields exactly one route even when k=5")
    public void testLinearChainSingleRoute() {
        NetworkGraph g = chain("A", "B", "C", "D");
        List<RouteResult> routes = new AlternativeRoutes().findKShortestPaths(g, "A", "D", 5);

        assertEquals(1, routes.size());
        assertEquals("A -> B -> C -> D", routes.get(0).getPathString());
        assertEquals(15.0, routes.get(0).getTotalCost(), 0.001);
    }

    @Test
    @DisplayName("Two-node graph yields exactly one route")
    public void testTwoNodeGraph() {
        NetworkGraph g = chain("X", "Y");
        List<RouteResult> routes = new AlternativeRoutes().findKShortestPaths(g, "X", "Y", 3);
        assertEquals(1, routes.size());
        assertEquals(5.0, routes.get(0).getTotalCost(), 0.001);
    }

    @Test
    @DisplayName("Detour topology: exactly the two real loopless paths are returned, ranked")
    public void testDetourTopology() {
        // A-C-B-D (cost 17) beats A-B-D (cost 20): two simple paths only.
        NetworkGraph g = new NetworkGraph();
        g.addRouter(new Router("A", "Node A"));
        g.addRouter(new Router("B", "Node B"));
        g.addRouter(new Router("C", "Node C"));
        g.addRouter(new Router("D", "Node D"));
        g.addConnection("A", "B", 10.0);
        g.addConnection("B", "D", 10.0);
        g.addConnection("A", "C", 5.0);
        g.addConnection("C", "B", 2.0);

        List<RouteResult> routes = new AlternativeRoutes().findKShortestPaths(g, "A", "D", 5);
        assertEquals(2, routes.size());
        assertEquals("A -> C -> B -> D", routes.get(0).getPathString());
        assertEquals(17.0, routes.get(0).getTotalCost(), 0.001);
        assertEquals("A -> B -> D", routes.get(1).getPathString());
        assertEquals(20.0, routes.get(1).getTotalCost(), 0.001);
    }
}
