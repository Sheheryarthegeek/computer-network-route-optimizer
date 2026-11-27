package com.cnro;

import com.cnro.service.RouteService;
import com.cnro.storage.LocalStorage;
import com.cnro.ui.pages.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;

/**
 * Main JavaFX Application entry point for Computer Network Route Optimizer (CNRO).
 * Features a modern dark NOC operations dashboard layout with responsive sidebar navigation.
 */
public class App extends Application {

    private RouteService routeService;
    private LocalStorage localStorage;

    private ScrollPane mainScroll;
    private Label topbarTitle;
    private Label topbarSubtitle;
    private Label environmentPill;

    private final Map<String, Button> navButtons = new HashMap<>();
    private final Map<String, Node> cachedPages = new HashMap<>();
    private String currentNavKey = "overview";

    @Override
    public void start(Stage stage) {
        this.localStorage = new LocalStorage();
        this.routeService = new RouteService(localStorage);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        VBox sidebar = buildSidebar();
        VBox mainArea = new VBox(0);
        mainArea.getStyleClass().add("main-area");

        HBox topbar = buildTopbar();

        mainScroll = new ScrollPane();
        mainScroll.setFitToWidth(true);
        mainScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        mainScroll.getStyleClass().add("dashboard-scroll");
        VBox.setVgrow(mainScroll, Priority.ALWAYS);

        mainArea.getChildren().addAll(topbar, mainScroll);
        root.setLeft(sidebar);
        root.setCenter(mainArea);

        // Pre-create pages
        cachedPages.put("overview", new OverviewPage(routeService));
        cachedPages.put("topology", new TopologyPage(routeService));
        cachedPages.put("planner", new RoutePlannerPage(routeService));
        cachedPages.put("alternatives", new AlternativeRoutesPage(routeService));
        cachedPages.put("live", new LiveNetworkPage(routeService));
        cachedPages.put("history", new RouteHistoryPage(routeService, localStorage));
        cachedPages.put("analytics", new NetworkAnalyticsPage(routeService));
        cachedPages.put("config", new ConfigurationPage(routeService, localStorage));
        cachedPages.put("about", new AboutPage());

        navigateTo("overview", "Network Overview", "Monitor infrastructure and calculate efficient paths");

        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double sceneWidth = Math.min(1480, visualBounds.getWidth() - 40);
        double sceneHeight = Math.min(940, visualBounds.getHeight() - 70);

        Scene scene = new Scene(root, sceneWidth, sceneHeight);
        var css = getClass().getResource("/css/dashboard.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        stage.setTitle("CNRO | Computer Network Route Optimizer - Network Operations Center");
        stage.setMinWidth(960);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();

        // Listen for graph updates to refresh the topbar environment badge
        routeService.addGraphChangeListener(() -> {
            Platform.runLater(() -> {
                environmentPill.setText(routeService.getNetworkContextName().toUpperCase());
            });
        });
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.setPrefWidth(240);
        sidebar.setMinWidth(240);
        sidebar.setPadding(new Insets(24, 16, 20, 16));
        sidebar.getStyleClass().add("sidebar");

        Label brand = new Label("CNRO");
        brand.getStyleClass().add("brand-mark");
        Label brandCaption = new Label("NETWORK ROUTE OPTIMIZER");
        brandCaption.getStyleClass().add("brand-caption");

        VBox brandBlock = new VBox(4, brand, brandCaption);
        brandBlock.setPadding(new Insets(4, 10, 20, 10));

        Label sectionNav = new Label("OPERATIONS");
        sectionNav.getStyleClass().add("sidebar-section-label");

        Button btnOverview = createNavButton("overview", "▦", "Overview", true);
        Button btnTopology = createNavButton("topology", "⌘", "Network Topology", false);
        Button btnPlanner = createNavButton("planner", "⇄", "Route Planner", false);
        Button btnAlternatives = createNavButton("alternatives", "⑂", "Alternative Routes", false);
        Button btnLive = createNavButton("live", "◎", "Live Network", false);
        Button btnHistory = createNavButton("history", "◷", "Route History", false);

        Label sectionAnalysis = new Label("ANALYSIS & SETTINGS");
        sectionAnalysis.getStyleClass().add("sidebar-section-label");

        Button btnAnalytics = createNavButton("analytics", "📈", "Network Analytics", false);
        Button btnConfig = createNavButton("config", "⚙", "Configuration", false);
        Button btnAbout = createNavButton("about", "ℹ", "About & Viva Guide", false);

        btnOverview.setOnAction(e -> navigateTo("overview", "Network Overview", "Monitor infrastructure and calculate efficient paths"));
        btnTopology.setOnAction(e -> navigateTo("topology", "Network Topology", "Inspect network vertices, links, and interactive graph structures"));
        btnPlanner.setOnAction(e -> navigateTo("planner", "Route Planner", "Calculate lowest-cost shortest paths using Dijkstra's algorithm"));
        btnAlternatives.setOnAction(e -> navigateTo("alternatives", "Alternative Routes", "Compare ranked loopless backup paths via Yen's K-shortest algorithm"));
        btnLive.setOnAction(e -> navigateTo("live", "Live Network Monitoring", "Discover real network router hops and measure live latency"));
        btnHistory.setOnAction(e -> {
            Node page = cachedPages.get("history");
            if (page instanceof RouteHistoryPage hp) {
                hp.reloadHistory();
            }
            navigateTo("history", "Route History", "Review, filter, and restore previous shortest-path calculations");
        });
        btnAnalytics.setOnAction(e -> {
            Node page = cachedPages.get("analytics");
            if (page instanceof NetworkAnalyticsPage ap) {
                ap.refreshMetrics();
            }
            navigateTo("analytics", "Network Analytics", "Graph theoretical metrics, density, and bottleneck identification");
        });
        btnConfig.setOnAction(e -> navigateTo("config", "System Configuration", "Tune network probing parameters and simulate custom topologies"));
        btnAbout.setOnAction(e -> navigateTo("about", "About & Viva Defense Guide", "Academic project specifications and university viva demonstration questions"));

        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);

        VBox statusCard = new VBox(6);
        statusCard.getStyleClass().add("sidebar-status-card");
        HBox statusLine = new HBox(8, statusDot(), new Label("NETWORK ONLINE"));
        statusLine.setAlignment(Pos.CENTER_LEFT);
        Label statusHint = new Label("DSA Engine & Graph Ready");
        statusHint.getStyleClass().add("sidebar-status-hint");
        statusCard.getChildren().addAll(statusLine, statusHint);

        sidebar.getChildren().addAll(
                brandBlock,
                sectionNav,
                btnOverview,
                btnTopology,
                btnPlanner,
                btnAlternatives,
                btnLive,
                btnHistory,
                sectionAnalysis,
                btnAnalytics,
                btnConfig,
                btnAbout,
                push,
                statusCard
        );
        return sidebar;
    }

    private Button createNavButton(String key, String glyph, String text, boolean active) {
        Label icon = new Label(glyph);
        icon.getStyleClass().add("nav-glyph");
        Label name = new Label(text);
        name.getStyleClass().add("nav-label");

        HBox content = new HBox(12, icon, name);
        content.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.getStyleClass().add(active ? "nav-button-active" : "nav-button");

        navButtons.put(key, button);
        return button;
    }

    private void navigateTo(String key, String title, String subtitle) {
        this.currentNavKey = key;

        // Update topbar texts
        if (topbarTitle != null) topbarTitle.setText(title);
        if (topbarSubtitle != null) topbarSubtitle.setText(subtitle);

        // Update nav button active classes
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            Button b = entry.getValue();
            b.getStyleClass().remove("nav-button-active");
            if (!b.getStyleClass().contains("nav-button")) {
                b.getStyleClass().add("nav-button");
            }
            if (entry.getKey().equals(key)) {
                b.getStyleClass().remove("nav-button");
                b.getStyleClass().add("nav-button-active");
            }
        }

        // Switch main content view
        Node targetPage = cachedPages.get(key);
        if (targetPage != null) {
            mainScroll.setContent(targetPage);
            mainScroll.setVvalue(0);
            mainScroll.setHvalue(0);
        }
    }

    private HBox buildTopbar() {
        HBox topbar = new HBox(14);
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.setPadding(new Insets(16, 30, 16, 30));
        topbar.getStyleClass().add("topbar");

        VBox heading = new VBox(3);
        topbarTitle = new Label("Network Overview");
        topbarTitle.getStyleClass().add("topbar-title");
        topbarSubtitle = new Label("Monitor infrastructure and calculate efficient paths");
        topbarSubtitle.getStyleClass().add("topbar-subtitle");
        heading.getChildren().addAll(topbarTitle, topbarSubtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        environmentPill = new Label("SAMPLE NETWORK (5 NODES)");
        environmentPill.getStyleClass().add("environment-pill");

        HBox status = new HBox(8, statusDot(), new Label("SYSTEMS OPERATIONAL"));
        status.setAlignment(Pos.CENTER);
        status.getStyleClass().add("topbar-status");

        topbar.getChildren().addAll(heading, spacer, environmentPill, status);
        return topbar;
    }

    private Region statusDot() {
        Region dot = new Region();
        dot.setMinSize(7, 7);
        dot.setMaxSize(7, 7);
        dot.getStyleClass().add("status-dot");
        return dot;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
