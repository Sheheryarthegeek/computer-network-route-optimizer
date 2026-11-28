package com.cnro.ui.pages;

import com.cnro.model.Connection;
import com.cnro.model.Router;
import com.cnro.network.IpIntelligence;
import com.cnro.service.RouteService;
import com.cnro.ui.components.TopologyCanvas;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Dedicated Interactive Network Topology page with zoom, pan, and inspector panel.
 * Displays deep IP intelligence and simulation classifications for inspected elements.
 */
public class TopologyPage extends VBox {

    private final RouteService routeService;
    private TopologyCanvas canvas;

    private Label inspectorType;
    private Label inspectorTitle;
    private VBox inspectorDetails;

    public TopologyPage(RouteService routeService) {
        this.routeService = routeService;
        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        routeService.addGraphChangeListener(this::refresh);
        routeService.addRouteChangeListener(this::refresh);
        refresh();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("INFRASTRUCTURE / TOPOLOGY EXPLORER");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Network Topology Visualizer");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Pan, zoom, and click routers or connections to inspect network characteristics, PTR records, and routing metrics.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Control Toolbar
        HBox toolbar = buildToolbar();

        // Main Workspace: Canvas + Inspector
        HBox workspace = new HBox(18);

        VBox canvasPanel = buildCanvasPanel();
        VBox inspectorPanel = buildInspectorPanel();

        HBox.setHgrow(canvasPanel, Priority.ALWAYS);
        inspectorPanel.setPrefWidth(300);
        inspectorPanel.setMinWidth(270);
        inspectorPanel.setMaxWidth(340);

        workspace.getChildren().addAll(canvasPanel, inspectorPanel);

        getChildren().addAll(heading, toolbar, workspace);
    }

    private HBox buildToolbar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 16, 12, 16));
        bar.getStyleClass().add("surface-panel");

        Button zoomInBtn = new Button("＋  Zoom In");
        zoomInBtn.getStyleClass().add("calculate-button");
        zoomInBtn.setOnAction(e -> canvas.zoomIn());

        Button zoomOutBtn = new Button("－  Zoom Out");
        zoomOutBtn.getStyleClass().add("calculate-button");
        zoomOutBtn.setOnAction(e -> canvas.zoomOut());

        Button resetBtn = new Button("⟲  Reset View");
        resetBtn.getStyleClass().add("calculate-button");
        resetBtn.setOnAction(e -> canvas.resetView());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        TextField searchField = new TextField();
        searchField.setPromptText("Search router ID (e.g. R1)...");
        searchField.getStyleClass().add("router-selector");
        searchField.setPrefWidth(200);

        Button searchBtn = new Button("Find  🔍");
        searchBtn.getStyleClass().add("calculate-button");
        searchBtn.setOnAction(e -> {
            String query = searchField.getText().trim();
            if (!query.isEmpty() && routeService.getActiveGraph() != null) {
                Router found = routeService.getActiveGraph().getRouter(query);
                if (found != null) {
                    inspectRouter(found);
                }
            }
        });

        bar.getChildren().addAll(zoomInBtn, zoomOutBtn, resetBtn, sp, searchField, searchBtn);
        return bar;
    }

    private VBox buildCanvasPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(18));

        canvas = new TopologyCanvas(0, 520);
        canvas.setOnNodeSelected(this::inspectRouter);
        canvas.setOnEdgeSelected(this::inspectConnection);

        StackPane frame = new StackPane(canvas);
        frame.setMinWidth(0);
        frame.setMinHeight(520);
        frame.setPrefHeight(520);
        frame.getStyleClass().add("topology-frame");

        frame.widthProperty().addListener((obs, oldW, newW) -> {
            Insets insets = frame.getInsets();
            double cw = newW.doubleValue() - insets.getLeft() - insets.getRight();
            canvas.setWidth(Math.max(0, cw));
            canvas.redraw();
        });

        panel.getChildren().add(frame);
        return panel;
    }

    private VBox buildInspectorPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("surface-panel");

        inspectorType = new Label("INSPECTOR");
        inspectorType.getStyleClass().add("mini-label");

        inspectorTitle = new Label("Click an Element");
        inspectorTitle.getStyleClass().add("panel-heading");

        inspectorDetails = new VBox(10);
        inspectorDetails.getChildren().add(new Label("Select any router node or link on the canvas to view detailed configuration and measurements."));

        panel.getChildren().addAll(inspectorType, inspectorTitle, inspectorDetails);
        return panel;
    }

    private void inspectRouter(Router r) {
        inspectorType.setText(r.isSimulated() ? "SIMULATED ROUTER" : "DISCOVERED INTERNET ROUTER");
        inspectorTitle.setText(r.getId());

        inspectorDetails.getChildren().clear();
        inspectorDetails.getChildren().add(createField("Display Name", r.getName() != null ? r.getName() : "—"));
        inspectorDetails.getChildren().add(createField("Environment Mode", r.isSimulated() ? "Offline Simulation" : "Live Traceroute Probe"));

        if (r.getIntelligence() != null) {
            IpIntelligence intel = r.getIntelligence();
            inspectorDetails.getChildren().add(createField("IP Address", intel.getIpAddress()));
            inspectorDetails.getChildren().add(createField("Classification", intel.getClassification().getDisplayName()));
            inspectorDetails.getChildren().add(createField("PTR Hostname", intel.getResolvedHostname() != null ? intel.getResolvedHostname() : "Not Assigned"));
            inspectorDetails.getChildren().add(createField("Organization / ISP", intel.getOrganization() != null ? intel.getOrganization() : "—"));
            inspectorDetails.getChildren().add(createField("ASN", intel.getAsn() != null ? intel.getAsn() : "—"));
        }

        if (routeService.getActiveGraph() != null) {
            int degree = routeService.getActiveGraph().getDegree(r.getId());
            inspectorDetails.getChildren().add(createField("Connected Degree", String.valueOf(degree)));

            List<Connection> conns = routeService.getActiveGraph().getConnectionsFrom(r.getId());
            StringBuilder sb = new StringBuilder();
            for (Connection c : conns) {
                Router neighbor = c.getOtherRouter(r);
                sb.append(neighbor.getId()).append(" (cost ").append(String.format("%.1f", c.getWeight())).append("), ");
            }
            if (!sb.isEmpty()) {
                sb.setLength(sb.length() - 2);
            }
            inspectorDetails.getChildren().add(createField("Neighbors", sb.isEmpty() ? "Isolated" : sb.toString()));
        }
    }

    private void inspectConnection(Connection c) {
        inspectorType.setText("NETWORK CONNECTION");
        inspectorTitle.setText(c.getSource().getId() + " ⇄ " + c.getDestination().getId());

        inspectorDetails.getChildren().clear();
        inspectorDetails.getChildren().add(createField("Source Vertex", c.getSource().getId() + " (" + c.getSource().getName() + ")"));
        inspectorDetails.getChildren().add(createField("Destination Vertex", c.getDestination().getId() + " (" + c.getDestination().getName() + ")"));
        inspectorDetails.getChildren().add(createField("Metric Weight (Cost)", String.format("%.2f ms", c.getWeight())));
        inspectorDetails.getChildren().add(createField("Link State", "OPERATIONAL"));
    }

    private VBox createField(String label, String value) {
        VBox box = new VBox(2);
        Label lbl = new Label(label);
        lbl.getStyleClass().add("mini-label");
        Label val = new Label(value);
        val.setStyle("-fx-font-weight: 600; -fx-font-size: 12px;");
        val.setWrapText(true);
        box.getChildren().addAll(lbl, val);
        return box;
    }

    private void refresh() {
        if (canvas != null && routeService.getActiveGraph() != null) {
            canvas.setGraph(routeService.getActiveGraph());
            canvas.setHighlightedRoute(routeService.getLastRoute());
        }
    }
}
