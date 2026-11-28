package com.cnro.ui;

import com.cnro.config.AppConfig;
import javafx.scene.Scene;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Manages runtime theme switching between Dark and Light mode.
 * Persists user preference via AppConfig.
 */
public class ThemeManager {

    public enum Theme {
        DARK("Dark Theme", "/css/theme-dark.css"),
        LIGHT("Light Theme", "/css/theme-light.css");

        private final String displayName;
        private final String stylesheetPath;

        Theme(String displayName, String stylesheetPath) {
            this.displayName = displayName;
            this.stylesheetPath = stylesheetPath;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getStylesheetPath() {
            return stylesheetPath;
        }
    }

    private static Theme currentTheme = Theme.DARK;
    private static AppConfig appConfig;
    private static final List<Consumer<Theme>> LISTENERS = new ArrayList<>();

    public static void init(AppConfig config) {
        appConfig = config;
        if (config != null) {
            String saved = config.getTheme();
            if ("LIGHT".equalsIgnoreCase(saved)) {
                currentTheme = Theme.LIGHT;
            } else {
                currentTheme = Theme.DARK;
            }
        }
    }

    public static Theme getCurrentTheme() {
        return currentTheme;
    }

    public static boolean isDark() {
        return currentTheme == Theme.DARK;
    }

    public static void addThemeListener(Consumer<Theme> listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void toggleTheme() {
        toggleTheme(null);
    }

    public static void setTheme(Theme theme) {
        setTheme(null, theme);
    }

    public static void applyTheme(Scene scene) {
        if (scene == null) return;
        scene.getStylesheets().clear();

        var commonCss = ThemeManager.class.getResource("/css/dashboard.css");
        if (commonCss != null) {
            scene.getStylesheets().add(commonCss.toExternalForm());
        }

        var themeCss = ThemeManager.class.getResource(currentTheme.getStylesheetPath());
        if (themeCss != null) {
            scene.getStylesheets().add(themeCss.toExternalForm());
        }
    }

    public static void setTheme(Scene scene, Theme theme) {
        if (theme == null) return;
        currentTheme = theme;
        if (appConfig != null) {
            appConfig.setTheme(theme.name());
            appConfig.saveSettings();
        }
        applyTheme(scene);
        notifyListeners();
    }

    public static void toggleTheme(Scene scene) {
        setTheme(scene, currentTheme == Theme.DARK ? Theme.LIGHT : Theme.DARK);
    }

    public static void addThemeChangeListener(Consumer<Theme> listener) {
        if (listener != null) LISTENERS.add(listener);
    }

    private static void notifyListeners() {
        for (Consumer<Theme> listener : LISTENERS) {
            try {
                listener.accept(currentTheme);
            } catch (Exception ignored) {
            }
        }
    }
}
