package com.cnro;

import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.AlternativeRoutes;
import com.cnro.algorithms.RouteResult;
import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.SelectionMode;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class App extends Application {

    private static final Color CYAN = Color.web("#35D7F2");
    private static final Color CYAN_SOFT = Color.web("#1C7185");
    private static final Color MUTED = Color.web("#8192AA");
    private static final Color EDGE = Color.web("#34465F");
    private static final Color PANEL_INNER = Color.web("#0B1424");

    private final NetworkGraph graph = SampleNetwork.createNetwork();
    private final Dijkstra dijkstra = new Dijkstra();
    private final AlternativeRoutes alternativeRoutes = new AlternativeRoutes();

    private Canvas topologyCanvas;
    private ScrollPane mainScroll;
    private VBox dashboardContent;
    private final ObservableList<RouteHistoryEntry> routeHistory = FXCollections.observableArrayList();
    private static final DateTimeFormatter HISTORY_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");
    private Label routeSummary;
    private Label selectedRouteValue;
    private Label selectedCostValue;
    private Label selectedHopsValue;
    private Label activeRoutesValue;
    private VBox alternativeRoutesContainer;
    private String currentSourceId;
    private String currentDestinationId;

    private int routeCalculations = 0;
    private List<Router> currentPath = Collections.emptyList();

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        VBox sidebar = buildSidebar();
        VBox mainArea = new VBox(0);
        mainArea.getStyleClass().add("main-area");

        HBox topbar = buildTopbar();
        dashboardContent = buildDashboardContent();
        mainScroll = new ScrollPane(dashboardContent);
        mainScroll.setFitToWidth(true);
        mainScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        mainScroll.getStyleClass().add("dashboard-scroll");
        VBox.setVgrow(mainScroll, Priority.ALWAYS);

        mainArea.getChildren().addAll(topbar, mainScroll);
        root.setLeft(sidebar);
        root.setCenter(mainArea);

        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double sceneWidth = Math.min(1480, visualBounds.getWidth() - 40);
        double sceneHeight = Math.min(940, visualBounds.getHeight() - 80);
        Scene scene = new Scene(root, sceneWidth, sceneHeight);
        var css = getClass().getResource("/css/dashboard.css");
        if (css == null) {
            throw new IllegalStateException(
                "Cannot find /css/dashboard.css. Check src/main/resources/css/dashboard.css"
            );
        }
        scene.getStylesheets().add(css.toExternalForm());

        stage.setTitle("CNRO | Network Operations Center");
        stage.setMinWidth(Math.min(900, sceneWidth));
        stage.setMinHeight(Math.min(620, sceneHeight));
        stage.setScene(scene);
        stage.show();

        topologyCanvas.widthProperty().addListener((obs, oldValue, newValue) ->
            drawNetwork(topologyCanvas, graph, currentPath));
        topologyCanvas.heightProperty().addListener((obs, oldValue, newValue) ->
            drawNetwork(topologyCanvas, graph, currentPath));
        drawNetwork(topologyCanvas, graph, currentPath);
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(10);
        sidebar.setPrefWidth(226);
        sidebar.setMinWidth(226);
        sidebar.setPadding(new Insets(28, 17, 22, 17));
        sidebar.getStyleClass().add("sidebar");

        Label brand = new Label("CNRO");
        brand.getStyleClass().add("brand-mark");
        Label brandCaption = new Label("NETWORK ROUTE OPTIMIZER");
        brandCaption.getStyleClass().add("brand-caption");

        VBox brandBlock = new VBox(5, brand, brandCaption);
        brandBlock.setPadding(new Insets(4, 10, 28, 10));

        Label section = new Label("WORKSPACE");
        section.getStyleClass().add("sidebar-section-label");

        Button overview = navButton("▦", "Overview", true);
        Button topology = navButton("⌘", "Network topology", false);
        Button route = navButton("⇄", "Route planner", false);
        Button history = navButton("◷", "Route history", false);
        Button liveNetwork = navButton("◎", "Live Network", false);

        overview.setOnAction(event -> mainScroll.setContent(dashboardContent));
        topology.setOnAction(event -> {
            mainScroll.setContent(dashboardContent);
            javafx.application.Platform.runLater(() -> topologyCanvas.requestFocus());
        });
        route.setOnAction(event -> {
            mainScroll.setContent(dashboardContent);
            javafx.application.Platform.runLater(() -> routeSummary.requestFocus());
        });
        history.setOnAction(event -> {
            // Replace the dashboard with the history page and reset the scroll
            // position so the new page is visible from its heading.
            mainScroll.setContent(buildHistoryPage());
            mainScroll.setHvalue(0);
            mainScroll.setVvalue(0);
            javafx.application.Platform.runLater(() -> {
                mainScroll.setHvalue(0);
                mainScroll.setVvalue(0);
            });
        });

        liveNetwork.setOnAction(event -> {
    mainScroll.setContent(new LiveNetworkPage());
    mainScroll.setHvalue(0);
    mainScroll.setVvalue(0);
});

        Label toolsSection = new Label("SYSTEM");
        toolsSection.getStyleClass().add("sidebar-section-label");
        Button settings = navButton("⚙", "Configuration", false);

        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);

        VBox statusCard = new VBox(8);
        statusCard.getStyleClass().add("sidebar-status-card");
        HBox statusLine = new HBox(8, statusDot(), new Label("NETWORK ONLINE"));
        statusLine.setAlignment(Pos.CENTER_LEFT);
        Label statusHint = new Label("Simulation environment ready");
        statusHint.getStyleClass().add("sidebar-status-hint");
        statusCard.getChildren().addAll(statusLine, statusHint);



        sidebar.getChildren().addAll(
    brandBlock, section, overview, topology, route,
    history, liveNetwork,
    toolsSection, settings, push, statusCard
);
        return sidebar;
    }

    private Button navButton(String glyph, String text, boolean active) {
        Label icon = new Label(glyph);
        icon.getStyleClass().add("nav-glyph");
        Label name = new Label(text);
        name.getStyleClass().add("nav-label");
        HBox content = new HBox(13, icon, name);
        content.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.getStyleClass().add(active ? "nav-button-active" : "nav-button");
        return button;
    }

    private HBox buildTopbar() {
        HBox topbar = new HBox(14);
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.setPadding(new Insets(17, 30, 17, 30));
        topbar.getStyleClass().add("topbar");

        VBox heading = new VBox(3);
        Label title = new Label("Network operations");
        title.getStyleClass().add("topbar-title");
        Label subtitle = new Label("Monitor infrastructure and calculate efficient paths");
        subtitle.getStyleClass().add("topbar-subtitle");
        heading.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox status = new HBox(9, statusDot(), new Label("ALL SYSTEMS NORMAL"));
        status.setAlignment(Pos.CENTER);
        status.getStyleClass().add("topbar-status");

        Label environment = new Label("LOCAL SIMULATION");
        environment.getStyleClass().add("environment-pill");

        topbar.getChildren().addAll(heading, spacer, environment, status);
        return topbar;
    }

    private VBox buildDashboardContent() {
        VBox content = new VBox(22);
        content.setPadding(new Insets(28, 30, 34, 30));
        content.getStyleClass().add("dashboard-content");

        HBox pageIntro = new HBox(15);
        pageIntro.setAlignment(Pos.CENTER_LEFT);
        VBox introText = new VBox(6);
        Label eyebrow = new Label("OVERVIEW / LIVE SIMULATION");
        eyebrow.getStyleClass().add("eyebrow");
        Label heading = new Label("Network dashboard");
        heading.getStyleClass().add("page-heading");
        Label description = new Label(
            "A real-time view of your modeled network and shortest-path calculations."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-description");
        introText.getChildren().addAll(eyebrow, heading, description);
        pageIntro.getChildren().add(introText);

        HBox metrics = new HBox(15,
            metricCard("01", "TOTAL ROUTERS", String.valueOf(graph.getRouterCount()),
                "Network nodes", "⌘"),
            metricCard("02", "LINK CONNECTIONS", String.valueOf(graph.getConnectionCount()),
                "Weighted network links", "⟷"),
            metricCard("03", "ROUTES CALCULATED", "0",
                "This session", "↗")
        );
        activeRoutesValue = (Label) ((VBox) metrics.getChildren().get(2)).getChildren().get(2);

        HBox workspace = new HBox(18);
        VBox topologyPanel = buildTopologyPanel();
        VBox insightPanel = buildInsightPanel();
        HBox.setHgrow(topologyPanel, Priority.ALWAYS);
        topologyPanel.setMinWidth(0);
        insightPanel.setPrefWidth(250);
        insightPanel.setMinWidth(220);
        insightPanel.setMaxWidth(300);
        workspace.getChildren().addAll(topologyPanel, insightPanel);

        VBox planner = buildRoutePlanner();
        VBox alternatives = buildAlternativeRoutesPanel();

        content.getChildren().addAll(pageIntro, metrics, workspace, planner, alternatives);
        return content;
    }

    private VBox metricCard(String index, String title, String value,
                            String detail, String glyph) {
        VBox card = new VBox(12);
        card.getStyleClass().add("metric-card");
        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        Label marker = new Label(index);
        marker.getStyleClass().add("metric-index");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label icon = new Label(glyph);
        icon.getStyleClass().add("metric-glyph");
        top.getChildren().addAll(marker, spacer, icon);

        Label name = new Label(title);
        name.getStyleClass().add("metric-label");
        Label number = new Label(value);
        number.getStyleClass().add("metric-value");
        Label foot = new Label(detail);
        foot.getStyleClass().add("metric-detail");
        card.getChildren().addAll(top, name, number, foot);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox buildTopologyPanel() {
        VBox panel = new VBox(16);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(21));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titles = new VBox(5);
        Label title = new Label("Network topology");
        title.getStyleClass().add("panel-heading");
        Label sub = new Label("Router relationships and weighted links");
        sub.getStyleClass().add("panel-subtitle");
        titles.getChildren().addAll(title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label badge = new Label("●  GRAPH VIEW");
        badge.getStyleClass().add("view-badge");
        header.getChildren().addAll(titles, spacer, badge);

        topologyCanvas = new Canvas(0, 430);

        StackPane canvasFrame = new StackPane(topologyCanvas);
        canvasFrame.setMinWidth(0);
        canvasFrame.setMinHeight(430);
        canvasFrame.setPrefHeight(430);
        canvasFrame.setMaxWidth(Double.MAX_VALUE);
        canvasFrame.getStyleClass().add("topology-frame");

        canvasFrame.widthProperty().addListener((obs, oldWidth, newWidth) -> {
            Insets frameInsets = canvasFrame.getInsets();
            double contentWidth = newWidth.doubleValue()
                - frameInsets.getLeft() - frameInsets.getRight();
            topologyCanvas.setWidth(Math.max(0, contentWidth));
            drawNetwork(topologyCanvas, graph, currentPath);
        });

        VBox.setVgrow(canvasFrame, Priority.ALWAYS);

        HBox legend = new HBox(18,
            legendItem("#35D7F2", "Selected route"),
            legendItem("#53657E", "Available connection"),
            legendItem("#1C7185", "Router node")
        );
        legend.setAlignment(Pos.CENTER_LEFT);
        panel.getChildren().addAll(header, canvasFrame, legend);
        return panel;
    }

    private VBox buildInsightPanel() {
        VBox panel = new VBox(17);
        panel.setPadding(new Insets(21));
        panel.getStyleClass().add("surface-panel");
        panel.setPrefWidth(285);

        Label title = new Label("Network insights");
        title.getStyleClass().add("panel-heading");
        Label subtitle = new Label("Current simulation snapshot");
        subtitle.getStyleClass().add("panel-subtitle");

        VBox health = new VBox(9);
        health.getStyleClass().add("health-card");
        HBox healthHeader = new HBox();
        healthHeader.setAlignment(Pos.CENTER_LEFT);
        Label healthTitle = new Label("NETWORK HEALTH");
        healthTitle.getStyleClass().add("mini-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label healthy = new Label("STABLE");
        healthy.getStyleClass().add("healthy-pill");
        healthHeader.getChildren().addAll(healthTitle, spacer, healthy);
        Label healthValue = new Label("100%");
        healthValue.getStyleClass().add("health-value");
        Label healthNote = new Label("All modeled routers are available");
        healthNote.getStyleClass().add("metric-detail");
        health.getChildren().addAll(healthHeader, healthValue, healthNote);

        VBox details = new VBox(0);
        details.getStyleClass().add("insight-list");
        details.getChildren().addAll(
            detailRow("Routers", String.valueOf(graph.getRouterCount())),
            detailRow("Connections", String.valueOf(graph.getConnectionCount())),
            detailRow("Graph type", "Undirected"),
            detailRow("Route algorithm", "Dijkstra"),
            detailRow("Edge weights", "Simulated cost")
        );

        VBox selected = new VBox(9);
        selected.getStyleClass().add("selected-route-card");
        Label selectedTitle = new Label("SELECTED ROUTE");
        selectedTitle.getStyleClass().add("mini-label");
        selectedRouteValue = new Label("No route yet");
        selectedRouteValue.getStyleClass().add("selected-route-value");
        Label costCaption = new Label("TOTAL COST");
        costCaption.getStyleClass().add("mini-label");
        selectedCostValue = new Label("—");
        selectedCostValue.getStyleClass().add("selected-metric");
        Label hopsCaption = new Label("HOPS");
        hopsCaption.getStyleClass().add("mini-label");
        selectedHopsValue = new Label("—");
        selectedHopsValue.getStyleClass().add("selected-metric");
        selected.getChildren().addAll(selectedTitle, selectedRouteValue,
            costCaption, selectedCostValue, hopsCaption, selectedHopsValue);

        panel.getChildren().addAll(title, subtitle, health, details, selected);
        return panel;
    }

    private VBox buildRoutePlanner() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(21));
        panel.getStyleClass().add("surface-panel");

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        VBox heading = new VBox(5);
        Label title = new Label("Route planner");
        title.getStyleClass().add("panel-heading");
        Label sub = new Label("Calculate the lowest-cost path between two routers");
        sub.getStyleClass().add("panel-subtitle");
        heading.getChildren().addAll(title, sub);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label algorithm = new Label("DIJKSTRA / PRIORITY QUEUE");
        algorithm.getStyleClass().add("algorithm-pill");
        header.getChildren().addAll(heading, spacer, algorithm);

        ComboBox<String> source = routerSelector("R1");
        ComboBox<String> destination = routerSelector("R5");

        VBox sourceBox = fieldBox("SOURCE ROUTER", source);
        VBox destinationBox = fieldBox("DESTINATION ROUTER", destination);

        Label arrow = new Label("→");
        arrow.getStyleClass().add("planner-arrow");
        Button calculate = new Button("Calculate optimal route  ↗");
        calculate.getStyleClass().add("calculate-button");
        calculate.setOnAction(event ->
            calculateRoute(source.getValue(), destination.getValue())
        );

        HBox controls = new HBox(13, sourceBox, arrow, destinationBox, calculate);
        controls.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(sourceBox, Priority.ALWAYS);
        HBox.setHgrow(destinationBox, Priority.ALWAYS);
        sourceBox.setMaxWidth(Double.MAX_VALUE);
        destinationBox.setMaxWidth(Double.MAX_VALUE);

        routeSummary = new Label("Choose a source and destination to calculate a route.");
        routeSummary.setWrapText(true);
        routeSummary.getStyleClass().add("route-summary");

        panel.getChildren().addAll(header, controls, routeSummary);
        return panel;
    }

    private VBox buildAlternativeRoutesPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(21));
        panel.getStyleClass().add("surface-panel");

        Label title = new Label("Alternative route comparison");
        title.getStyleClass().add("panel-heading");
        Label subtitle = new Label(
            "Compare up to three loopless routes ranked by total simulated cost."
        );
        subtitle.getStyleClass().add("panel-subtitle");

        alternativeRoutesContainer = new VBox(10);
        Label empty = new Label("Calculate a route to see the best alternatives.");
        empty.getStyleClass().add("route-summary");
        alternativeRoutesContainer.getChildren().add(empty);

        panel.getChildren().addAll(title, subtitle, alternativeRoutesContainer);
        return panel;
    }

    private void displayAlternativeRoutes(List<RouteResult> routes) {
        if (alternativeRoutesContainer == null) return;
        alternativeRoutesContainer.getChildren().clear();

        if (routes.isEmpty()) {
            Label empty = new Label("No alternative routes are available for this pair of routers.");
            empty.getStyleClass().add("route-summary");
            alternativeRoutesContainer.getChildren().add(empty);
            return;
        }

        for (int i = 0; i < routes.size(); i++) {
            final int routeNumber = i + 1;
            RouteResult route = routes.get(i);
            String pathText = String.join("  →  ",
                route.getPath().stream().map(Router::getId).toList());

            VBox card = new VBox(8);
            card.setPadding(new Insets(14));
            card.setStyle(
                "-fx-background-color: #0B1424;" +
                "-fx-background-radius: 12;" +
                "-fx-border-color: " + (i == 0 ? "#35D7F2" : "#26384F") + ";" +
                "-fx-border-radius: 12;"
            );

            HBox top = new HBox(10);
            top.setAlignment(Pos.CENTER_LEFT);
            Label rank = new Label(i == 0 ? "BEST ROUTE" : "ALTERNATIVE " + routeNumber);
            rank.setStyle("-fx-text-fill: " + (i == 0 ? "#35D7F2" : "#8192AA") + "; -fx-font-size: 10px; -fx-font-weight: bold;");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label cost = new Label("COST  " + route.getTotalCost());
            cost.setStyle("-fx-text-fill: #EAF7FC; -fx-font-size: 12px; -fx-font-weight: bold;");
            top.getChildren().addAll(rank, spacer, cost);

            Label path = new Label(pathText);
            path.setWrapText(true);
            path.setStyle("-fx-text-fill: #EAF7FC; -fx-font-size: 14px; -fx-font-weight: bold;");

            Label hops = new Label("HOPS  " + route.getHopCount());
            hops.setStyle("-fx-text-fill: #8192AA; -fx-font-size: 11px;");

            Button select = new Button("Show this route  ↗");
            select.getStyleClass().add("calculate-button");
            select.setOnAction(event -> selectAlternativeRoute(route, routeNumber));
            card.getChildren().addAll(top, path, hops, select);
            alternativeRoutesContainer.getChildren().add(card);
        }
    }

    private void selectAlternativeRoute(RouteResult route, int routeNumber) {
        currentPath = route.getPath();
        selectedRouteValue.setText(currentSourceId + "  →  " + currentDestinationId);
        selectedCostValue.setText(String.valueOf(route.getTotalCost()));
        selectedHopsValue.setText(String.valueOf(route.getHopCount()));
        String pathText = String.join("  →  ",
            route.getPath().stream().map(Router::getId).toList());
        routeSummary.setText(
            "SELECTED ROUTE " + routeNumber + "     " + pathText +
            "        |        TOTAL COST  " + route.getTotalCost() +
            "        |        HOPS  " + route.getHopCount()
        );
        routeHistory.add(new RouteHistoryEntry(
            currentSourceId,
            currentDestinationId,
            pathText,
            String.valueOf(route.getTotalCost()),
            String.valueOf(route.getHopCount()),
            "Yen's K-Shortest Paths",
            LocalDateTime.now().format(HISTORY_TIME),
            List.copyOf(route.getPath()),
            route.getTotalCost()
        ));
        drawNetwork(topologyCanvas, graph, currentPath);
    }

    private ComboBox<String> routerSelector(String initial) {
        ComboBox<String> selector = new ComboBox<>();
        for (Router router : graph.getRouters()) {
            selector.getItems().add(router.getId());
        }
        selector.setValue(initial);
        selector.setMaxWidth(Double.MAX_VALUE);
        selector.getStyleClass().add("router-selector");
        return selector;
    }

    private VBox fieldBox(String caption, ComboBox<String> selector) {
        Label label = new Label(caption);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(8, label, selector);
        return box;
    }

    private void calculateRoute(String sourceId, String destinationId) {
        if (sourceId == null || destinationId == null) {
            routeSummary.setText("Please select both source and destination routers.");
            return;
        }
        if (sourceId.equals(destinationId)) {
            routeSummary.setText("Choose two different routers to calculate a route.");
            return;
        }

        try {
            RouteResult result = dijkstra.findShortestPath(graph, sourceId, destinationId);
            if (!result.isRouteFound()) {
                currentPath = Collections.emptyList();
                routeSummary.setText("No route exists between the selected routers.");
                selectedRouteValue.setText("No route found");
                selectedCostValue.setText("—");
                selectedHopsValue.setText("—");
                displayAlternativeRoutes(Collections.emptyList());
            } else {
                currentSourceId = sourceId;
                currentDestinationId = destinationId;
                currentPath = result.getPath();
                List<RouteResult> alternatives = alternativeRoutes.findKShortestPaths(
                    graph, sourceId, destinationId, 3
                );
                displayAlternativeRoutes(alternatives);
                routeCalculations++;
                activeRoutesValue.setText(String.valueOf(routeCalculations));
                routeHistory.add(new RouteHistoryEntry(
                    sourceId,
                    destinationId,
                    String.join(" → ", result.getPath().stream().map(Router::getId).toList()),
                    String.valueOf(result.getTotalCost()),
                    String.valueOf(result.getHopCount()),
                    "Dijkstra",
                    LocalDateTime.now().format(HISTORY_TIME),
                    List.copyOf(result.getPath()),
                    result.getTotalCost()
                ));

                String pathText = String.join("  →  ",
                    result.getPath().stream().map(Router::getId).toList());
                routeSummary.setText(
                    "OPTIMAL PATH     " + pathText +
                    "        |        TOTAL COST  " + result.getTotalCost() +
                    "        |        HOPS  " + result.getHopCount()
                );
                selectedRouteValue.setText(sourceId + "  →  " + destinationId);
                selectedCostValue.setText(String.valueOf(result.getTotalCost()));
                selectedHopsValue.setText(String.valueOf(result.getHopCount()));
            }
            drawNetwork(topologyCanvas, graph, currentPath);
        } catch (IllegalArgumentException exception) {
            routeSummary.setText(exception.getMessage());
        }
    }


    private VBox buildHistoryPage() {
        VBox page = new VBox(20);
        page.setPadding(new Insets(28, 30, 34, 30));
        page.getStyleClass().add("dashboard-content");

        Label eyebrow = new Label("WORKSPACE / SESSION RECORDS");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Route history");
        title.getStyleClass().add("page-heading");
        Label subtitle = new Label("Review previous shortest-path calculations from this session.");
        subtitle.getStyleClass().add("page-description");

        HBox heading = new HBox(12);
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox headingText = new VBox(6, eyebrow, title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button clearButton = new Button("Clear history");
        clearButton.getStyleClass().add("calculate-button");
        clearButton.setOnAction(event -> routeHistory.clear());
        heading.getChildren().addAll(headingText, spacer, clearButton);

        Label hint = new Label("Select a row to restore that route on the network topology.");
        hint.getStyleClass().add("panel-subtitle");

        TableView<RouteHistoryEntry> table = new TableView<>(routeHistory);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        table.setPlaceholder(new Label("No routes calculated yet. Open Route planner and calculate a route."));
        table.setPrefHeight(430);
        table.setMinHeight(260);
        table.getStyleClass().add("route-history-table");

        table.getColumns().add(historyColumn("TIME", RouteHistoryEntry::time, 1.4));
        table.getColumns().add(historyColumn("SOURCE", RouteHistoryEntry::source, 0.7));
        table.getColumns().add(historyColumn("DESTINATION", RouteHistoryEntry::destination, 0.8));
        table.getColumns().add(historyColumn("SHORTEST PATH", RouteHistoryEntry::pathText, 2.0));
        table.getColumns().add(historyColumn("TOTAL COST", RouteHistoryEntry::cost, 0.8));
        table.getColumns().add(historyColumn("HOPS", RouteHistoryEntry::hops, 0.5));
        table.getColumns().add(historyColumn("ALGORITHM", RouteHistoryEntry::algorithm, 0.8));

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldEntry, entry) -> {
            if (entry != null) {
                currentPath = entry.path();
                selectedRouteValue.setText(entry.source() + " → " + entry.destination());
                selectedCostValue.setText(entry.cost());
                selectedHopsValue.setText(entry.hops());
                drawNetwork(topologyCanvas, graph, currentPath);
            }
        });

        Label count = new Label();
        count.getStyleClass().add("panel-subtitle");
        count.textProperty().bind(javafx.beans.binding.Bindings.format(
            "Saved calculations in this session: %d",
            javafx.beans.binding.Bindings.size(routeHistory)
        ));

        VBox panel = new VBox(14, hint, table, count);
        panel.setPadding(new Insets(21));
        panel.getStyleClass().add("surface-panel");
        page.getChildren().addAll(heading, panel);
        return page;
    }

    private TableColumn<RouteHistoryEntry, String> historyColumn(
            String title, java.util.function.Function<RouteHistoryEntry, String> getter,
            double widthWeight) {
        TableColumn<RouteHistoryEntry, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(getter.apply(data.getValue())));
        column.setMinWidth(65);
        column.setPrefWidth(100 * widthWeight);
        return column;
    }

    private record RouteHistoryEntry(
            String source, String destination, String pathText, String cost,
            String hops, String algorithm, String time, List<Router> path, double numericCost) { }

    private HBox detailRow(String key, String value) {
        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(11, 0, 11, 0));
        Label left = new Label(key);
        left.getStyleClass().add("detail-key");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label right = new Label(value);
        right.getStyleClass().add("detail-value");
        row.getChildren().addAll(left, spacer, right);
        return row;
    }

    private HBox legendItem(String color, String text) {
        Region swatch = new Region();
        swatch.setMinSize(8, 8);
        swatch.setMaxSize(8, 8);
        swatch.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10;");
        Label label = new Label(text);
        label.getStyleClass().add("legend-label");
        HBox item = new HBox(8, swatch, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private Region statusDot() {
        Region dot = new Region();
        dot.setMinSize(7, 7);
        dot.setMaxSize(7, 7);
        dot.getStyleClass().add("status-dot");
        return dot;
    }

    private void drawNetwork(Canvas canvas, NetworkGraph network, List<Router> highlightedPath) {
        if (canvas == null) return;

        double width = canvas.getWidth();
        double height = canvas.getHeight();
        if (width <= 0 || height <= 0) return;

        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, width, height);
        gc.setFill(PANEL_INNER);
        gc.fillRoundRect(0, 0, width, height, 18, 18);

        // A spacious normalized layout for the supplied five-router sample graph.
        Map<String, double[]> anchors = new HashMap<>();
        anchors.put("R1", new double[]{0.13, 0.34});
        anchors.put("R2", new double[]{0.39, 0.20});
        anchors.put("R3", new double[]{0.73, 0.34});
        anchors.put("R4", new double[]{0.31, 0.77});
        anchors.put("R5", new double[]{0.78, 0.77});

        Map<String, double[]> positions = new HashMap<>();
        int fallbackIndex = 0;
        int routerCount = network.getRouterCount();
        for (Router router : network.getRouters()) {
            double[] anchor = anchors.get(router.getId());
            if (anchor == null) {
                double angle = (2 * Math.PI * fallbackIndex / Math.max(1, routerCount));
                anchor = new double[]{0.5 + 0.34 * Math.cos(angle),
                                       0.5 + 0.34 * Math.sin(angle)};
                fallbackIndex++;
            }
            positions.put(router.getId(), new double[]{
                42 + anchor[0] * (width - 84),
                35 + anchor[1] * (height - 70)
            });
        }

        Set<String> routeEdges = new HashSet<>();
        Set<String> routeRouters = new HashSet<>();
        for (Router router : highlightedPath) routeRouters.add(router.getId());
        for (int i = 0; i < highlightedPath.size() - 1; i++) {
            routeEdges.add(edgeKey(highlightedPath.get(i).getId(),
                                   highlightedPath.get(i + 1).getId()));
        }

        // Draw subtle grid points.
        gc.setFill(Color.web("#17253A"));
        for (double x = 22; x < width; x += 30) {
            for (double y = 20; y < height; y += 30) {
                gc.fillOval(x, y, 1.5, 1.5);
            }
        }

        // Draw links first so router nodes sit above them.
        for (Connection connection : network.getAllConnections()) {
            String a = connection.getSource().getId();
            String b = connection.getDestination().getId();
            double[] p1 = positions.get(a);
            double[] p2 = positions.get(b);
            if (p1 == null || p2 == null) continue;

            boolean active = routeEdges.contains(edgeKey(a, b));
            gc.setStroke(active ? Color.web("#35D7F2") : EDGE);
            gc.setLineWidth(active ? 4.5 : 2.0);
            if (active) {
                gc.setEffect(new javafx.scene.effect.Glow(0.65));
            }
            gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);
            gc.setEffect(null);

            double mx = (p1[0] + p2[0]) / 2;
            double my = (p1[1] + p2[1]) / 2;
            String weight = String.valueOf(connection.getWeight());
            gc.setFont(Font.font("Segoe UI", 12));
            double labelWidth = weight.length() * 7.2 + 14;
            gc.setFill(Color.web("#101C2E"));
            gc.fillRoundRect(mx - labelWidth / 2, my - 15, labelWidth, 23, 8, 8);
            gc.setFill(active ? CYAN : MUTED);
            gc.fillText(weight, mx - labelWidth / 2 + 7, my + 1);
        }

        // Draw routers.
        for (Router router : network.getRouters()) {
            double[] p = positions.get(router.getId());
            if (p == null) continue;
            boolean active = routeRouters.contains(router.getId());
            double radius = active ? 25 : 22;

            if (active) {
                gc.setFill(Color.web("#35D7F2", 0.13));
                gc.fillOval(p[0] - 34, p[1] - 34, 68, 68);
            }
            gc.setFill(active ? Color.web("#123D50") : Color.web("#172A40"));
            gc.fillOval(p[0] - radius, p[1] - radius, radius * 2, radius * 2);
            gc.setStroke(active ? CYAN : CYAN_SOFT);
            gc.setLineWidth(active ? 3 : 1.7);
            gc.strokeOval(p[0] - radius, p[1] - radius, radius * 2, radius * 2);

            gc.setFill(Color.web("#EAF7FC"));
            gc.setFont(Font.font("Segoe UI", 13));
            gc.fillText(router.getId(), p[0] - 10, p[1] + 5);
        }
    }

    private String edgeKey(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "::" + b : b + "::" + a;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
