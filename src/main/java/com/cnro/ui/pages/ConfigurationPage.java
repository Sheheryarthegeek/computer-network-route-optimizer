package com.cnro.ui.pages;

import com.cnro.config.AppConfig;
import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;
import com.cnro.service.RouteService;
import com.cnro.storage.LocalStorage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Configuration Page and Custom Network Simulation Builder.
 * Enables live custom graph construction for university viva demonstrations.
 */
public class ConfigurationPage extends VBox {

    private final RouteService routeService;
    private final LocalStorage localStorage;
    private final AppConfig appConfig;

    private final TextField defaultTargetField = new TextField();
    private final TextField maxHopsField = new TextField();
    private final TextField timeoutField = new TextField();

    // Custom network builder fields
    private final TextField newRouterIdField = new TextField();
    private final TextField newRouterNameField = new TextField();

    private final TextField linkSourceField = new TextField();
    private final TextField linkDestField = new TextField();
    private final TextField linkWeightField = new TextField();

    private final Label feedbackLabel = new Label();

    public ConfigurationPage(RouteService routeService, LocalStorage localStorage) {
        this.routeService = routeService;
        this.localStorage = localStorage;
        this.appConfig = new AppConfig(localStorage);

        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        loadConfigValues();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("SYSTEM / CONFIGURATION & SIMULATION BUILDER");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("System Settings & Custom Topology Simulator");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Tune network probing parameters or build custom arbitrary network topologies for exam demonstrations.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        feedbackLabel.setStyle("-fx-text-fill: #35D7F2; -fx-font-size: 11px;");

        // Section 1: Probe Parameters
        VBox probeSettings = buildProbeSettingsCard();

        // Section 2: Custom Network Builder Simulator
        VBox simulator = buildSimulatorCard();

        // Section 3: Storage & Cache
        VBox storageCard = buildStorageCard();

        getChildren().addAll(heading, feedbackLabel, probeSettings, simulator, storageCard);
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

    private VBox buildSimulatorCard() {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(18));

        Label t = new Label("Custom Network Simulation Builder (Viva Mode)");
        t.getStyleClass().add("panel-heading");
        Label sub = new Label("Add custom routers and weighted links interactively to test graph algorithms on any topology without internet access.");
        sub.getStyleClass().add("panel-subtitle");

        // 1. Add Router
        newRouterIdField.setPromptText("e.g. R6");
        newRouterIdField.getStyleClass().add("router-selector");
        newRouterIdField.setPrefWidth(110);

        newRouterNameField.setPromptText("e.g. Core Router 6");
        newRouterNameField.getStyleClass().add("router-selector");
        newRouterNameField.setPrefWidth(160);

        Button addRouterBtn = new Button("Add Router  ＋");
        addRouterBtn.getStyleClass().add("calculate-button");
        addRouterBtn.setOnAction(e -> addCustomRouter());

        HBox routerRow = new HBox(12,
                new VBox(4, fieldLabel("ROUTER ID"), newRouterIdField),
                new VBox(4, fieldLabel("NAME (OPTIONAL)"), newRouterNameField),
                addRouterBtn
        );
        routerRow.setAlignment(Pos.BOTTOM_LEFT);

        // 2. Add Link
        linkSourceField.setPromptText("e.g. R1");
        linkSourceField.getStyleClass().add("router-selector");
        linkSourceField.setPrefWidth(90);

        linkDestField.setPromptText("e.g. R6");
        linkDestField.getStyleClass().add("router-selector");
        linkDestField.setPrefWidth(90);

        linkWeightField.setPromptText("e.g. 14.5");
        linkWeightField.getStyleClass().add("router-selector");
        linkWeightField.setPrefWidth(110);

        Button addLinkBtn = new Button("Connect Link  ⟷");
        addLinkBtn.getStyleClass().add("calculate-button");
        addLinkBtn.setOnAction(e -> addCustomLink());

        HBox linkRow = new HBox(12,
                new VBox(4, fieldLabel("SOURCE"), linkSourceField),
                new VBox(4, fieldLabel("DESTINATION"), linkDestField),
                new VBox(4, fieldLabel("WEIGHT / LATENCY"), linkWeightField),
                addLinkBtn
        );
        linkRow.setAlignment(Pos.BOTTOM_LEFT);

        // Action Reset Buttons
        Button resetSampleBtn = new Button("Restore 5-Router Sample Network  ⟲");
        resetSampleBtn.getStyleClass().add("calculate-button");
        resetSampleBtn.setOnAction(e -> {
            routeService.setGraph(SampleNetwork.createNetwork(), "Sample Network (5 Nodes)");
            feedbackLabel.setText("Restored standard sample network (R1..R5, 7 links).");
        });

        Button clearAllBtn = new Button("Clear Active Topology  🗑");
        clearAllBtn.getStyleClass().add("calculate-button");
        clearAllBtn.setOnAction(e -> {
            routeService.setGraph(new NetworkGraph(), "Empty Topology");
            feedbackLabel.setText("Active graph cleared. Ready for manual building.");
        });

        HBox resetRow = new HBox(12, resetSampleBtn, clearAllBtn);

        card.getChildren().addAll(t, sub, routerRow, linkRow, resetRow);
        return card;
    }

    private VBox buildStorageCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(18));

        Label t = new Label("Local Storage & Cache Manager");
        t.getStyleClass().add("panel-heading");

        Label pathLabel = new Label("Storage Directory: " + localStorage.getStorageDirectory().toAbsolutePath());
        pathLabel.setStyle("-fx-text-fill: #8192AA; -fx-font-family: 'Consolas', monospace; -fx-font-size: 11px;");

        Button purgeBtn = new Button("Purge History Cache");
        purgeBtn.getStyleClass().add("calculate-button");
        purgeBtn.setOnAction(e -> {
            localStorage.clearHistory();
            feedbackLabel.setText("Local history cache purged.");
        });

        card.getChildren().addAll(t, pathLabel, purgeBtn);
        return card;
    }

    private void addCustomRouter() {
        String id = newRouterIdField.getText().trim();
        String name = newRouterNameField.getText().trim();
        if (id.isEmpty()) {
            feedbackLabel.setText("Router ID cannot be empty.");
            return;
        }

        try {
            NetworkGraph current = routeService.getActiveGraph();
            if (current == null) {
                current = new NetworkGraph();
            }
            current.addRouter(new Router(id, name.isEmpty() ? id : name));
            routeService.setGraph(current, "Custom Topology");
            newRouterIdField.clear();
            newRouterNameField.clear();
            feedbackLabel.setText("Router " + id + " added to active topology.");
        } catch (Exception ex) {
            feedbackLabel.setText("Error adding router: " + ex.getMessage());
        }
    }

    private void addCustomLink() {
        String s = linkSourceField.getText().trim();
        String d = linkDestField.getText().trim();
        String wStr = linkWeightField.getText().trim();

        if (s.isEmpty() || d.isEmpty() || wStr.isEmpty()) {
            feedbackLabel.setText("Source, destination, and weight are required.");
            return;
        }

        try {
            double weight = Double.parseDouble(wStr);
            NetworkGraph current = routeService.getActiveGraph();
            if (current == null) {
                feedbackLabel.setText("Active graph does not exist.");
                return;
            }

            current.addConnection(s, d, weight);
            routeService.setGraph(current, "Custom Topology");
            linkWeightField.clear();
            feedbackLabel.setText("Connection " + s + " <---> " + d + " (Weight: " + weight + ") established.");
        } catch (NumberFormatException ex) {
            feedbackLabel.setText("Weight must be a valid positive number.");
        } catch (Exception ex) {
            feedbackLabel.setText("Error connecting link: " + ex.getMessage());
        }
    }

    private void loadConfigValues() {
        defaultTargetField.setText(appConfig.getDefaultTarget());
        maxHopsField.setText(String.valueOf(appConfig.getMaxHops()));
        timeoutField.setText(String.valueOf(appConfig.getTimeoutMs()));
    }

    private void saveConfigValues() {
        try {
            appConfig.setDefaultTarget(defaultTargetField.getText().trim());
            appConfig.setMaxHops(Integer.parseInt(maxHopsField.getText().trim()));
            appConfig.setTimeoutMs(Integer.parseInt(timeoutField.getText().trim()));
            appConfig.saveSettings();
            feedbackLabel.setText("Configuration saved successfully.");
        } catch (Exception ex) {
            feedbackLabel.setText("Invalid setting value: " + ex.getMessage());
        }
    }

    private Label fieldLabel(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("field-label");
        return l;
    }
}
