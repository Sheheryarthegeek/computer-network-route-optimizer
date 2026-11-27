package com.cnro.storage;

import com.cnro.model.RouteRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LocalStorage Persistence Tests")
public class LocalStorageTest {

    @Test
    @DisplayName("Appended route records persist to file and load back intact")
    public void testAppendAndLoadRoutes(@TempDir Path tempDir) {
        LocalStorage storage = new LocalStorage(tempDir);

        RouteRecord r1 = new RouteRecord("1", "2026-11-27 10:00:00", "R1", "R5", "R1 -> R5", 12.0, 1, "Dijkstra", "Sample");
        RouteRecord r2 = new RouteRecord("2", "2026-11-27 10:05:00", "R2", "R4", "R2 -> R4", 10.0, 1, "Dijkstra", "Sample");

        storage.appendRoute(r1);
        storage.appendRoute(r2);

        List<RouteRecord> loaded = storage.loadAllRoutes();
        assertEquals(2, loaded.size());

        assertEquals("R1", loaded.get(0).getSource());
        assertEquals("R5", loaded.get(0).getDestination());
        assertEquals(12.0, loaded.get(0).getTotalCost(), 0.01);

        assertEquals("R2", loaded.get(1).getSource());
        assertEquals("R4", loaded.get(1).getDestination());
        assertEquals(10.0, loaded.get(1).getTotalCost(), 0.01);
    }

    @Test
    @DisplayName("Clearing history removes persisted records")
    public void testClearHistory(@TempDir Path tempDir) {
        LocalStorage storage = new LocalStorage(tempDir);

        RouteRecord r1 = new RouteRecord("1", "2026-11-27 10:00:00", "R1", "R5", "R1 -> R5", 12.0, 1, "Dijkstra", "Sample");
        storage.appendRoute(r1);
        assertFalse(storage.loadAllRoutes().isEmpty());

        storage.clearHistory();
        assertTrue(storage.loadAllRoutes().isEmpty());
    }
}
