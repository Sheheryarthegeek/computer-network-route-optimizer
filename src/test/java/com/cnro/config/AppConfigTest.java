package com.cnro.config;

import com.cnro.storage.LocalStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("AppConfig Persistence Tests")
public class AppConfigTest {

    @Test
    @DisplayName("Theme setting survives a save/reload round-trip through LocalStorage")
    public void testSettingsRoundTrip(@TempDir Path tempDir) {
        LocalStorage storage = new LocalStorage(tempDir);
        AppConfig config = new AppConfig(storage);
        config.setTheme("LIGHT");
        config.saveSettings();

        AppConfig reloaded = new AppConfig(storage);
        assertEquals("LIGHT", reloaded.getTheme());
    }

    @Test
    @DisplayName("A fresh storage directory yields the documented defaults")
    public void testDefaults(@TempDir Path tempDir) {
        AppConfig config = new AppConfig(new LocalStorage(tempDir));
        assertEquals("DARK", config.getTheme());
    }

    @Test
    @DisplayName("Null storage is tolerated: defaults apply and saving is a no-op")
    public void testNullStorage() {
        AppConfig config = new AppConfig(null);
        assertEquals("DARK", config.getTheme());
        assertDoesNotThrow(config::saveSettings);
        assertDoesNotThrow(config::loadSettings);
    }
}
