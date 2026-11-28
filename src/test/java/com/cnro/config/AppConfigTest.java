package com.cnro.config;

import com.cnro.storage.LocalStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("AppConfig Persistence & Validation Tests")
public class AppConfigTest {

    @Test
    @DisplayName("Settings survive a save/reload round-trip through LocalStorage")
    public void testSettingsRoundTrip(@TempDir Path tempDir) {
        LocalStorage storage = new LocalStorage(tempDir);
        AppConfig config = new AppConfig(storage);
        config.setDefaultTarget("8.8.8.8");
        config.setMaxHops(20);
        config.setTimeoutMs(2500);
        config.setPingCount(6);
        config.setCostModel("Hop Count");
        config.setTheme("LIGHT");
        config.saveSettings();

        AppConfig reloaded = new AppConfig(storage);
        assertEquals("8.8.8.8", reloaded.getDefaultTarget());
        assertEquals(20, reloaded.getMaxHops());
        assertEquals(2500, reloaded.getTimeoutMs());
        assertEquals(6, reloaded.getPingCount());
        assertEquals("Hop Count", reloaded.getCostModel());
        assertEquals("LIGHT", reloaded.getTheme());
    }

    @Test
    @DisplayName("Out-of-range numeric settings are clamped to safe bounds")
    public void testClamping(@TempDir Path tempDir) {
        AppConfig config = new AppConfig(new LocalStorage(tempDir));
        config.setMaxHops(100);
        assertEquals(30, config.getMaxHops());
        config.setMaxHops(0);
        assertEquals(1, config.getMaxHops());
        config.setTimeoutMs(50);
        assertEquals(200, config.getTimeoutMs());
        config.setTimeoutMs(999_999);
        assertEquals(5000, config.getTimeoutMs());
        config.setPingCount(0);
        assertEquals(1, config.getPingCount());
        config.setPingCount(99);
        assertEquals(10, config.getPingCount());
    }

    @Test
    @DisplayName("A fresh storage directory yields the documented defaults")
    public void testDefaults(@TempDir Path tempDir) {
        AppConfig config = new AppConfig(new LocalStorage(tempDir));
        assertEquals("1.1.1.1", config.getDefaultTarget());
        assertEquals(15, config.getMaxHops());
        assertEquals(1000, config.getTimeoutMs());
        assertEquals(4, config.getPingCount());
        assertEquals("Estimated Latency", config.getCostModel());
        assertEquals("DARK", config.getTheme());
    }

    @Test
    @DisplayName("Null storage is tolerated: defaults apply and saving is a no-op")
    public void testNullStorage() {
        AppConfig config = new AppConfig(null);
        assertEquals("1.1.1.1", config.getDefaultTarget());
        assertDoesNotThrow(config::saveSettings);
        assertDoesNotThrow(config::loadSettings);
    }
}
