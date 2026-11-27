package com.cnro.ui.pages;

import com.cnro.graph.DynamicGraphBuilder;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.network.NetworkMeasurement;
import com.cnro.network.TracerouteMonitor;
import com.cnro.service.ExportService;
import com.cnro.service.RouteService;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Live Network Monitoring and Traceroute Discovery page.
 * Streams intermediate router hops in real-time and constructs dynamic topologies.
 */
public class LiveNetworkPage extends VBox {

    private final RouteService routeService;
    private final TracerouteMonitor tracerouteMonitor = new TracerouteMonitor();
    private final DynamicGraphBuilder graphBuilder = new DynamicGraphBuilder();
    private final ExportService exportService = new ExportService();

    private final TextField targetField = new TextField("1.1.1.1");
    private final ComboBox<String> presetCombo = new ComboBox<>();
    private final TextField maxHopsField = new TextField("15");
    private final TextField timeoutField = new TextField("1000");

    private final Button scanButton = new Button("Run Traceroute  ⚡");
    private final Button cancelButton = new Button("Cancel  ⏹");
    private final Button adoptButton = new Button("Adopt as Active Topology  ⇄");
    private final Button exportButton = new Button("Export Hops (CSV)  💾");

    private final ProgressBar progressBar = new ProgressBar(0);
    private final Label statusLabel = new Label("Ready to collect real-time network measurements.");

    private final Label routerCountLabel = new Label("—");
    private final Label connectionCountLabel = new Label("—");
    private final Label avgLatencyLabel = new Label("—");
    private final Label timestampLabel = new Label("Not probed yet");

    private final Canvas canvas = new Canvas(850, 360);
    private final TableView<NetworkMeasurement.Hop> hopTable = new TableView<>();

    private NetworkGraph discoveredGraph;
    private final List<NetworkMeasurement.Hop> currentHops = new ArrayList<>();
    private NetworkMeasurement lastMeasurement;

    private static final Color CYAN = Color.web("#35D7F2");
    private static final Color MUTED = Color.web("#8192AA");
    private static final Color EDGE = Color.web("#26384F");
    private static final Color TIMEOUT_COLOR = Color.web("#F6AD55");

    public LiveNetworkPage(RouteService routeService) {
        this.routeService = routeService;
        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("NETWORK DISCOVERY / ACTIVE PROBING");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Live Network Monitoring");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Probe actual computer network routes, measure hop-by-hop latency, and construct dynamic graphs from live measurements.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Controls bar
        VBox controlsCard = buildControlsBar();

        // Metrics Row
        HBox metricsRow = buildMetricsRow();

        // Topology Canvas Panel
        VBox canvasPanel = buildCanvasPanel();

        // Hop Details Table
        VBox tablePanel = buildHopDetailsTable();

        getChildren().addAll(heading, controlsCard, metricsRow, canvasPanel, tablePanel);
    }

    private VBox buildControlsBar() {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(18));

        targetField.setPromptText("IP address or domain (e.g. 1.1.1.1)");
        targetField.getStyleClass().add("router-selector");
        targetField.setPrefWidth(220);

        presetCombo.getStyleClass().add("router-selector");
        presetCombo.getItems().addAll(
                "1.1.1.1 (Cloudflare DNS)",
                "8.8.8.8 (Google DNS)",
                "9.9.9.9 (Quad9 DNS)",
                "salimhabib.edu.pk (University)",
                "github.com (GitHub)"
        );
        presetCombo.setPromptText("Choose Preset...");
        presetCombo.setOnAction(e -> {
            String val = presetCombo.getValue();
            if (val != null) {
                String ip = val.split(" ")[0];
                targetField.setText(ip);
            }
        });

        maxHopsField.getStyleClass().add("router-selector");
        maxHopsField.setPrefWidth(65);

        timeoutField.getStyleClass().add("router-selector");
        timeoutField.setPrefWidth(85);

        scanButton.getStyleClass().add("calculate-button");
        cancelButton.getStyleClass().add("calculate-button");
        adoptButton.getStyleClass().add("calculate-button");
        exportButton.getStyleClass().add("calculate-button");

        cancelButton.setDisable(true);
        adoptButton.setDisable(true);
        exportButton.setDisable(true);

        scanButton.setOnAction(e -> startProbe());
        cancelButton.setOnAction(e -> cancelProbe());
        adoptButton.setOnAction(e -> adoptTopology());
        exportButton.setOnAction(e -> exportHopData());

        HBox inputs = new HBox(12,
                new VBox(4, fieldLabel("TARGET HOST / IP"), targetField),
                new VBox(4, fieldLabel("PRESETS"), presetCombo),
                new VBox(4, fieldLabel("MAX HOPS"), maxHopsField),
                new VBox(4, fieldLabel("TIMEOUT (MS)"), timeoutField)
        );
        inputs.setAlignment(Pos.BOTTOM_LEFT);

        HBox actionBtns = new HBox(10, scanButton, cancelButton, adoptButton, exportButton);
        actionBtns.setAlignment(Pos.CENTER_LEFT);

        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setVisible(false);

        statusLabel.getStyleClass().add("route-summary");

        card.getChildren().addAll(inputs, actionBtns, progressBar, statusLabel);
        return card;
    }

    private HBox buildMetricsRow() {
        HBox row = new HBox(15,
                metricCard("OBSERVED ROUTERS", routerCountLabel),
                metricCard("VALID CONNECTIONS", connectionCountLabel),
                metricCard("AVERAGE LATENCY", avgLatencyLabel),
                metricCard("LAST PROBE TIME", timestampLabel)
        );
        return row;
    }

    private VBox metricCard(String title, Label val) {
        VBox card = new VBox(6);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(14, 18, 14, 18));
        HBox.setHgrow(card, Priority.ALWAYS);

        Label t = new Label(title);
        t.getStyleClass().add("mini-label");
        val.getStyleClass().add("selected-metric");
        card.getChildren().addAll(t, val);
        return card;
    }

    private VBox buildCanvasPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(18));

        Label t = new Label("Discovered Network Hop Topology");
        t.getStyleClass().add("panel-heading");

        StackPane frame = new StackPane(canvas);
        frame.getStyleClass().add("topology-frame");
        frame.setMinHeight(360);
        frame.setPrefHeight(360);

        frame.widthProperty().addListener((obs, oldW, newW) -> {
            Insets insets = frame.getInsets();
            double cw = newW.doubleValue() - insets.getLeft() - insets.getRight();
            canvas.setWidth(Math.max(0, cw));
            drawTopology();
        });

        drawTopology();
        panel.getChildren().addAll(t, frame);
        return panel;
    }

    private VBox buildHopDetailsTable() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(18));

        Label title = new Label("Discovered Hop Sequence Data");
        title.getStyleClass().add("panel-heading");

        TableColumn<NetworkMeasurement.Hop, String> hopCol = new TableColumn<>("HOP");
        hopCol.setCellValueFactory(d -> new ReadOnlyStringWrapper(String.valueOf(d.getValue().getHopNumber())));
        hopCol.setPrefWidth(70);

        TableColumn<NetworkMeasurement.Hop, String> ipCol = new TableColumn<>("IP ADDRESS");
        ipCol.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getIpAddress()));
        ipCol.setPrefWidth(240);

        TableColumn<NetworkMeasurement.Hop, String> latencyCol = new TableColumn<>("MEASURED RTT (MS)");
        latencyCol.setCellValueFactory(d -> {
            double ms = d.getValue().getLatencyMs();
            return new ReadOnlyStringWrapper(d.getValue().hasResponded() && ms >= 0 ? String.format("%.2f ms", ms) : "—");
        });
        latencyCol.setPrefWidth(180);

        TableColumn<NetworkMeasurement.Hop, String> statusCol = new TableColumn<>("STATUS");
        statusCol.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().hasResponded() ? "RESPONDED" : "REQUEST TIMED OUT"));
        statusCol.setPrefWidth(180);

        hopTable.getColumns().setAll(hopCol, ipCol, latencyCol, statusCol);
        hopTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        hopTable.setPlaceholder(new Label("No traceroute run yet. Enter a destination and click Run Traceroute."));
        hopTable.setPrefHeight(260);

        panel.getChildren().addAll(title, hopTable);
        return panel;
    }

    private void startProbe() {
        String target = targetField.getText().trim();
        try {
            TracerouteMonitor.validateTarget(target);
        } catch (IllegalArgumentException ex) {
            statusLabel.setText("Validation Error: " + ex.getMessage());
            return;
        }

        int maxHops = 15;
        int timeout = 1000;
        try {
            maxHops = Integer.parseInt(maxHopsField.getText().trim());
            timeout = Integer.parseInt(timeoutField.getText().trim());
        } catch (NumberFormatException ignored) {
        }

        scanButton.setDisable(true);
        cancelButton.setDisable(false);
        adoptButton.setDisable(true);
        exportButton.setDisable(true);
        progressBar.setVisible(true);
        progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);

        currentHops.clear();
        hopTable.getItems().clear();
        statusLabel.setText("Probing network route to " + target + " in real-time...");

        final int fMaxHops = maxHops;
        final int fTimeout = timeout;

        Task<List<NetworkMeasurement.Hop>> task = new Task<>() {
            @Override
            protected List<NetworkMeasurement.Hop> call() throws Exception {
                return tracerouteMonitor.trace(target, fMaxHops, fTimeout, hop -> {
                    Platform.runLater(() -> {
                        currentHops.add(hop);
                        hopTable.getItems().add(hop);
                        discoveredGraph = graphBuilder.build(currentHops);
                        routerCountLabel.setText(String.valueOf(discoveredGraph.getRouterCount()));
                        connectionCountLabel.setText(String.valueOf(discoveredGraph.getConnectionCount()));
                        drawTopology();
                    });
                });
            }
        };

        task.setOnSucceeded(e -> {
            progressBar.setVisible(false);
            scanButton.setDisable(false);
            cancelButton.setDisable(true);
            adoptButton.setDisable(false);
            exportButton.setDisable(false);

            List<NetworkMeasurement.Hop> finalHops = task.getValue();
            currentHops.clear();
            currentHops.addAll(finalHops);
            hopTable.getItems().setAll(finalHops);

            discoveredGraph = graphBuilder.build(finalHops);

            double sum = 0.0;
            int count = 0;
            for (NetworkMeasurement.Hop h : finalHops) {
                if (h.hasResponded() && h.getLatencyMs() >= 0) {
                    sum += h.getLatencyMs();
                    count++;
                }
            }
            double avg = count > 0 ? (sum / count) : 0.0;

            lastMeasurement = new NetworkMeasurement(
                    target,
                    LocalDateTime.now(),
                    count > 0,
                    avg,
                    finalHops
            );

            routerCountLabel.setText(String.valueOf(discoveredGraph.getRouterCount()));
            connectionCountLabel.setText(String.valueOf(discoveredGraph.getConnectionCount()));
            avgLatencyLabel.setText(count > 0 ? String.format("%.2f ms", avg) : "—");
            timestampLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));

            statusLabel.setText("Traceroute completed for " + target + ". Discovered " + finalHops.size() + " hops (" + count + " responded).");
            drawTopology();
        });

        task.setOnFailed(e -> {
            progressBar.setVisible(false);
            scanButton.setDisable(false);
            cancelButton.setDisable(true);
            adoptButton.setDisable(discoveredGraph != null && discoveredGraph.getRouterCount() >= 2);
            exportButton.setDisable(currentHops.isEmpty());

            Throwable err = task.getException();
            statusLabel.setText("Probe halted: " + (err != null ? err.getMessage() : "Unknown error"));
        });

        Thread th = new Thread(task, "CNRO-Traceroute-Worker");
        th.setDaemon(true);
        th.start();
    }

    private void cancelProbe() {
        tracerouteMonitor.cancel();
        statusLabel.setText("Cancelling probe...");
    }

    private void adoptTopology() {
        if (discoveredGraph == null || discoveredGraph.getRouterCount() < 2) {
            statusLabel.setText("At least 2 responding routers are required to form an operational topology.");
            return;
        }

        routeService.setGraph(discoveredGraph, "Live Traceroute (" + targetField.getText().trim() + ")");
        statusLabel.setText("Discovered topology adopted into Route Planner! You can now calculate routes across live hops.");
    }

    private void exportHopData() {
        if (lastMeasurement == null || lastMeasurement.getHops().isEmpty()) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Traceroute Hops as CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV File (*.csv)", "*.csv"));
        chooser.setInitialFileName("cnro_traceroute_" + targetField.getText().trim().replace('.', '_') + ".csv");

        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file != null) {
            try {
                exportService.exportHopsToCsv(lastMeasurement, file);
                statusLabel.setText("Exported hop data successfully to " + file.getName());
            } catch (Exception ex) {
                statusLabel.setText("Export failed: " + ex.getMessage());
            }
        }
    }

    private void drawTopology() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 0 || h <= 0) return;

        gc.clearRect(0, 0, w, h);
        gc.setFill(Color.web("#0B1424"));
        gc.fillRoundRect(0, 0, w, h, 14, 14);

        if (currentHops.isEmpty()) {
            gc.setFill(MUTED);
            gc.setFont(Font.font("Segoe UI", 13));
            gc.fillText("Initiate a traceroute probe to observe live router hops and interconnections.", 30, h / 2.0);
            return;
        }

        int count = currentHops.size();
        double[] x = new double[count];
        double y = h / 2.0;

        for (int i = 0; i < count; i++) {
            x[i] = count == 1 ? w / 2.0 : (45 + i * (w - 90) / (count - 1));
        }

        // Draw connections for valid consecutive hops
        if (discoveredGraph != null) {
            for (Connection conn : discoveredGraph.getAllConnections()) {
                int idxA = findHopIndex(conn.getSource().getName());
                int idxB = findHopIndex(conn.getDestination().getName());
                if (idxA >= 0 && idxB >= 0) {
                    gc.setStroke(EDGE);
                    gc.setLineWidth(3);
                    gc.strokeLine(x[idxA], y, x[idxB], y);

                    // Weight label
                    double mx = (x[idxA] + x[idxB]) / 2.0;
                    gc.setFill(CYAN);
                    gc.setFont(Font.font("Segoe UI", 9.5));
                    gc.fillText(String.format("%.1f ms", conn.getWeight()), mx - 18, y - 24);
                }
            }
        }

        // Draw each hop node
        for (int i = 0; i < count; i++) {
            NetworkMeasurement.Hop hop = currentHops.get(i);
            boolean ok = hop.hasResponded();

            gc.setFill(ok ? Color.web("#123D50") : Color.web("#262E3B"));
            gc.fillOval(x[i] - 18, y - 18, 36, 36);

            gc.setStroke(ok ? CYAN : TIMEOUT_COLOR);
            gc.setLineWidth(1.8);
            gc.strokeOval(x[i] - 18, y - 18, 36, 36);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Segoe UI", 10.5));
            gc.fillText("H" + hop.getHopNumber(), x[i] - 10, y + 4);

            // IP label
            gc.setFill(ok ? Color.web("#DCEAF5") : TIMEOUT_COLOR);
            gc.setFont(Font.font("Segoe UI", 8.5));
            String label = ok ? hop.getIpAddress() : "TIMEOUT";
            gc.fillText(label, x[i] - (label.length() * 2.2), y + 34);
        }
    }

    private int findHopIndex(String targetName) {
        for (int i = 0; i < currentHops.size(); i++) {
            NetworkMeasurement.Hop h = currentHops.get(i);
            if (h.hasResponded()) {
                String candidate = "Hop " + h.getHopNumber() + " (" + h.getIpAddress() + ")";
                if (candidate.equals(targetName) || h.getIpAddress().equals(targetName)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }
}
