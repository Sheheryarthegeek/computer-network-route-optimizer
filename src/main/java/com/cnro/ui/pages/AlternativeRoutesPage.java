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
 * Dedicated Alternative Routes page for comparing Yen's K-Shortest loopless paths.
 */
public class AlternativeRoutesPage extends VBox {

    private final RouteService routeService;

    private ComboBox<String> sourceCombo;
    private ComboBox<String> destinationCombo;
    private ComboBox<Integer> kCombo;
    private Label summaryLabel;
    private VBox routesContainer;
    private TopologyCanvas canvas;

    public AlternativeRoutesPage(RouteService routeService) {
        this.routeService = routeService;
        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        routeService.addGraphChangeListener(this::refreshGraphData);
        routeService.addRouteChangeListener(this::refreshDisplay);
        refreshGraphData();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("MULTI-PATH ROUTING / YEN'S K-SHORTEST PATHS");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Alternative Route Comparison");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Evaluate ranked loopless fallback routes for fault tolerance, traffic engineering, and link congestion avoidance.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Control Toolbar
        HBox toolbar = buildControlBar();

        // Main layout: Route Cards on Left, Topology Canvas on Right
        HBox mainLayout = new HBox(18);

        VBox cardsPanel = buildCardsPanel();
        VBox canvasPanel = buildCanvasPanel();

        cardsPanel.setPrefWidth(420);
        cardsPanel.setMinWidth(360);
        HBox.setHgrow(canvasPanel, Priority.ALWAYS);

        mainLayout.getChildren().addAll(cardsPanel, canvasPanel);

        // Algorithm Educational Note
        VBox algoExpl = buildAlgorithmExplanation();

        getChildren().addAll(heading, toolbar, mainLayout, algoExpl);
    }

    private HBox buildControlBar() {
        HBox bar = new HBox(14);
        bar.setAlignment(Pos.BOTTOM_LEFT);
        bar.setPadding(new Insets(16));
        bar.getStyleClass().add("surface-panel");

        sourceCombo = new ComboBox<>();
        sourceCombo.getStyleClass().add("router-selector");
        sourceCombo.setPrefWidth(140);

        destinationCombo = new ComboBox<>();
        destinationCombo.getStyleClass().add("router-selector");
        destinationCombo.setPrefWidth(140);

        kCombo = new ComboBox<>();
        kCombo.getStyleClass().add("router-selector");
        kCombo.getItems().addAll(2, 3, 4, 5);
        kCombo.setValue(3);
        kCombo.setPrefWidth(90);

        Button compareBtn = new Button("Compare Alternative Routes  ↗");
        compareBtn.getStyleClass().add("calculate-button");
        compareBtn.setOnAction(e -> calculateAlternatives());

        VBox sBox = new VBox(4, fieldLabel("ORIGIN"), sourceCombo);
        VBox dBox = new VBox(4, fieldLabel("DESTINATION"), destinationCombo);
        VBox kBox = new VBox(4, fieldLabel("K (ROUTES)"), kCombo);

        bar.getChildren().addAll(sBox, dBox, kBox, compareBtn);
        return bar;
    }

    private VBox buildCardsPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(18));

        Label title = new Label("Ranked Path Candidates");
        title.getStyleClass().add("panel-heading");

        summaryLabel = new Label("Click Compare to calculate alternative loopless routes.");
        summaryLabel.getStyleClass().add("panel-subtitle");

        routesContainer = new VBox(10);

        panel.getChildren().addAll(title, summaryLabel, routesContainer);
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

    private VBox buildAlgorithmExplanation() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(16));
        box.getStyleClass().add("route-card");
        box.setStyle("-fx-background-radius: 8; -fx-border-radius: 8;");

        Label title = new Label("UNDER THE HOOD: YEN'S K-SHORTEST LOOPLESS PATHS ALGORITHM");
        title.getStyleClass().add("route-step-num");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 11px;");

        Label desc = new Label(
                "Yen's algorithm computes alternative paths by identifying 'spur nodes' along previously accepted shortest paths. " +
                "For each spur node, the algorithm divides the candidate into a fixed 'root path' and a temporary 'spur path' calculated via Dijkstra. " +
                "To prevent cycles and loops, edge banning is applied to links used by preceding routes, and node banning is applied to root nodes. " +
                "The lowest-cost candidate is iteratively polled from a Min-PriorityQueue, guaranteeing strict cost ranking."
        );
        desc.getStyleClass().add("route-card-meta");
        desc.setStyle("-fx-font-size: 11px;");
        desc.setWrapText(true);

        box.getChildren().addAll(title, desc);
        return box;
    }

    private void calculateAlternatives() {
        String src = sourceCombo.getValue();
        String dst = destinationCombo.getValue();
        if (src == null || dst == null) {
            summaryLabel.setText("Please choose both source and destination.");
            return;
        }
        if (src.equals(dst)) {
            summaryLabel.setText("Source and destination must be distinct.");
            return;
        }

        try {
            // Honour the K selected in the UI; this previously always used
            // the service default (3) regardless of the combo's value.
            int k = kCombo.getValue() != null ? kCombo.getValue() : RouteService.DEFAULT_ALTERNATIVES_K;
            routeService.calculateRoute(src, dst, k);
            refreshDisplay();
        } catch (Exception ex) {
            summaryLabel.setText("Error: " + ex.getMessage());
        }
    }

    private void refreshDisplay() {
        List<RouteResult> routes = routeService.getCurrentAlternatives();
        routesContainer.getChildren().clear();

        if (routes == null || routes.isEmpty()) {
            summaryLabel.setText("No alternative routes found.");
            Label none = new Label("Calculate a route to view alternatives.");
            none.getStyleClass().add("route-summary");
            routesContainer.getChildren().add(none);
            return;
        }

        summaryLabel.setText("Found " + routes.size() + " loopless paths ranked by total cost:");

        for (int i = 0; i < routes.size(); i++) {
            RouteResult route = routes.get(i);
            final int rank = i + 1;

            VBox card = new VBox(8);
            card.setPadding(new Insets(14));
            card.getStyleClass().add("route-card");
            if (i == 0) {
                card.getStyleClass().add("route-card-best");
            }
            card.setStyle("-fx-background-radius: 8; -fx-border-radius: 8;");

            HBox top = new HBox();
            top.setAlignment(Pos.CENTER_LEFT);
            Label rankLabel = new Label(i == 0 ? "★ BEST ROUTE (OPTIMAL)" : "ROUTE #" + rank + " (+" + String.format("%.1f", route.getCostDeltaPercent()) + "% cost)");
            rankLabel.getStyleClass().add(i == 0 ? "route-rank-best" : "route-rank-alt");
            rankLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 11px;");

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);

            Label cost = new Label("COST: " + String.format("%.2f", route.getTotalCost()));
            cost.getStyleClass().add("route-card-cost");
            cost.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");

            top.getChildren().addAll(rankLabel, sp, cost);

            Label path = new Label(route.getPathString());
            path.getStyleClass().add("route-card-path");
            path.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");

            Label hops = new Label("Hops: " + route.getHopCount() + "  |  Algorithm: Yen's Loopless");
            hops.getStyleClass().add("route-card-meta");
            hops.setStyle("-fx-font-size: 10.5px;");

            Button highlightBtn = new Button("Highlight on Canvas  ↗");
            highlightBtn.getStyleClass().add("calculate-button");
            highlightBtn.setOnAction(e -> {
                routeService.setCurrentRoute(route);
                canvas.setHighlightedRoute(route);
            });

            card.getChildren().addAll(top, path, hops, highlightBtn);
            routesContainer.getChildren().add(card);
        }

        canvas.setHighlightedRoute(routeService.getCurrentRoute());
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

        refreshDisplay();
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }
}
