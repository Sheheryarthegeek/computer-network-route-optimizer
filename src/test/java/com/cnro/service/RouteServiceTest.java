package com.cnro.service;

import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.RouteRecord;
import com.cnro.model.Router;
import com.cnro.storage.LocalStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RouteService Tests (K plumbing, mode listeners, history restore)")
public class RouteServiceTest {

    @Test
    @DisplayName("calculateRoute honours the requested k for alternatives")
    public void testCalculateRouteHonoursK(@TempDir Path tempDir) {
        RouteService service = new RouteService(new LocalStorage(tempDir));

        // Sample network R1 -> R5 has exactly 5 loopless paths.
        service.calculateRoute("R1", "R5", 5);
        assertEquals(5, service.getCurrentAlternatives().size());

        service.calculateRoute("R1", "R5", 2);
        assertEquals(2, service.getCurrentAlternatives().size());

        // The 2-argument overload keeps the documented default of 3.
        service.calculateRoute("R1", "R5");
        assertEquals(3, service.getCurrentAlternatives().size());
    }

    @Test
    @DisplayName("k is clamped to the supported range instead of failing")
    public void testCalculateRouteClampsK(@TempDir Path tempDir) {
        RouteService service = new RouteService(new LocalStorage(tempDir));
        service.calculateRoute("R1", "R5", 0);
        assertEquals(1, service.getCurrentAlternatives().size());
        service.calculateRoute("R1", "R5", 500);
        assertEquals(5, service.getCurrentAlternatives().size(),
                "Only the 5 real loopless paths may be returned");
    }

    @Test
    @DisplayName("Linear live-style graph: exactly one alternative, never invented")
    public void testLinearGraphSingleAlternative(@TempDir Path tempDir) {
        NetworkGraph chain = new NetworkGraph();
        chain.addRouter(new Router("H1", "Hop 1", "192.168.1.1", false, null));
        chain.addRouter(new Router("H2", "Hop 2", "10.0.0.1", false, null));
        chain.addRouter(new Router("H3", "Hop 3", "1.1.1.1", false, null));
        chain.addConnection("H1", "H2", 4.0);
        chain.addConnection("H2", "H3", 9.0);

        RouteService service = new RouteService(new LocalStorage(tempDir));
        service.setActiveGraph(chain, "Live Traceroute (1.1.1.1)", RouteService.NetworkMode.LIVE_PROBE);

        RouteResult result = service.calculateRoute("H1", "H3", 5);
        assertTrue(result.isRouteFound());
        assertEquals(13.0, result.getTotalCost(), 0.001);
        assertEquals(1, service.getCurrentAlternatives().size());
    }

    @Test
    @DisplayName("Successful calculations are appended to persistent history")
    public void testCalculationPersistsHistory(@TempDir Path tempDir) {
        LocalStorage storage = new LocalStorage(tempDir);
        RouteService service = new RouteService(storage);
        assertTrue(storage.loadAllRoutes().isEmpty());

        service.calculateRoute("R1", "R5");
        List<RouteRecord> records = storage.loadAllRoutes();
        assertEquals(1, records.size());
        assertEquals("R1", records.get(0).getSource());
        assertEquals("R5", records.get(0).getDestination());
        assertEquals("R1 -> R5", records.get(0).getPathText());
    }

    @Test
    @DisplayName("Mode change listeners fire only when the mode actually changes")
    public void testModeChangeListener(@TempDir Path tempDir) {
        RouteService service = new RouteService(new LocalStorage(tempDir));
        AtomicInteger fires = new AtomicInteger(0);
        service.addModeChangeListener(mode -> fires.incrementAndGet());

        NetworkGraph g = service.getActiveGraph();
        service.setGraph(g, "Same mode", RouteService.NetworkMode.SIMULATION);
        assertEquals(0, fires.get(), "SIMULATION -> SIMULATION is not a change");

        service.setGraph(g, "Now live", RouteService.NetworkMode.LIVE_PROBE);
        assertEquals(1, fires.get());

        service.setGraph(g, "Still live", RouteService.NetworkMode.LIVE_PROBE);
        assertEquals(1, fires.get());
    }

    @Test
    @DisplayName("parsePathText splits stored paths into router IDs")
    public void testParsePathText() {
        assertEquals(List.of("R1", "R4", "R5"), RouteService.parsePathText("R1 -> R4 -> R5"));
        assertEquals(List.of("H1"), RouteService.parsePathText("H1"));
        assertTrue(RouteService.parsePathText("").isEmpty());
        assertTrue(RouteService.parsePathText(null).isEmpty());
    }

    @Test
    @DisplayName("restoreRoute recomputes cost from the current graph, ignoring the stored figure")
    public void testRestoreRouteRecomputesCost(@TempDir Path tempDir) {
        RouteService service = new RouteService(new LocalStorage(tempDir));
        // Stored cost deliberately wrong (999) — restore must not trust it.
        RouteRecord stale = new RouteRecord("42", "2026-01-01 00:00:00",
                "R1", "R5", "R1 -> R4 -> R5", 999.0, 2, "Dijkstra", "Sample Network (5 Nodes)");

        Optional<RouteResult> restored = service.restoreRoute(stale);
        assertTrue(restored.isPresent());
        assertEquals("R1 -> R4 -> R5", restored.get().getPathString());
        assertEquals(22.0, restored.get().getTotalCost(), 0.001,
                "R1-R4 (15) + R4-R5 (7) on the current sample graph");
        assertSame(restored.get(), service.getCurrentRoute());
    }

    @Test
    @DisplayName("restoreRoute refuses paths that do not exist on the active graph")
    public void testRestoreRouteRejectsForeignPath(@TempDir Path tempDir) {
        RouteService service = new RouteService(new LocalStorage(tempDir));
        RouteRecord foreign = new RouteRecord("43", "2026-01-01 00:00:00",
                "Core-1", "Access-1", "Core-1 -> Dist-East -> Access-1", 13.0, 2,
                "Dijkstra", "Campus Backbone Network (6 Nodes)");

        assertTrue(service.restoreRoute(foreign).isEmpty(),
                "Campus routers are not on the default sample graph");
        assertNull(service.getCurrentRoute());
    }
}
