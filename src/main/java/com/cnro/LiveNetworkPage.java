
package com.cnro;

import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.beans.property.ReadOnlyStringWrapper;

import com.cnro.graph.DynamicGraphBuilder;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.network.NetworkMeasurement;
import com.cnro.network.TracerouteMonitor;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class LiveNetworkPage extends VBox {

    private final TextField targetField = new TextField("1.1.1.1");
    private final Button scanButton = new Button("Run traceroute");
    private final Button refreshButton = new Button("Refresh measurements");

    private final Label status = new Label("Ready to collect measurements");
    private final Label routerCount = new Label("—");
    private final Label connectionCount = new Label("—");
    private final Label timestamp = new Label("Not measured yet");

    private final Canvas canvas = new Canvas(900, 430);
    private final TableView<NetworkMeasurement.Hop> hopTable =
        new TableView<>();
    private final TracerouteMonitor tracerouteMonitor =
            new TracerouteMonitor();

    private final DynamicGraphBuilder graphBuilder =
            new DynamicGraphBuilder();

    private NetworkGraph currentGraph;
    private List<NetworkMeasurement.Hop> currentHops = new ArrayList<>();

    private static final Color CYAN = Color.web("#35D7F2");
    private static final Color MUTED = Color.web("#8192AA");
    private static final Color EDGE = Color.web("#34465F");

    public LiveNetworkPage() {

        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        Label eyebrow = new Label("NETWORK INTELLIGENCE / LIVE MONITOR");
        eyebrow.getStyleClass().add("eyebrow");

        Label title = new Label("Live network monitoring");
        title.getStyleClass().add("page-heading");

        Label subtitle = new Label(
                "Discover real network hops and build a topology from measured traceroute data."
        );
        subtitle.getStyleClass().add("page-description");
        subtitle.setWrapText(true);

        VBox heading = new VBox(6, eyebrow, title, subtitle);

        targetField.setPromptText("Enter IP address or hostname");
        targetField.getStyleClass().add("router-selector");
        targetField.setPrefWidth(260);

        scanButton.getStyleClass().add("calculate-button");
        refreshButton.getStyleClass().add("calculate-button");

        scanButton.setOnAction(event -> runScan());
        refreshButton.setOnAction(event -> runScan());

        HBox controls = new HBox(12,
                targetField, scanButton, refreshButton);
        controls.setAlignment(Pos.CENTER_LEFT);

        VBox metrics = new VBox(10);
        metrics.getStyleClass().add("surface-panel");
        metrics.setPadding(new Insets(18));

        HBox metricRow = new HBox(35,
                metric("OBSERVED ROUTERS", routerCount),
                metric("VALID CONNECTIONS", connectionCount),
                metric("LAST MEASUREMENT", timestamp));

        metrics.getChildren().addAll(
                new Label("LIVE MEASUREMENT SUMMARY"),
                metricRow
        );

        VBox topologyPanel = new VBox(14);
        topologyPanel.getStyleClass().add("surface-panel");
        topologyPanel.setPadding(new Insets(20));

        Label topologyTitle = new Label("Observed network topology");
        topologyTitle.getStyleClass().add("panel-heading");

        canvas.setWidth(900);
        canvas.setHeight(430);

        topologyPanel.getChildren().addAll(
                topologyTitle, canvas
        );

        status.getStyleClass().add("panel-subtitle");

getChildren().addAll(
        heading,
        controls,
        status,
        metrics,
        topologyPanel,
        buildHopDetailsTable()
);

        HBox.setHgrow(targetField, Priority.ALWAYS);
        setMaxWidth(Double.MAX_VALUE);
    }

  
private VBox buildHopDetailsTable() {

    VBox panel = new VBox(14);
    panel.getStyleClass().add("surface-panel");
    panel.setPadding(new Insets(20));

    Label title = new Label("Traceroute hop details");
    title.getStyleClass().add("panel-heading");

    TableColumn<NetworkMeasurement.Hop, String> hopColumn =
            new TableColumn<>("HOP");

    hopColumn.setCellValueFactory(data ->
            new ReadOnlyStringWrapper(
                    String.valueOf(data.getValue().getHopNumber())
            )
    );

    TableColumn<NetworkMeasurement.Hop, String> ipColumn =
            new TableColumn<>("IP ADDRESS");

    ipColumn.setCellValueFactory(data -> {
        NetworkMeasurement.Hop hop = data.getValue();

        String ip = hop.getIpAddress();

        return new ReadOnlyStringWrapper(
                ip == null || ip.isBlank() ? "Unknown" : ip
        );
    });

    TableColumn<NetworkMeasurement.Hop, String> latencyColumn =
            new TableColumn<>("LATENCY");

    latencyColumn.setCellValueFactory(data -> {
        NetworkMeasurement.Hop hop = data.getValue();

        String latency = hop.hasResponded()
                ? String.format("%.2f ms", hop.getLatencyMs())
                : "—";

        return new ReadOnlyStringWrapper(latency);
    });

    TableColumn<NetworkMeasurement.Hop, String> statusColumn =
            new TableColumn<>("STATUS");

    statusColumn.setCellValueFactory(data ->
            new ReadOnlyStringWrapper(
                    data.getValue().hasResponded()
                            ? "RESPONDED"
                            : "TIMED OUT"
            )
    );

    hopTable.getColumns().setAll(
            hopColumn,
            ipColumn,
            latencyColumn,
            statusColumn
    );

    hopTable.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
    );

    hopTable.setPlaceholder(
            new Label("Run traceroute to view hop details.")
    );

    hopTable.setPrefHeight(300);
    hopTable.setMinHeight(200);
    hopTable.setMaxWidth(Double.MAX_VALUE);

    panel.getChildren().addAll(title, hopTable);

    return panel;
}

    private VBox metric(String caption, Label value) {

        Label title = new Label(caption);
        title.getStyleClass().add("mini-label");

        value.getStyleClass().add("selected-metric");

        return new VBox(7, title, value);
    }

    private void runScan() {

        String target = targetField.getText().trim();

        if (target.isBlank()) {
            status.setText("Please enter a destination.");
            return;
        }

        scanButton.setDisable(true);
        refreshButton.setDisable(true);
        status.setText("Collecting real traceroute measurements...");

        Task<List<NetworkMeasurement.Hop>> task = new Task<>() {

            @Override
            protected List<NetworkMeasurement.Hop> call()
                    throws Exception {

                return tracerouteMonitor.trace(target);
            }
        };

        task.setOnSucceeded(event -> {

            currentHops = task.getValue();
            hopTable.getItems().setAll(currentHops);
            currentGraph = graphBuilder.build(currentHops);

            routerCount.setText(
                    String.valueOf(currentGraph.getRouterCount()));

            connectionCount.setText(
                    String.valueOf(currentGraph.getConnectionCount()));

            timestamp.setText(
                    LocalDateTime.now().format(
                            DateTimeFormatter.ofPattern("HH:mm:ss dd MMM")));

            status.setText(
                    "Measurement completed for " + target
                    + " | " + currentHops.size() + " observed hops"
            );

            drawTopology();

            scanButton.setDisable(false);
            refreshButton.setDisable(false);
        });

        task.setOnFailed(event -> {

            Throwable error = task.getException();

            status.setText("Measurement failed: "
                    + (error == null ? "Unknown error" : error.getMessage()));

            scanButton.setDisable(false);
            refreshButton.setDisable(false);
        });

        Thread thread = new Thread(task, "CNRO-Network-Scanner");
        thread.setDaemon(true);
        thread.start();
    }

  
private void drawTopology() {

    GraphicsContext gc = canvas.getGraphicsContext2D();

    double width = canvas.getWidth();
    double height = canvas.getHeight();

    gc.clearRect(0, 0, width, height);

    gc.setFill(Color.web("#0B1424"));
    gc.fillRoundRect(0, 0, width, height, 18, 18);

    if (currentHops.isEmpty()) {
        gc.setFill(MUTED);
        gc.setFont(Font.font("Segoe UI", 15));
        gc.fillText("Run a traceroute to discover network nodes.", 30, 55);
        return;
    }

    // Display every observed hop, including timeouts.
    int count = currentHops.size();

    double[] x = new double[count];
    double y = height / 2;

    for (int i = 0; i < count; i++) {
        x[i] = count == 1
                ? width / 2
                : 55 + i * (width - 110) / (count - 1);
    }

    // Draw only connections present in the generated graph.
    if (currentGraph != null) {

        for (Connection connection : currentGraph.getAllConnections()) {

            int sourceIndex = findHopIndex(
                    currentHops,
                    connection.getSource().getName()
            );

            int destinationIndex = findHopIndex(
                    currentHops,
                    connection.getDestination().getName()
            );

            if (sourceIndex < 0 || destinationIndex < 0) {
                continue;
            }

            gc.setStroke(EDGE);
            gc.setLineWidth(3);

            gc.strokeLine(
                    x[sourceIndex], y,
                    x[destinationIndex], y
            );

            gc.setFill(CYAN);
            gc.setFont(Font.font("Segoe UI", 10));

            gc.fillText(
                    String.format("%.2f ms", connection.getWeight()),
                    (x[sourceIndex] + x[destinationIndex]) / 2 - 20,
                    y - 28
            );
        }
    }

    // Draw every hop.
    for (int i = 0; i < count; i++) {

        NetworkMeasurement.Hop hop = currentHops.get(i);

        boolean responded = hop.hasResponded();

        Color nodeColor = responded
                ? Color.web("#123D50")
                : Color.web("#343B48");

        Color borderColor = responded
                ? CYAN
                : Color.web("#8993A2");

        gc.setFill(nodeColor);
        gc.fillOval(x[i] - 20, y - 20, 40, 40);

        gc.setStroke(borderColor);
        gc.setLineWidth(2);
        gc.strokeOval(x[i] - 20, y - 20, 40, 40);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Segoe UI", 11));

        String hopLabel = "H" + hop.getHopNumber();

        gc.fillText(
                hopLabel,
                x[i] - 12,
                y + 4
        );

        gc.setFill(MUTED);
        gc.setFont(Font.font("Segoe UI", 9));

        String ip = responded
                ? hop.getIpAddress()
                : "No response";

        if (ip == null || ip.isBlank()) {
            ip = "Unknown";
        }

        gc.fillText(
                ip,
                x[i] - 35,
                y + 43
        );

        // Display timeout status beneath the node.
        if (!responded) {
            gc.setFill(Color.web("#F0AD64"));
            gc.setFont(Font.font("Segoe UI", 9));

            gc.fillText(
                    "TIMEOUT",
                    x[i] - 25,
                    y + 59
            );
        }
    }
}


private int findHopIndex(
        List<NetworkMeasurement.Hop> hops, String ip) {

    if (ip == null) {
        return -1;
    }

    for (int i = 0; i < hops.size(); i++) {

        NetworkMeasurement.Hop hop = hops.get(i);

        if (hop.hasResponded()
                && ip.equals(hop.getIpAddress())) {
            return i;
        }
    }

    return -1;
}
}

