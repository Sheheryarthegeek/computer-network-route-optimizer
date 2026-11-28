package com.cnro.ui.pages;

import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;
import com.cnro.service.RouteService;
import com.cnro.ui.components.TopologyCanvas;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Dedicated Route Planner Page with Dijkstra's algorithm step-by-step path breakdown.
 */
public class RoutePlannerPage extends VBox {

    private final RouteService routeService;

    private ComboBox<String> sourceCombo;
    private ComboBox<String> destinationCombo;
    private Label statusLabel;
    private VBox stepsContainer;
    private Label totalCostLabel;
    private Label totalHopsLabel;
    private TopologyCanvas canvas;

    public RoutePlannerPage(RouteService routeService) {
        this.routeService = routeService;
        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        routeService.addGraphChangeListener(this::refreshGraphData);
        routeService.addRouteChangeListener(this::refreshRouteDisplay);
        refreshGraphData();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("ALGORITHMIC PATHFINDING / DIJKSTRA");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Route Planner");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Find the guaranteed minimum-cost path between any two network nodes using Dijkstra's algorithm.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Planner Controls Panel
        VBox plannerBox = buildPlannerControls();

        // Step Breakdown + Canvas Side-by-side
        HBox body = new HBox(18);

        VBox stepsPanel = buildStepsPanel();
        VBox canvasPanel = buildCanvasPanel();

        stepsPanel.setPrefWidth(380);
        stepsPanel.setMinWidth(320);
        HBox.setHgrow(canvasPanel, Priority.ALWAYS);

        body.getChildren().addAll(stepsPanel, canvasPanel);

        getChildren().addAll(heading, plannerBox, body);
    }

    private VBox buildPlannerControls() {
        VBox panel = new VBox(14);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(20));

        sourceCombo = new ComboBox<>();
        sourceCombo.setMaxWidth(Double.MAX_VALUE);
        sourceCombo.getStyleClass().add("router-selector");

        destinationCombo = new ComboBox<>();
        destinationCombo.setMaxWidth(Double.MAX_VALUE);
        destinationCombo.getStyleClass().add("router-selector");

        VBox srcBox = new VBox(6, fieldLabel("ORIGIN ROUTER"), sourceCombo);
        VBox dstBox = new VBox(6, fieldLabel("DESTINATION ROUTER"), destinationCombo);
        HBox.setHgrow(srcBox, Priority.ALWAYS);
        HBox.setHgrow(dstBox, Priority.ALWAYS);

        Label arrow = new Label("➔");
        arrow.getStyleClass().add("planner-arrow");

        Button calcBtn = new Button("Execute Dijkstra Pathfinding  ↗");
        calcBtn.getStyleClass().add("calculate-button");
        calcBtn.setOnAction(e -> executeCalculation());

        HBox controls = new HBox(14, srcBox, arrow, dstBox, calcBtn);
        controls.setAlignment(Pos.BOTTOM_LEFT);

        statusLabel = new Label("Select source and destination nodes to begin shortest-path calculation.");
        statusLabel.getStyleClass().add("route-summary");
        statusLabel.setWrapText(true);

        panel.getChildren().addAll(controls, statusLabel);
        return panel;
    }

    private VBox buildStepsPanel() {
        VBox panel = new VBox(14);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(20));

        Label title = new Label("Path Step-by-Step Breakdown");
        title.getStyleClass().add("panel-heading");

        HBox summaryMetrics = new HBox(15);
        totalCostLabel = new Label("—");
        totalCostLabel.getStyleClass().add("route-step-num");
        totalCostLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        totalHopsLabel = new Label("—");
        totalHopsLabel.getStyleClass().add("selected-metric");
        totalHopsLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        summaryMetrics.getChildren().addAll(
                new VBox(4, fieldLabel("TOTAL COST"), totalCostLabel),
                new VBox(4, fieldLabel("TOTAL HOPS"), totalHopsLabel)
        );

        stepsContainer = new VBox(8);
        Label placeholder = new Label("No route calculated yet.");
        placeholder.getStyleClass().add("panel-subtitle");
        stepsContainer.getChildren().add(placeholder);

        panel.getChildren().addAll(title, summaryMetrics, stepsContainer);
        return panel;
    }

    private VBox buildCanvasPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(18));

        canvas = new TopologyCanvas(0, 480);
        StackPane frame = new StackPane(canvas);
        frame.setMinWidth(0);
        frame.setMinHeight(480);
        frame.setPrefHeight(480);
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

    private void executeCalculation() {
        String src = sourceCombo.getValue();
        String dst = destinationCombo.getValue();
        if (src == null || dst == null) {
            statusLabel.setText("Please select both source and destination routers.");
            return;
        }
        if (src.equals(dst)) {
            statusLabel.setText("Source and destination cannot be the same router.");
            return;
        }

        try {
            RouteResult result = routeService.calculateRoute(src, dst);
            if (!result.isRouteFound()) {
                statusLabel.setText("No path exists between " + src + " and " + dst + " (disconnected graph).");
                renderStepBreakdown(null);
            } else {
                statusLabel.setText("Shortest path computed successfully: " + result.getPathString());
                renderStepBreakdown(result);
            }
        } catch (Exception ex) {
            statusLabel.setText("Error: " + ex.getMessage());
        }
    }

    private void renderStepBreakdown(RouteResult result) {
        stepsContainer.getChildren().clear();
        if (result == null || !result.isRouteFound()) {
            totalCostLabel.setText("—");
            totalHopsLabel.setText("—");
            Label none = new Label("No route available.");
            none.getStyleClass().add("panel-subtitle");
            stepsContainer.getChildren().add(none);
            return;
        }

        totalCostLabel.setText(String.format("%.2f", result.getTotalCost()));
        totalHopsLabel.setText(String.valueOf(result.getHopCount()));

        List<Router> path = result.getPath();
        NetworkGraph graph = routeService.getActiveGraph();

        for (int i = 0; i < path.size() - 1; i++) {
            Router r1 = path.get(i);
            Router r2 = path.get(i + 1);

            double weight = 0.0;
            if (graph != null) {
                for (Connection c : graph.getConnectionsFrom(r1.getId())) {
                    if (c.getDestination().getId().equals(r2.getId())) {
                        weight = c.getWeight();
                        break;
                    }
                }
            }

            HBox stepRow = new HBox(10);
            stepRow.setAlignment(Pos.CENTER_LEFT);
            stepRow.setPadding(new Insets(10));
            stepRow.getStyleClass().add("route-step-row");
            stepRow.setStyle("-fx-background-radius: 6; -fx-border-radius: 6;");

            Label stepNum = new Label("HOP " + (i + 1));
            stepNum.getStyleClass().add("route-step-num");
            stepNum.setStyle("-fx-font-weight: bold; -fx-font-size: 10px;");
            stepNum.setMinWidth(50);

            Label link = new Label(r1.getId() + "  ➔  " + r2.getId());
            link.getStyleClass().add("route-step-link");
            link.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);

            Label cost = new Label("Cost: " + String.format("%.2f", weight));
            cost.getStyleClass().add("route-step-cost");
            cost.setStyle("-fx-font-size: 11px;");

            stepRow.getChildren().addAll(stepNum, link, sp, cost);
            stepsContainer.getChildren().add(stepRow);
        }
    }

    private void refreshGraphData() {
        NetworkGraph g = routeService.getActiveGraph();
        if (g == null) return;

        canvas.setGraph(g);

        String prevSrc = sourceCombo.getValue();
        String prevDst = destinationCombo.getValue();
        sourceCombo.getItems().clear();
        destinationCombo.getItems().clear();

        for (Router r : g.getRouters()) {
            sourceCombo.getItems().add(r.getId());
            destinationCombo.getItems().add(r.getId());
        }

        if (sourceCombo.getItems().contains(prevSrc)) {
            sourceCombo.setValue(prevSrc);
        } else if (!sourceCombo.getItems().isEmpty()) {
            sourceCombo.setValue(sourceCombo.getItems().get(0));
        }

        if (destinationCombo.getItems().contains(prevDst)) {
            destinationCombo.setValue(prevDst);
        } else if (destinationCombo.getItems().size() > 1) {
            destinationCombo.setValue(destinationCombo.getItems().get(destinationCombo.getItems().size() - 1));
        }

        refreshRouteDisplay();
    }

    private void refreshRouteDisplay() {
        RouteResult current = routeService.getCurrentRoute();
        canvas.setHighlightedRoute(current);
        renderStepBreakdown(current);
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }
}
