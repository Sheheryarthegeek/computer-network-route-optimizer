package com.cnro.ui.pages;

import com.cnro.model.Connection;
import com.cnro.model.Router;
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
        Label sub = new Label("Pan, zoom, and click routers or connections to inspect network characteristics.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Control Toolbar
        HBox toolbar = buildToolbar();

        // Main Workspace: Canvas + Inspector
        HBox workspace = new HBox(18);

        VBox canvasPanel = buildCanvasPanel();
        VBox inspectorPanel = buildInspectorPanel();

        HBox.setHgrow(canvasPanel, Priority.ALWAYS);
        inspectorPanel.setPrefWidth(280);
        inspectorPanel.setMinWidth(250);
        inspectorPanel.setMaxWidth(320);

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
        Label hint = new Label("Click any router node or link connection on the canvas to inspect its parameters.");
        hint.getStyleClass().add("panel-subtitle");
        hint.setWrapText(true);
        inspectorDetails.getChildren().add(hint);

        panel.getChildren().addAll(inspectorType, inspectorTitle, inspectorDetails);
        return panel;
    }

    private void inspectRouter(Router r) {
        inspectorType.setText("ROUTER NODE");
        inspectorTitle.setText(r.getId());

        inspectorDetails.getChildren().clear();
        inspectorDetails.getChildren().addAll(
                detailRow("Node Identifier", r.getId()),
                detailRow("Display Name", r.getName()),
                detailRow("IP Address", r.getIpAddress().isEmpty() ? "192.168.1." + r.getId().hashCode() % 250 : r.getIpAddress())
        );

        if (routeService.getActiveGraph() != null) {
            List<Connection> conns = routeService.getActiveGraph().getConnectionsFrom(r.getId());
            inspectorDetails.getChildren().add(detailRow("Degree / Links", String.valueOf(conns.size())));

            Label linkHeading = new Label("CONNECTED NEIGHBORS");
            linkHeading.getStyleClass().add("mini-label");
            inspectorDetails.getChildren().add(linkHeading);

            for (Connection c : conns) {
                String desc = c.getDestination().getId() + " (Weight: " + String.format("%.1f", c.getWeight()) + ")";
                Label connLabel = new Label("•  " + desc);
                connLabel.setStyle("-fx-text-fill: #35D7F2; -fx-font-size: 11px;");
                inspectorDetails.getChildren().add(connLabel);
            }
        }
    }

    private void inspectConnection(Connection c) {
        inspectorType.setText("LINK CONNECTION");
        inspectorTitle.setText(c.getSource().getId() + " <---> " + c.getDestination().getId());

        inspectorDetails.getChildren().clear();
        inspectorDetails.getChildren().addAll(
                detailRow("Source Router", c.getSource().getId()),
                detailRow("Destination", c.getDestination().getId()),
                detailRow("Cost / Weight", String.format("%.2f ms", c.getWeight())),
                detailRow("Link Status", "UP / ACTIVE"),
                detailRow("Duplex Mode", "Full Duplex (Undirected)")
        );
    }

    private HBox detailRow(String key, String value) {
        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(6, 0, 6, 0));
        Label k = new Label(key);
        k.getStyleClass().add("detail-key");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label v = new Label(value);
        v.getStyleClass().add("detail-value");
        row.getChildren().addAll(k, sp, v);
        return row;
    }

    public void refresh() {
        if (routeService.getActiveGraph() != null) {
            canvas.setGraph(routeService.getActiveGraph());
            canvas.setHighlightedRoute(routeService.getCurrentRoute());
        }
    }
}
