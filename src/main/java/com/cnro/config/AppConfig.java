package com.cnro.config;

import com.cnro.storage.LocalStorage;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Manages user and runtime configuration settings.
 */
public class AppConfig {

    private static final String SETTINGS_FILE = "settings.properties";

    private String defaultTarget = "1.1.1.1";
    private int maxHops = 15;
    private int timeoutMs = 1000;
    private int pingCount = 4;
    private String costModel = "Estimated Latency";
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
            defaultTarget = props.getProperty("defaultTarget", defaultTarget);
            maxHops = Integer.parseInt(props.getProperty("maxHops", String.valueOf(maxHops)));
            timeoutMs = Integer.parseInt(props.getProperty("timeoutMs", String.valueOf(timeoutMs)));
            pingCount = Integer.parseInt(props.getProperty("pingCount", String.valueOf(pingCount)));
            costModel = props.getProperty("costModel", costModel);
            theme = props.getProperty("theme", theme);
        } catch (Exception ignored) {
        }
    }

    public void saveSettings() {
        if (localStorage == null) return;
        Path path = localStorage.getStorageDirectory().resolve(SETTINGS_FILE);
        Properties props = new Properties();
        props.setProperty("defaultTarget", defaultTarget);
        props.setProperty("maxHops", String.valueOf(maxHops));
        props.setProperty("timeoutMs", String.valueOf(timeoutMs));
        props.setProperty("pingCount", String.valueOf(pingCount));
        props.setProperty("costModel", costModel);
        props.setProperty("theme", theme);

        try (OutputStream out = Files.newOutputStream(path)) {
            props.store(out, "CNRO Network Route Optimizer Settings");
        } catch (Exception ignored) {
        }
    }

    public String getDefaultTarget() {
        return defaultTarget;
    }

    public void setDefaultTarget(String defaultTarget) {
        this.defaultTarget = defaultTarget;
    }

    public int getMaxHops() {
        return maxHops;
    }

    public void setMaxHops(int maxHops) {
        this.maxHops = Math.max(1, Math.min(maxHops, 30));
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = Math.max(200, Math.min(timeoutMs, 5000));
    }

    public int getPingCount() {
        return pingCount;
    }

    public void setPingCount(int pingCount) {
        this.pingCount = Math.max(1, Math.min(pingCount, 10));
    }

    public String getCostModel() {
        return costModel;
    }

    public void setCostModel(String costModel) {
        this.costModel = costModel;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }
}
