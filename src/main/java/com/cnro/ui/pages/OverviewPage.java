package com.cnro.ui.pages;

import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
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
 * Overview Operations Dashboard page.
 */
public class OverviewPage extends VBox {

    private final RouteService routeService;

    private Label routerCountVal;
    private Label connectionCountVal;
    private Label routeCalculationsVal;

    private Label selectedRouteVal;
    private Label selectedCostVal;
    private Label selectedHopsVal;
    private Label routeSummaryLabel;

    private ComboBox<String> sourceCombo;
    private ComboBox<String> destinationCombo;

    private TopologyCanvas canvas;
    private VBox alternativesContainer;

    public OverviewPage(RouteService routeService) {
        this.routeService = routeService;
        setSpacing(22);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();

        // Listen for graph changes to refresh UI
        routeService.addGraphChangeListener(this::refreshData);
        routeService.addRouteChangeListener(this::refreshRouteDisplay);

        refreshData();
    }

    private void buildUI() {
        // Page Intro
        VBox introText = new VBox(6);
        Label eyebrow = new Label("OVERVIEW / NETWORK OPERATIONS CENTER");
        eyebrow.getStyleClass().add("eyebrow");
        Label heading = new Label("Network Overview");
        heading.getStyleClass().add("page-heading");
        Label description = new Label(
                "Monitor infrastructure topology, view weighted connections, and calculate optimal paths in real-time."
        );
        description.getStyleClass().add("page-description");
        introText.getChildren().addAll(eyebrow, heading, description);

        // Metric Cards
        HBox metrics = new HBox(15,
                metricCard("01", "TOTAL ROUTERS", "0", "Discovered network nodes", "⌘", r -> routerCountVal = r),
                metricCard("02", "LINK CONNECTIONS", "0", "Weighted network links", "⟷", r -> connectionCountVal = r),
                metricCard("03", "ROUTES CALCULATED", "0", "Session calculations", "↗", r -> routeCalculationsVal = r)
        );

        // Workspace: Topology Preview + Insights Panel
        HBox workspace = new HBox(18);
        VBox topologyPanel = buildTopologyPanel();
        VBox insightPanel = buildInsightPanel();
        HBox.setHgrow(topologyPanel, Priority.ALWAYS);
        insightPanel.setPrefWidth(280);
        insightPanel.setMinWidth(250);
        insightPanel.setMaxWidth(320);
        workspace.getChildren().addAll(topologyPanel, insightPanel);

        // Route Planner Panel
        VBox plannerPanel = buildRoutePlannerPanel();

        // Alternative Routes Panel
        VBox alternativesPanel = buildAlternativesPanel();

        getChildren().addAll(introText, metrics, workspace, plannerPanel, alternativesPanel);
    }

    private VBox metricCard(String index, String title, String initialVal, String footText, String glyph, java.util.function.Consumer<Label> valBinder) {
        VBox card = new VBox(10);
        card.getStyleClass().add("metric-card");
        HBox.setHgrow(card, Priority.ALWAYS);

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        Label marker = new Label(index);
        marker.getStyleClass().add("metric-index");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label icon = new Label(glyph);
        icon.getStyleClass().add("metric-glyph");
        top.getChildren().addAll(marker, sp, icon);

        Label name = new Label(title);
        name.getStyleClass().add("metric-label");
        Label number = new Label(initialVal);
        number.getStyleClass().add("metric-value");
        valBinder.accept(number);
        Label foot = new Label(footText);
        foot.getStyleClass().add("metric-detail");

        card.getChildren().addAll(top, name, number, foot);
        return card;
    }

    private VBox buildTopologyPanel() {
        VBox panel = new VBox(14);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(20));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titles = new VBox(4);
        Label title = new Label("Network Topology Preview");
        title.getStyleClass().add("panel-heading");
        Label sub = new Label("Weighted graph visualizer showing routers and interconnections");
        sub.getStyleClass().add("panel-subtitle");
        titles.getChildren().addAll(title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label badge = new Label("●  ACTIVE TOPOLOGY");
        badge.getStyleClass().add("view-badge");
        header.getChildren().addAll(titles, spacer, badge);

        canvas = new TopologyCanvas(0, 400);
        StackPane canvasFrame = new StackPane(canvas);
        canvasFrame.setMinWidth(0);
        canvasFrame.setMinHeight(400);
        canvasFrame.setPrefHeight(400);
        canvasFrame.getStyleClass().add("topology-frame");

        canvasFrame.widthProperty().addListener((obs, oldW, newW) -> {
            Insets insets = canvasFrame.getInsets();
            double cw = newW.doubleValue() - insets.getLeft() - insets.getRight();
            canvas.setWidth(Math.max(0, cw));
            canvas.redraw();
        });

        HBox legend = new HBox(20,
                legendItem("#35D7F2", "Optimal Route"),
                legendItem("#26384F", "Physical Link"),
                legendItem("#1C7185", "Router Node")
        );
        legend.setAlignment(Pos.CENTER_LEFT);

        panel.getChildren().addAll(header, canvasFrame, legend);
        return panel;
    }

    private VBox buildInsightPanel() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("surface-panel");

        Label title = new Label("Network Insights");
        title.getStyleClass().add("panel-heading");
        Label sub = new Label("Topology characteristics");
        sub.getStyleClass().add("panel-subtitle");

        VBox healthCard = new VBox(8);
        healthCard.getStyleClass().add("health-card");
        HBox hh = new HBox();
        hh.setAlignment(Pos.CENTER_LEFT);
        Label ht = new Label("NETWORK HEALTH");
        ht.getStyleClass().add("mini-label");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label pill = new Label("OPERATIONAL");
        pill.getStyleClass().add("healthy-pill");
        hh.getChildren().addAll(ht, sp, pill);

        Label hv = new Label("100%");
        hv.getStyleClass().add("health-value");
        Label hn = new Label("All modeled routers responsive");
        hn.getStyleClass().add("metric-detail");
        healthCard.getChildren().addAll(hh, hv, hn);

        VBox selected = new VBox(8);
        selected.getStyleClass().add("selected-route-card");
        Label st = new Label("CURRENT PATH");
        st.getStyleClass().add("mini-label");
        selectedRouteVal = new Label("None selected");
        selectedRouteVal.getStyleClass().add("selected-route-value");

        Label costCap = new Label("TOTAL COST");
        costCap.getStyleClass().add("mini-label");
        selectedCostVal = new Label("—");
        selectedCostVal.getStyleClass().add("selected-metric");

        Label hopsCap = new Label("HOPS");
        hopsCap.getStyleClass().add("mini-label");
        selectedHopsVal = new Label("—");
        selectedHopsVal.getStyleClass().add("selected-metric");

        selected.getChildren().addAll(st, selectedRouteVal, costCap, selectedCostVal, hopsCap, selectedHopsVal);

        panel.getChildren().addAll(title, sub, healthCard, selected);
        return panel;
    }

    private VBox buildRoutePlannerPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("surface-panel");

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        VBox heading = new VBox(4);
        Label title = new Label("Route Planner");
        title.getStyleClass().add("panel-heading");
        Label sub = new Label("Calculate the lowest-cost path using Dijkstra's algorithm");
        sub.getStyleClass().add("panel-subtitle");
        heading.getChildren().addAll(title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label algoBadge = new Label("DIJKSTRA / O((V+E)logV)");
        algoBadge.getStyleClass().add("algorithm-pill");
        header.getChildren().addAll(heading, spacer, algoBadge);

        sourceCombo = new ComboBox<>();
        sourceCombo.setMaxWidth(Double.MAX_VALUE);
        sourceCombo.getStyleClass().add("router-selector");

        destinationCombo = new ComboBox<>();
        destinationCombo.setMaxWidth(Double.MAX_VALUE);
        destinationCombo.getStyleClass().add("router-selector");

        VBox srcBox = new VBox(6, fieldLabel("SOURCE ROUTER"), sourceCombo);
        VBox dstBox = new VBox(6, fieldLabel("DESTINATION ROUTER"), destinationCombo);
        HBox.setHgrow(srcBox, Priority.ALWAYS);
        HBox.setHgrow(dstBox, Priority.ALWAYS);

        Label arrow = new Label("→");
        arrow.getStyleClass().add("planner-arrow");

        Button calcBtn = new Button("Calculate Optimal Route  ↗");
        calcBtn.getStyleClass().add("calculate-button");
        calcBtn.setOnAction(e -> calculateCurrentRoute());

        HBox controls = new HBox(12, srcBox, arrow, dstBox, calcBtn);
        controls.setAlignment(Pos.BOTTOM_LEFT);

        routeSummaryLabel = new Label("Select source and destination routers to compute the lowest-cost path.");
        routeSummaryLabel.getStyleClass().add("route-summary");
        routeSummaryLabel.setWrapText(true);

        panel.getChildren().addAll(header, controls, routeSummaryLabel);
        return panel;
    }

    private VBox buildAlternativesPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("surface-panel");

        Label title = new Label("Alternative Routes (Yen's Algorithm)");
        title.getStyleClass().add("panel-heading");
        Label sub = new Label("Ranked loopless backup paths computed dynamically");
        sub.getStyleClass().add("panel-subtitle");

        alternativesContainer = new VBox(10);
        Label empty = new Label("Run a route calculation to compare alternative paths.");
        empty.getStyleClass().add("route-summary");
        alternativesContainer.getChildren().add(empty);

        panel.getChildren().addAll(title, sub, alternativesContainer);
        return panel;
    }

    private void calculateCurrentRoute() {
        String src = sourceCombo.getValue();
        String dst = destinationCombo.getValue();
        if (src == null || dst == null) {
            routeSummaryLabel.setText("Please select both source and destination routers.");
            return;
        }
        if (src.equals(dst)) {
            routeSummaryLabel.setText("Source and destination cannot be identical.");
            return;
        }

        try {
            RouteResult result = routeService.calculateRoute(src, dst);
            if (!result.isRouteFound()) {
                routeSummaryLabel.setText("No route exists between " + src + " and " + dst + " (disconnected graph).");
            } else {
                routeSummaryLabel.setText("OPTIMAL ROUTE: " + result.getPathString() +
                        "  |  Total Cost: " + String.format("%.2f", result.getTotalCost()) +
                        "  |  Hops: " + result.getHopCount());
            }
        } catch (Exception ex) {
            routeSummaryLabel.setText("Calculation error: " + ex.getMessage());
        }
    }

    public void refreshData() {
        NetworkGraph g = routeService.getActiveGraph();
        if (g == null) return;

        routerCountVal.setText(String.valueOf(g.getRouterCount()));
        connectionCountVal.setText(String.valueOf(g.getConnectionCount()));
        routeCalculationsVal.setText(String.valueOf(routeService.getSessionCalculationCount()));

        canvas.setGraph(g);

        // Update ComboBox items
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

    public void refreshRouteDisplay() {
        RouteResult route = routeService.getCurrentRoute();
        canvas.setHighlightedRoute(route);

        if (route == null || !route.isRouteFound()) {
            selectedRouteVal.setText("No route selected");
            selectedCostVal.setText("—");
            selectedHopsVal.setText("—");
            alternativesContainer.getChildren().clear();
            Label empty = new Label("Calculate a route to view alternative path comparison.");
            empty.getStyleClass().add("route-summary");
            alternativesContainer.getChildren().add(empty);
            return;
        }

        selectedRouteVal.setText(route.getPath().get(0).getId() + " → " + route.getPath().get(route.getPath().size() - 1).getId());
        selectedCostVal.setText(String.format("%.2f", route.getTotalCost()));
        selectedHopsVal.setText(String.valueOf(route.getHopCount()));

        displayAlternatives(routeService.getCurrentAlternatives());
    }

    private void displayAlternatives(List<RouteResult> routes) {
        alternativesContainer.getChildren().clear();
        if (routes == null || routes.isEmpty()) {
            Label empty = new Label("No alternative paths found for this source-destination pair.");
            empty.getStyleClass().add("route-summary");
            alternativesContainer.getChildren().add(empty);
            return;
        }

        for (int i = 0; i < routes.size(); i++) {
            RouteResult alt = routes.get(i);
            final int rank = i + 1;

            VBox card = new VBox(6);
            card.setPadding(new Insets(12));
            card.getStyleClass().add("route-card");
            if (i == 0) {
                card.getStyleClass().add("route-card-best");
            }
            card.setStyle("-fx-background-radius: 8; -fx-border-radius: 8;");

            HBox top = new HBox();
            top.setAlignment(Pos.CENTER_LEFT);
            Label rankLabel = new Label(i == 0 ? "★ OPTIMAL (ROUTE 1)" : "ALTERNATIVE " + rank + " (+" + String.format("%.1f", alt.getCostDeltaPercent()) + "%)");
            rankLabel.getStyleClass().add(i == 0 ? "route-rank-best" : "route-rank-muted");
            rankLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 10px;");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label cost = new Label("COST: " + String.format("%.2f", alt.getTotalCost()) + "  |  HOPS: " + alt.getHopCount());
            cost.getStyleClass().add("route-card-cost");
            cost.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");
            top.getChildren().addAll(rankLabel, sp, cost);

            Label pathLabel = new Label(alt.getPathString());
            pathLabel.getStyleClass().add("route-card-path");
            pathLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");

            Button pick = new Button("Visualize Route  ↗");
            pick.getStyleClass().add("calculate-button");
            pick.setOnAction(e -> {
                routeService.setCurrentRoute(alt);
            });

            card.getChildren().addAll(top, pathLabel, pick);
            alternativesContainer.getChildren().add(card);
        }
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    private HBox legendItem(String color, String label) {
        Region dot = new Region();
        dot.setMinSize(8, 8);
        dot.setMaxSize(8, 8);
        dot.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 4;");
        Label l = new Label(label);
        l.getStyleClass().add("legend-label");
        HBox b = new HBox(7, dot, l);
        b.setAlignment(Pos.CENTER_LEFT);
        return b;
    }
}
