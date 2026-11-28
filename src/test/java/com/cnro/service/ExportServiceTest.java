package com.cnro.service;

import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.RouteRecord;
import com.cnro.model.Router;
import com.cnro.network.NetworkMeasurement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ExportService Tests (CSV & audit report content)")
public class ExportServiceTest {

    private final ExportService exportService = new ExportService();

    private static NetworkGraph sampleGraph() {
        NetworkGraph g = new NetworkGraph();
        g.addRouter(new Router("R1", "Core Router", "10.0.0.1", true, null));
        g.addRouter(new Router("R2", "Edge West", "10.0.0.2", true, null));
        g.addConnection("R1", "R2", 12.5);
        return g;
    }

    private static RouteResult sampleRoute() {
        return new RouteResult(List.of(
                new Router("R1", "Core Router"), new Router("R2", "Edge West")),
                12.5, "Dijkstra", 1, 0.0);
    }

    @Test
    @DisplayName("Routes CSV: header plus one quoted row per record")
    public void testRoutesCsv(@TempDir Path tempDir) throws Exception {
        RouteRecord record = new RouteRecord("7", "2026-11-28 10:00:00",
                "R1", "R2", "R1 -> R2", 12.5, 1, "Dijkstra", "Sample Network");
        File out = tempDir.resolve("routes.csv").toFile();

        exportService.exportRoutesToCsv(List.of(record), out);

        List<String> lines = Files.readAllLines(out.toPath());
        assertEquals(2, lines.size());
        assertEquals("ID,Timestamp,Source,Destination,Path,TotalCost,Hops,Algorithm,NetworkContext",
                lines.get(0));
        assertTrue(lines.get(1).contains("\"R1 -> R2\""));
        assertTrue(lines.get(1).contains("12.50"));
        assertTrue(lines.get(1).contains("\"Dijkstra\""));
    }

    @Test
    @DisplayName("Hops CSV: timed-out hops are exported as TIMED_OUT, never dropped")
    public void testHopsCsv(@TempDir Path tempDir) throws Exception {
        NetworkMeasurement measurement = new NetworkMeasurement("1.1.1.1",
                LocalDateTime.of(2026, 11, 28, 10, 0), true, 12.5,
                List.of(
                        new NetworkMeasurement.Hop(1, "192.168.1.1", 1.0, true),
                        new NetworkMeasurement.Hop(2, "No response", -1.0, false),
                        new NetworkMeasurement.Hop(3, "1.1.1.1", 12.5, true)
                ));
        File out = tempDir.resolve("hops.csv").toFile();

        exportService.exportHopsToCsv(measurement, out);

        List<String> lines = Files.readAllLines(out.toPath());
        assertEquals(4, lines.size(), "Header + all 3 hops, including the timed-out one");
        assertEquals("HopNumber,IPAddress,LatencyMs,Status,Target,Timestamp", lines.get(0));
        assertTrue(lines.get(1).contains("192.168.1.1"));
        assertTrue(lines.get(1).contains("RESPONDED"));
        assertTrue(lines.get(2).contains("TIMED_OUT"));
        assertTrue(lines.get(3).contains("1.1.1.1"));
    }

    @Test
    @DisplayName("Audit report: graph metrics, route summary, and probe section")
    public void testAuditReport() {
        String report = exportService.generateNetworkAuditReport(
                sampleGraph(), sampleRoute(), null);
        assertTrue(report.contains("Total Router Nodes"));
        assertTrue(report.contains("Total Physical Links"));
        assertTrue(report.contains("R1 -> R2"));
        assertTrue(report.contains("12.50"));
        assertTrue(report.contains("No live measurement collected"),
                "Without a probe the report must say so, not invent one");
    }

    @Test
    @DisplayName("Audit report with a measurement reports reachability and hop counts")
    public void testAuditReportWithMeasurement() {
        NetworkMeasurement measurement = new NetworkMeasurement("1.1.1.1",
                LocalDateTime.of(2026, 11, 28, 10, 0), true, 12.5,
                List.of(
                        new NetworkMeasurement.Hop(1, "192.168.1.1", 1.0, true),
                        new NetworkMeasurement.Hop(2, "No response", -1.0, false)
                ));
        String report = exportService.generateNetworkAuditReport(
                sampleGraph(), sampleRoute(), measurement);
        assertTrue(report.contains("REACHABLE"));
        assertTrue(report.contains("Dropped / Timed-Out Hops"));
    }

    @Test
    @DisplayName("CSV escaping: embedded quotes are doubled inside quoted fields")
    public void testCsvEscaping(@TempDir Path tempDir) throws Exception {
        RouteRecord record = new RouteRecord("8", "2026-11-28 10:00:00",
                "R1", "R2", "R1 -> R2", 12.5, 1, "Dijk\"stra", "Sample");
        File out = tempDir.resolve("routes-escaped.csv").toFile();

        exportService.exportRoutesToCsv(List.of(record), out);

        String content = Files.readString(out.toPath());
        assertTrue(content.contains("Dijk\"\"stra"),
                "A quote inside a field must be escaped by doubling it");
    }

    @Test
    @DisplayName("Null target file is rejected loudly")
    public void testNullFileRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> exportService.exportRoutesToCsv(List.of(), null));
        assertThrows(IllegalArgumentException.class,
                () -> exportService.exportHopsToCsv(null, null));
    }
}
