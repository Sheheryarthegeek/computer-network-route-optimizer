package com.cnro.config;

import com.cnro.storage.LocalStorage;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Manages persistent application settings. After the Live Network and
 * Configuration features were removed (2026-12-02), the only remaining
 * setting is the UI theme, which the topbar toggle reads and writes.
 */
public class AppConfig {

    private static final String SETTINGS_FILE = "settings.properties";

    private String theme = "DARK";

    private final LocalStorage localStorage;

    public AppConfig(LocalStorage localStorage) {
        this.localStorage = localStorage;
        loadSettings();
    }

    public void loadSettings() {
        if (localStorage == null) return;
        Path path = localStorage.getStorageDirectory().resolve(SETTINGS_FILE);
        if (!Files.exists(path)) return;

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
            theme = props.getProperty("theme", theme);
        } catch (Exception ignored) {
        }
    }

    public void saveSettings() {
        if (localStorage == null) return;
        Path path = localStorage.getStorageDirectory().resolve(SETTINGS_FILE);
        Properties props = new Properties();
        props.setProperty("theme", theme);

        try (OutputStream out = Files.newOutputStream(path)) {
            props.store(out, "CNRO Network Route Optimizer Settings");
        } catch (Exception ignored) {
        }
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }
}
