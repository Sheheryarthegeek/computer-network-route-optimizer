package com.cnro.ui.pages;

import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.GraphTraversal;
import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;
import com.cnro.service.RouteService;
import com.cnro.service.SimulationTopologyService;
import com.cnro.ui.components.TopologyCanvas;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Dedicated Network Simulation Sandbox Page.
 * Provides offline interactive topology creation, predefined topology templates,
 * interactive vertex/edge editing, and direct Dijkstra pathfinding for viva demonstrations.
 */
public class NetworkSimulatorPage extends VBox {

    private final RouteService routeService;
    private final SimulationTopologyService simulationService = new SimulationTopologyService();

    private TopologyCanvas canvas;
    private NetworkGraph simulatedGraph;

    private final ComboBox<String> presetCombo = new ComboBox<>();
    private final ComboBox<String> sourceCombo = new ComboBox<>();
    private final ComboBox<String> destCombo = new ComboBox<>();

    private final TextField routerIdField = new TextField();
    private final TextField routerNameField = new TextField();

    private final ComboBox<String> linkSourceCombo = new ComboBox<>();
    private final ComboBox<String> linkDestCombo = new ComboBox<>();
    private final TextField linkWeightField = new TextField();

    private final ComboBox<String> removeRouterCombo = new ComboBox<>();
    private final ComboBox<String> traversalStartCombo = new ComboBox<>();
    private final Label traversalResultLabel = new Label("Run BFS or DFS to explore connectivity from a start router.");

    private final Label resultSummaryLabel = new Label("Ready to simulate routes.");
    private final Label feedbackLabel = new Label();

    public NetworkSimulatorPage(RouteService routeService) {
        this.routeService = routeService;
        this.simulatedGraph = simulationService.createCampusBackbone();

        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        refreshGraphView();
    }

    private void buildUI() {
        // Heading with Mode Badge
        VBox heading = new VBox(6);
        HBox titleRow = new HBox(12);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Network Simulation Sandbox");
        title.getStyleClass().add("page-heading");

        Label badge = new Label("SIMULATION MODE · OFFLINE");
        badge.setStyle("-fx-background-color: rgba(16, 185, 129, 0.15); -fx-text-fill: #10B981; -fx-font-weight: 700; -fx-padding: 4 10; -fx-background-radius: 9999; -fx-font-size: 11px;");

        titleRow.getChildren().addAll(title, badge);

        Label sub = new Label("Design arbitrary network topologies, adjust link weights, test edge-case algorithms, and demonstrate graph theory offline for academic evaluation.");
        sub.getStyleClass().add("page-description");

        heading.getChildren().addAll(titleRow, sub);

        // Feedback label
        feedbackLabel.setStyle("-fx-text-fill: #10B981; -fx-font-size: 11px;");

        // Top Toolbar: Presets, Import/Export, Adopt
        HBox topBar = buildTopBar();

        // Main Workspace: Left Controls (Add router, Add link, Solve) + Right Canvas
        HBox workspace = new HBox(18);

        VBox leftControls = buildLeftControls();
        leftControls.setPrefWidth(380);
        leftControls.setMinWidth(340);

        VBox canvasPanel = buildCanvasPanel();
        HBox.setHgrow(canvasPanel, Priority.ALWAYS);

        workspace.getChildren().addAll(leftControls, canvasPanel);

        getChildren().addAll(heading, feedbackLabel, topBar, workspace);
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(14);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 16, 12, 16));
        bar.getStyleClass().add("surface-panel");

        Label presetLabel = new Label("Load Preset:");
        presetLabel.getStyleClass().add("field-label");

        presetCombo.getStyleClass().add("router-selector");
        presetCombo.getItems().addAll(
                "Campus Backbone (6 Nodes, Multiple Loops)",
                "Enterprise WAN (7 Nodes, 3+ Distinct Paths)",
                "Standard 5-Node Sample",
                "Full Mesh K4 (4 Nodes)"
        );
        presetCombo.setValue("Campus Backbone (6 Nodes, Multiple Loops)");
        presetCombo.setOnAction(e -> loadSelectedPreset());

        Button exportBtn = new Button("Export Topology  💾");
        exportBtn.getStyleClass().add("calculate-button");
        exportBtn.setOnAction(e -> exportTopology());

        Button importBtn = new Button("Import Topology  📂");
        importBtn.getStyleClass().add("calculate-button");
        importBtn.setOnAction(e -> importTopology());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button adoptBtn = new Button("Push to Global Active Graph  ⇄");
        adoptBtn.getStyleClass().add("calculate-button");
        adoptBtn.setStyle("-fx-border-color: #10B981; -fx-text-fill: #10B981;");
        adoptBtn.setOnAction(e -> {
            routeService.setActiveGraph(simulatedGraph, "Simulation (" + simulatedGraph.getRouterCount() + " Nodes)", RouteService.NetworkMode.SIMULATION);
            setFeedback("Simulated graph pushed to active application workspace!");
        });

        bar.getChildren().addAll(presetLabel, presetCombo, exportBtn, importBtn, spacer, adoptBtn);
        return bar;
    }

    private VBox buildLeftControls() {
        VBox controls = new VBox(16);

        // Card 1: Add Router
        VBox routerCard = new VBox(10);
        routerCard.getStyleClass().add("surface-panel");
        routerCard.setPadding(new Insets(14));

        Label rTitle = new Label("Add Simulated Router");
        rTitle.getStyleClass().add("panel-heading");

        routerIdField.setPromptText("Router ID (e.g. R7)");
        routerIdField.getStyleClass().add("router-selector");

        routerNameField.setPromptText("Friendly Name (e.g. Core Switch 2)");
        routerNameField.getStyleClass().add("router-selector");

        Button addRouterBtn = new Button("Add Router  ＋");
        addRouterBtn.getStyleClass().add("calculate-button");
        addRouterBtn.setMaxWidth(Double.MAX_VALUE);
        addRouterBtn.setOnAction(e -> addRouter());

        removeRouterCombo.getStyleClass().add("router-selector");
        removeRouterCombo.setPromptText("Router to remove");
        removeRouterCombo.setMaxWidth(Double.MAX_VALUE);

        Button removeRouterBtn = new Button("Remove Router  🗑");
        removeRouterBtn.getStyleClass().add("calculate-button");
        removeRouterBtn.setMaxWidth(Double.MAX_VALUE);
        removeRouterBtn.setOnAction(e -> removeRouter());

        routerCard.getChildren().addAll(rTitle, routerIdField, routerNameField, addRouterBtn,
                removeRouterCombo, removeRouterBtn);

        // Card 2: Add/Update Connection
        VBox linkCard = new VBox(10);
        linkCard.getStyleClass().add("surface-panel");
        linkCard.setPadding(new Insets(14));

        Label lTitle = new Label("Add / Update Link");
        lTitle.getStyleClass().add("panel-heading");

        linkSourceCombo.getStyleClass().add("router-selector");
        linkSourceCombo.setPromptText("Source Router");
        linkSourceCombo.setMaxWidth(Double.MAX_VALUE);

        linkDestCombo.getStyleClass().add("router-selector");
        linkDestCombo.setPromptText("Destination Router");
        linkDestCombo.setMaxWidth(Double.MAX_VALUE);

        linkWeightField.setPromptText("Metric Weight / Latency (ms)");
        linkWeightField.getStyleClass().add("router-selector");

        Button addLinkBtn = new Button("Connect Routers  🔗");
        addLinkBtn.getStyleClass().add("calculate-button");
        addLinkBtn.setMaxWidth(Double.MAX_VALUE);
        addLinkBtn.setOnAction(e -> addLink());

        Button removeLinkBtn = new Button("Remove Link  ✂");
        removeLinkBtn.getStyleClass().add("calculate-button");
        removeLinkBtn.setMaxWidth(Double.MAX_VALUE);
        removeLinkBtn.setOnAction(e -> removeLink());

        linkCard.getChildren().addAll(lTitle, linkSourceCombo, linkDestCombo, linkWeightField, addLinkBtn, removeLinkBtn);

        // Card 3: Direct Pathfinding
        VBox solveCard = new VBox(10);
        solveCard.getStyleClass().add("surface-panel");
        solveCard.setPadding(new Insets(14));

        Label sTitle = new Label("Calculate Path (Dijkstra)");
        sTitle.getStyleClass().add("panel-heading");

        sourceCombo.getStyleClass().add("router-selector");
        sourceCombo.setPromptText("Source");
        sourceCombo.setMaxWidth(Double.MAX_VALUE);

        destCombo.getStyleClass().add("router-selector");
        destCombo.setPromptText("Destination");
        destCombo.setMaxWidth(Double.MAX_VALUE);

        Button solveBtn = new Button("Solve Shortest Path  ⚡");
        solveBtn.getStyleClass().add("calculate-button");
        solveBtn.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-font-weight: 700;");
        solveBtn.setMaxWidth(Double.MAX_VALUE);
        solveBtn.setOnAction(e -> solvePath());

        resultSummaryLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #10B981; -fx-font-weight: 600;");

        solveCard.getChildren().addAll(sTitle, sourceCombo, destCombo, solveBtn, resultSummaryLabel);

        // Card 4: Graph Traversals (BFS / DFS) — proposal requirement:
        // explore network connectivity and show the exact visit order.
        VBox traversalCard = new VBox(10);
        traversalCard.getStyleClass().add("surface-panel");
        traversalCard.setPadding(new Insets(14));

        Label tTitle = new Label("Graph Traversals (BFS / DFS)");
        tTitle.getStyleClass().add("panel-heading");

        traversalStartCombo.getStyleClass().add("router-selector");
        traversalStartCombo.setPromptText("Start Router");
        traversalStartCombo.setMaxWidth(Double.MAX_VALUE);

        Button bfsBtn = new Button("Run BFS  🌊");
        bfsBtn.getStyleClass().add("calculate-button");
        bfsBtn.setMaxWidth(Double.MAX_VALUE);
        bfsBtn.setOnAction(e -> runTraversal(true));

        Button dfsBtn = new Button("Run DFS  🌲");
        dfsBtn.getStyleClass().add("calculate-button");
        dfsBtn.setMaxWidth(Double.MAX_VALUE);
        dfsBtn.setOnAction(e -> runTraversal(false));

        HBox traversalButtons = new HBox(8, bfsBtn, dfsBtn);
        HBox.setHgrow(bfsBtn, Priority.ALWAYS);
        HBox.setHgrow(dfsBtn, Priority.ALWAYS);

        traversalResultLabel.setWrapText(true);
        traversalResultLabel.getStyleClass().add("route-card-meta");
        traversalResultLabel.setStyle("-fx-font-size: 11.5px;");

        traversalCard.getChildren().addAll(tTitle, traversalStartCombo, traversalButtons, traversalResultLabel);

        controls.getChildren().addAll(routerCard, linkCard, solveCard, traversalCard);
        return controls;
    }

    private VBox buildCanvasPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(16));

        HBox canvasHeader = new HBox(10);
        canvasHeader.setAlignment(Pos.CENTER_LEFT);

        Label cTitle = new Label("Simulation Topology Viewer");
        cTitle.getStyleClass().add("panel-heading");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button zoomInBtn = new Button("＋");
        zoomInBtn.getStyleClass().add("calculate-button");
        zoomInBtn.setOnAction(e -> canvas.zoomIn());

        Button zoomOutBtn = new Button("－");
        zoomOutBtn.getStyleClass().add("calculate-button");
        zoomOutBtn.setOnAction(e -> canvas.zoomOut());

        Button resetBtn = new Button("⟲ Reset");
        resetBtn.getStyleClass().add("calculate-button");
        resetBtn.setOnAction(e -> canvas.resetView());

        canvasHeader.getChildren().addAll(cTitle, sp, zoomInBtn, zoomOutBtn, resetBtn);

        canvas = new TopologyCanvas(0, 500);
        StackPane frame = new StackPane(canvas);
        frame.setMinHeight(500);
        frame.setPrefHeight(500);
        frame.getStyleClass().add("topology-frame");

        frame.widthProperty().addListener((obs, oldW, newW) -> {
            Insets insets = frame.getInsets();
            double cw = newW.doubleValue() - insets.getLeft() - insets.getRight();
            canvas.setWidth(Math.max(0, cw));
            canvas.redraw();
        });

        panel.getChildren().addAll(canvasHeader, frame);
        return panel;
    }

    private void loadSelectedPreset() {
        String val = presetCombo.getValue();
        if (val == null) return;

        if (val.contains("Campus Backbone")) {
            simulatedGraph = simulationService.createCampusBackbone();
        } else if (val.contains("Enterprise WAN")) {
            simulatedGraph = simulationService.createEnterpriseWan();
        } else if (val.contains("Standard 5-Node")) {
            simulatedGraph = simulationService.createSampleFiveNode();
        } else if (val.contains("Full Mesh")) {
            simulatedGraph = simulationService.createMeshK4();
        }

        refreshGraphView();
        setFeedback("Loaded preset: " + val);
    }

    private void addRouter() {
        String id = routerIdField.getText().trim();
        String name = routerNameField.getText().trim();

        if (id.isEmpty()) {
            setFeedback("Router ID cannot be empty.");
            return;
        }

        if (simulatedGraph.hasRouter(id)) {
            setFeedback("Router " + id + " already exists in simulation.");
            return;
        }

        simulatedGraph.addRouter(new Router(id, name.isEmpty() ? id : name, true));
        routerIdField.clear();
        routerNameField.clear();

        refreshGraphView();
        setFeedback("Added simulated router: " + id);
    }

    private void addLink() {
        String srcId = linkSourceCombo.getValue();
        String dstId = linkDestCombo.getValue();
        String weightStr = linkWeightField.getText().trim();

        if (srcId == null || dstId == null || srcId.equals(dstId)) {
            setFeedback("Please choose two different routers.");
            return;
        }

        try {
            double weight = Double.parseDouble(weightStr);
            if (weight <= 0) {
                setFeedback("Link weight must be positive.");
                return;
            }

            simulatedGraph.addConnection(srcId, dstId, weight);
            linkWeightField.clear();
            refreshGraphView();
            setFeedback("Connected " + srcId + " ⇄ " + dstId + " (Cost: " + weight + ")");
        } catch (NumberFormatException ex) {
            setFeedback("Invalid weight: " + weightStr);
        }
    }

    private void removeRouter() {
        String id = removeRouterCombo.getValue();
        if (id == null) {
            setFeedback("Select a router to remove.");
            return;
        }
        simulatedGraph.removeRouter(id);
        removeRouterCombo.setValue(null);
        refreshGraphView();
        setFeedback("Removed router " + id + " and all its links. Re-run Dijkstra or a traversal to see the effect.");
    }

    private void removeLink() {
        String srcId = linkSourceCombo.getValue();
        String dstId = linkDestCombo.getValue();
        if (srcId == null || dstId == null || srcId.equals(dstId)) {
            setFeedback("Please choose two different routers to disconnect.");
            return;
        }
        if (!simulatedGraph.hasConnection(srcId, dstId)) {
            setFeedback("No link exists between " + srcId + " and " + dstId + ".");
            return;
        }
        simulatedGraph.removeConnection(srcId, dstId);
        refreshGraphView();
        setFeedback("Removed link " + srcId + " ⇄ " + dstId + ".");
    }

    private void runTraversal(boolean breadthFirst) {
        String startId = traversalStartCombo.getValue();
        if (startId == null) {
            setFeedback("Select a start router for the traversal.");
            return;
        }

        GraphTraversal.TraversalResult result = breadthFirst
                ? GraphTraversal.bfs(simulatedGraph, startId)
                : GraphTraversal.dfs(simulatedGraph, startId);

        canvas.setHighlightedRoute(null);
        canvas.setTraversalHighlight(result.getVisitOrder(), result.getTreeEdges());

        StringBuilder text = new StringBuilder();
        text.append(result.getAlgorithm()).append(" from ").append(startId).append(": ")
                .append(result.getVisitOrderString())
                .append("\nVisited ").append(result.getVisitedCount())
                .append(" of ").append(result.getTotalRouterCount()).append(" routers.");
        if (result.isGraphConnected()) {
            text.append(" The whole network is reachable from ").append(startId).append(".");
        } else {
            text.append(" Unreached (disconnected): ")
                    .append(String.join(", ", result.getUnreachedIds())).append(".");
        }
        traversalResultLabel.setText(text.toString());
        setFeedback(result.getAlgorithm() + " traversal complete — numbered badges on the canvas show the visit order.");
    }

    private void solvePath() {
        String srcId = sourceCombo.getValue();
        String dstId = destCombo.getValue();

        if (srcId == null || dstId == null) {
            setFeedback("Please select both source and destination.");
            return;
        }

        Dijkstra dijkstra = new Dijkstra();
        RouteResult result = dijkstra.findShortestPath(simulatedGraph, srcId, dstId);

        canvas.clearTraversalHighlight();
        canvas.setHighlightedRoute(result);

        if (result.isRouteFound()) {
            resultSummaryLabel.setText(String.format("Found: %s (Total Cost: %.1f, Hops: %d)",
                    result.getPathDescription(), result.getTotalCost(), result.getHopCount()));
        } else {
            resultSummaryLabel.setText("No path found between " + srcId + " and " + dstId);
        }
    }

    private void exportTopology() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Simulated Topology");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CNRO Topology Files (*.txt)", "*.txt"));
        fc.setInitialFileName("simulation_topology.txt");

        File file = fc.showSaveDialog(getScene().getWindow());
        if (file != null) {
            try {
                simulationService.exportTopology(simulatedGraph, file);
                setFeedback("Topology exported to: " + file.getName());
            } catch (IOException ex) {
                setFeedback("Export error: " + ex.getMessage());
            }
        }
    }

    private void importTopology() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Import Simulated Topology");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CNRO Topology Files (*.txt)", "*.txt"));

        File file = fc.showOpenDialog(getScene().getWindow());
        if (file != null) {
            try {
                this.simulatedGraph = simulationService.importTopology(file);
                refreshGraphView();
                setFeedback("Loaded topology with " + simulatedGraph.getRouterCount() + " routers from " + file.getName());
            } catch (IOException ex) {
                setFeedback("Import error: " + ex.getMessage());
            }
        }
    }

    private void refreshGraphView() {
        canvas.setGraph(simulatedGraph);

        List<String> routerIds = simulatedGraph.getRouters().stream().map(Router::getId).sorted().toList();

        linkSourceCombo.getItems().setAll(routerIds);
        linkDestCombo.getItems().setAll(routerIds);
        sourceCombo.getItems().setAll(routerIds);
        destCombo.getItems().setAll(routerIds);
        removeRouterCombo.getItems().setAll(routerIds);
        traversalStartCombo.getItems().setAll(routerIds);

        if (!routerIds.isEmpty()) {
            if (linkSourceCombo.getValue() == null) linkSourceCombo.setValue(routerIds.get(0));
            if (linkDestCombo.getValue() == null && routerIds.size() > 1) linkDestCombo.setValue(routerIds.get(1));
            if (sourceCombo.getValue() == null) sourceCombo.setValue(routerIds.get(0));
            if (destCombo.getValue() == null && routerIds.size() > 1) destCombo.setValue(routerIds.get(routerIds.size() - 1));
            if (traversalStartCombo.getValue() == null) traversalStartCombo.setValue(routerIds.get(0));
        }
    }

    private void setFeedback(String msg) {
        feedbackLabel.setText(msg);
    }
}
