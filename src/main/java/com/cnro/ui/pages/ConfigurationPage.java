package com.cnro.ui.pages;

import com.cnro.config.AppConfig;
import com.cnro.service.RouteService;
import com.cnro.storage.LocalStorage;
import com.cnro.ui.ThemeManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * System Configuration Page.
 * Manages theme preference, network probing timeouts, and local cache controls.
 */
public class ConfigurationPage extends VBox {

    private final RouteService routeService;
    private final LocalStorage localStorage;
    private final AppConfig appConfig;

    private final ComboBox<String> themeCombo = new ComboBox<>();
    private final TextField defaultTargetField = new TextField();
    private final TextField maxHopsField = new TextField();
    private final TextField timeoutField = new TextField();

    private final Label feedbackLabel = new Label();

    public ConfigurationPage(RouteService routeService, LocalStorage localStorage) {
        this(routeService, localStorage, new AppConfig(localStorage));
    }

    public ConfigurationPage(RouteService routeService, LocalStorage localStorage, AppConfig appConfig) {
        this.routeService = routeService;
        this.localStorage = localStorage;
        // Prefer the application's shared AppConfig instance so in-memory
        // state (theme, probe defaults) stays consistent across pages.
        this.appConfig = appConfig != null ? appConfig : new AppConfig(localStorage);

        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        loadConfigValues();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("SYSTEM / PREFERENCES & TUNING");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("System Configuration");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Adjust application appearance, default network probing parameters, and local data persistence.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        feedbackLabel.setStyle("-fx-text-fill: #10B981; -fx-font-size: 11px;");

        // Section 1: Appearance & Theme
        VBox themeSettings = buildThemeSettingsCard();

        // Section 2: Probe Parameters
        VBox probeSettings = buildProbeSettingsCard();

        // Section 3: Storage & Cache
        VBox storageCard = buildStorageCard();

        getChildren().addAll(heading, feedbackLabel, themeSettings, probeSettings, storageCard);
    }

    private VBox buildThemeSettingsCard() {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(18));

        Label t = new Label("Appearance & Theme");
        t.getStyleClass().add("panel-heading");
        Label sub = new Label("Switch between Dark (Obsidian / Slate / Emerald) and Light (Vercel Clean / Paper / Slate) aesthetics.");
        sub.getStyleClass().add("panel-subtitle");

        themeCombo.getStyleClass().add("router-selector");
        themeCombo.getItems().addAll("Dark Theme (Obsidian & Emerald)", "Light Theme (Paper & Cobalt)");
        themeCombo.setValue(ThemeManager.isDark() ? "Dark Theme (Obsidian & Emerald)" : "Light Theme (Paper & Cobalt)");

        Button applyThemeBtn = new Button("Apply Theme  🎨");
        applyThemeBtn.getStyleClass().add("calculate-button");
        applyThemeBtn.setOnAction(e -> {
            boolean dark = themeCombo.getValue().contains("Dark");
            ThemeManager.setTheme(dark ? ThemeManager.Theme.DARK : ThemeManager.Theme.LIGHT);
            feedbackLabel.setText("Theme updated to " + (dark ? "Dark" : "Light") + " mode.");
        });

        HBox row = new HBox(14,
                new VBox(4, fieldLabel("ACTIVE THEME"), themeCombo),
                applyThemeBtn
        );
        row.setAlignment(Pos.BOTTOM_LEFT);

        card.getChildren().addAll(t, sub, row);
        return card;
    }

    private VBox buildProbeSettingsCard() {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(18));

        Label t = new Label("Network Probing Parameters");
        t.getStyleClass().add("panel-heading");

        defaultTargetField.getStyleClass().add("router-selector");
        defaultTargetField.setPrefWidth(200);

        maxHopsField.getStyleClass().add("router-selector");
        maxHopsField.setPrefWidth(90);

        timeoutField.getStyleClass().add("router-selector");
        timeoutField.setPrefWidth(110);

        Button saveBtn = new Button("Save Parameters  ✔");
        saveBtn.getStyleClass().add("calculate-button");
        saveBtn.setOnAction(e -> saveConfigValues());

        HBox row = new HBox(14,
                new VBox(4, fieldLabel("DEFAULT TARGET"), defaultTargetField),
                new VBox(4, fieldLabel("MAX HOPS"), maxHopsField),
                new VBox(4, fieldLabel("TIMEOUT (MS)"), timeoutField),
                saveBtn
        );
        row.setAlignment(Pos.BOTTOM_LEFT);

        card.getChildren().addAll(t, row);
        return card;
    }

    private VBox buildStorageCard() {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(18));

        Label t = new Label("Persistence & History Cache");
        t.getStyleClass().add("panel-heading");

        Label pathLabel = new Label("History storage path: ~/.cnro/route_history.csv");
        pathLabel.setStyle("-fx-font-family: monospace; -fx-text-fill: #8192AA; -fx-font-size: 11.5px;");

        Button clearHistoryBtn = new Button("Clear Route History Cache  🗑");
        clearHistoryBtn.getStyleClass().add("calculate-button");
        clearHistoryBtn.setOnAction(e -> {
            localStorage.clearHistory();
            feedbackLabel.setText("Route history cache cleared successfully.");
        });

        card.getChildren().addAll(t, pathLabel, clearHistoryBtn);
        return card;
    }

    private void loadConfigValues() {
        defaultTargetField.setText(appConfig.getDefaultTarget());
        maxHopsField.setText(String.valueOf(appConfig.getMaxHops()));
        timeoutField.setText(String.valueOf(appConfig.getTimeoutMs()));
    }

    private void saveConfigValues() {
        try {
            String target = defaultTargetField.getText().trim();
            int hops = Integer.parseInt(maxHopsField.getText().trim());
            int timeout = Integer.parseInt(timeoutField.getText().trim());

            if (target.isEmpty() || hops <= 0 || timeout <= 0) {
                feedbackLabel.setText("Please provide valid positive values.");
                return;
            }

            appConfig.setDefaultTarget(target);
            appConfig.setMaxHops(hops);
            appConfig.setTimeoutMs(timeout);
            appConfig.saveSettings();

            feedbackLabel.setText("Probing configuration saved successfully!");
        } catch (NumberFormatException ex) {
            feedbackLabel.setText("Error: Hops and Timeout must be integers.");
        }
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }
}
