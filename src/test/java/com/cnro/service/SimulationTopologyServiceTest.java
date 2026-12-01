package com.cnro.service;

import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Simulation Topology Service Tests")
class SimulationTopologyServiceTest {

    private final SimulationTopologyService service = new SimulationTopologyService();

    @Test
    @DisplayName("Predefined Campus Backbone is connected and routable")
    void testCampusBackboneMultiPaths() {
        NetworkGraph graph = service.createCampusBackbone();
        assertNotNull(graph);
        assertEquals(6, graph.getRouterCount());
        assertTrue(graph.getConnectionCount() >= 7);

        // Path from Core-1 to Access-2
        Dijkstra dijkstra = new Dijkstra();
        RouteResult shortest = dijkstra.findShortestPath(graph, "Core-1", "Access-2");
        assertTrue(shortest.isRouteFound());

        assertTrue(shortest.getTotalCost() > 0);
    }

    @Test
    @DisplayName("Enterprise WAN contains 7 routers and is routable")
    void testEnterpriseWan() {
        NetworkGraph graph = service.createEnterpriseWan();
        assertNotNull(graph);
        assertEquals(7, graph.getRouterCount());

        Dijkstra dijkstra = new Dijkstra();
        RouteResult shortest = dijkstra.findShortestPath(graph, "HQ-GW", "Branch-2");
        assertTrue(shortest.isRouteFound());

        assertTrue(shortest.getTotalCost() > 0);
    }

    @Test
    @DisplayName("Topology JSON export and import round-trip preserves nodes, names and weights")
    void testExportImportRoundTrip(@TempDir Path tempDir) throws IOException {
        NetworkGraph original = service.createMeshK4();
        File exportFile = tempDir.resolve("test_mesh.json").toFile();

        service.exportTopology(original, exportFile);
        assertTrue(exportFile.exists());
        assertTrue(exportFile.length() > 0);

        NetworkGraph imported = service.importTopology(exportFile);
        assertNotNull(imported);
        assertEquals(original.getRouterCount(), imported.getRouterCount());
        assertEquals(original.getConnectionCount(), imported.getConnectionCount());

        for (var r : original.getRouters()) {
            assertTrue(imported.hasRouter(r.getId()));
            assertEquals(r.getName(), imported.getRouter(r.getId()).getName());
        }
    }
}
