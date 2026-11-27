package com.cnro.ui.pages;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.service.ExportService;
import com.cnro.service.RouteService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;

/**
 * Network Analytics Page providing graph theory metrics, latency variation stats,
 * and automated network audit report generation.
 */
public class NetworkAnalyticsPage extends VBox {

    private final RouteService routeService;
    private final ExportService exportService = new ExportService();

    private Label densityVal;
    private Label avgDegreeVal;
    private Label bottleneckVal;
    private Label bottleneckDetail;
    private TextArea reportArea;

    public NetworkAnalyticsPage(RouteService routeService) {
        this.routeService = routeService;
        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        routeService.addGraphChangeListener(this::refreshMetrics);
        routeService.addRouteChangeListener(this::refreshMetrics);
        refreshMetrics();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("INTELLIGENCE / GRAPH & PERFORMANCE ANALYTICS");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Network Performance & Graph Analytics");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Evaluate graph theoretical density, link congestion bottlenecks, and generate formal audit reports.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Top Analytics Cards
        HBox cards = new HBox(15,
                analyticsCard("GRAPH DENSITY", "0.00", "2|E| / (|V|(|V|-1))", l -> densityVal = l),
                analyticsCard("AVG NODE DEGREE", "0.0", "Mean connections per router", l -> avgDegreeVal = l),
                bottleneckCard()
        );

        // Audit Report Section
        VBox reportBox = buildReportSection();

        getChildren().addAll(heading, cards, reportBox);
    }

    private VBox analyticsCard(String title, String val, String sub, java.util.function.Consumer<Label> binder) {
        VBox box = new VBox(8);
        box.getStyleClass().add("surface-panel");
        box.setPadding(new Insets(16, 20, 16, 20));
        HBox.setHgrow(box, Priority.ALWAYS);

        Label t = new Label(title);
        t.getStyleClass().add("mini-label");
        Label v = new Label(val);
        v.getStyleClass().add("selected-metric");
        binder.accept(v);
        Label s = new Label(sub);
        s.getStyleClass().add("metric-detail");

        box.getChildren().addAll(t, v, s);
        return box;
    }

    private VBox bottleneckCard() {
        VBox box = new VBox(8);
        box.getStyleClass().add("surface-panel");
        box.setPadding(new Insets(16, 20, 16, 20));
        HBox.setHgrow(box, Priority.ALWAYS);

        Label t = new Label("BOTTLENECK LINK DETECTOR");
        t.getStyleClass().add("mini-label");

        bottleneckVal = new Label("None detected");
        bottleneckVal.setStyle("-fx-text-fill: #F6AD55; -fx-font-size: 14px; -fx-font-weight: bold;");

        bottleneckDetail = new Label("Highest estimated link cost");
        bottleneckDetail.getStyleClass().add("metric-detail");

        box.getChildren().addAll(t, bottleneckVal, bottleneckDetail);
        return box;
    }

    private VBox buildReportSection() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(20));

        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        Label t = new Label("Formal Network Audit & Optimization Report");
        t.getStyleClass().add("panel-heading");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button genBtn = new Button("Regenerate Report  ⚡");
        genBtn.getStyleClass().add("calculate-button");
        genBtn.setOnAction(e -> generateReport());

        Button saveBtn = new Button("Save Report (.txt)  💾");
        saveBtn.getStyleClass().add("calculate-button");
        saveBtn.setOnAction(e -> saveReportToFile());

        bar.getChildren().addAll(t, sp, genBtn, saveBtn);

        reportArea = new TextArea();
        reportArea.setEditable(false);
        reportArea.setPrefHeight(340);
        reportArea.setStyle("-fx-control-inner-background: #0B1424; -fx-text-fill: #35D7F2; -fx-font-family: 'Consolas', monospace; -fx-font-size: 11px;");

        panel.getChildren().addAll(bar, reportArea);
        return panel;
    }

    public void refreshMetrics() {
        NetworkGraph g = routeService.getActiveGraph();
        if (g == null) return;

        densityVal.setText(String.format("%.4f", g.getDensity()));
        avgDegreeVal.setText(String.format("%.2f", g.getAverageDegree()));

        // Detect bottleneck (highest cost link)
        Connection highest = null;
        for (Connection c : g.getAllConnections()) {
            if (highest == null || c.getWeight() > highest.getWeight()) {
                highest = c;
            }
        }

        if (highest != null) {
            bottleneckVal.setText(highest.getSource().getId() + " ⟷ " + highest.getDestination().getId() + " (" + String.format("%.1f", highest.getWeight()) + " ms)");
            bottleneckDetail.setText("Dominates path latency; candidate for link upgrade.");
        } else {
            bottleneckVal.setText("No connections");
            bottleneckDetail.setText("Empty network topology");
        }

        generateReport();
    }

    private void generateReport() {
        if (routeService.getActiveGraph() == null) return;
        String report = exportService.generateNetworkAuditReport(
                routeService.getActiveGraph(),
                routeService.getCurrentRoute(),
                null
        );
        reportArea.setText(report);
    }

    private void saveReportToFile() {
        if (reportArea.getText().isBlank()) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Network Audit Report");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Report (*.txt)", "*.txt"));
        chooser.setInitialFileName("cnro_network_audit_report.txt");

        File f = chooser.showSaveDialog(getScene().getWindow());
        if (f != null) {
            try (FileWriter w = new FileWriter(f, StandardCharsets.UTF_8)) {
                w.write(reportArea.getText());
            } catch (Exception ignored) {
            }
        }
    }
}
