package com.cnro.ui.pages;

import com.cnro.model.RouteRecord;
import com.cnro.service.ExportService;
import com.cnro.service.RouteService;
import com.cnro.storage.LocalStorage;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

/**
 * Route History Page with persistent storage, search filtering, route restoration, and CSV export.
 */
public class RouteHistoryPage extends VBox {

    private final RouteService routeService;
    private final LocalStorage localStorage;
    private final ExportService exportService = new ExportService();

    private final ObservableList<RouteRecord> masterRecords = FXCollections.observableArrayList();
    private final FilteredList<RouteRecord> filteredRecords = new FilteredList<>(masterRecords, p -> true);

    private final TableView<RouteRecord> historyTable = new TableView<>(filteredRecords);
    private final Label countLabel = new Label();
    private final Label feedbackLabel = new Label();

    public RouteHistoryPage(RouteService routeService, LocalStorage localStorage) {
        this.routeService = routeService;
        this.localStorage = localStorage;

        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
        reloadHistory();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("WORKSPACE / SESSION & HISTORICAL RECORDS");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Route History");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Review, filter, restore, and export all recorded path calculations across current and prior sessions.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Action & Filter Bar
        HBox actionBar = buildActionBar();

        // Table Panel
        VBox tablePanel = buildTablePanel();

        getChildren().addAll(heading, actionBar, tablePanel);
    }

    private HBox buildActionBar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 18, 14, 18));
        bar.getStyleClass().add("surface-panel");

        TextField searchField = new TextField();
        searchField.setPromptText("Filter by source, destination, algorithm, or date...");
        searchField.getStyleClass().add("router-selector");
        searchField.setPrefWidth(320);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredRecords.setPredicate(record -> {
                if (newVal == null || newVal.isBlank()) return true;
                String q = newVal.toLowerCase().trim();
                return record.getSource().toLowerCase().contains(q) ||
                        record.getDestination().toLowerCase().contains(q) ||
                        record.getPathText().toLowerCase().contains(q) ||
                        record.getAlgorithm().toLowerCase().contains(q) ||
                        record.getTimestamp().toLowerCase().contains(q);
            });
            updateCountLabel();
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button restoreBtn = new Button("Restore Selected Route  ↩");
        restoreBtn.getStyleClass().add("calculate-button");
        restoreBtn.setOnAction(e -> restoreSelectedRoute());

        Button exportBtn = new Button("Export to CSV  💾");
        exportBtn.getStyleClass().add("calculate-button");
        exportBtn.setOnAction(e -> exportToCsv());

        Button clearBtn = new Button("Clear History  🗑");
        clearBtn.getStyleClass().add("calculate-button");
        clearBtn.setOnAction(e -> clearAllHistory());

        bar.getChildren().addAll(searchField, sp, restoreBtn, exportBtn, clearBtn);
        return bar;
    }

    private VBox buildTablePanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("surface-panel");
        panel.setPadding(new Insets(18));

        Label t = new Label("Saved Path Calculation Records");
        t.getStyleClass().add("panel-heading");

        Label hint = new Label("Select a row and click Restore Selected Route to make it the current route again and visualize it on the Topology / Route Planner pages.");
        hint.getStyleClass().add("panel-subtitle");

        historyTable.getColumns().add(col("TIMESTAMP", RouteRecord::getTimestamp, 150));
        historyTable.getColumns().add(col("ORIGIN", RouteRecord::getSource, 90));
        historyTable.getColumns().add(col("DESTINATION", RouteRecord::getDestination, 110));
        historyTable.getColumns().add(col("PATH SEQUENCE", RouteRecord::getPathText, 250));
        historyTable.getColumns().add(col("TOTAL COST", r -> String.format("%.2f", r.getTotalCost()), 100));
        historyTable.getColumns().add(col("HOPS", r -> String.valueOf(r.getHopCount()), 70));
        historyTable.getColumns().add(col("ALGORITHM", RouteRecord::getAlgorithm, 120));
        historyTable.getColumns().add(col("NETWORK", RouteRecord::getNetworkContext, 140));

        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.setPlaceholder(new Label("No route calculations recorded yet."));
        historyTable.setPrefHeight(440);

        historyTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                feedbackLabel.setText("Selected route: " + selected.getSource() + " ➔ " + selected.getDestination() + " (" + selected.getPathText() + ")");
            }
        });

        countLabel.getStyleClass().add("panel-subtitle");
        feedbackLabel.setStyle("-fx-text-fill: #35D7F2; -fx-font-size: 11px;");

        HBox footer = new HBox(15, countLabel, feedbackLabel);
        footer.setAlignment(Pos.CENTER_LEFT);

        panel.getChildren().addAll(t, hint, historyTable, footer);
        return panel;
    }

    private TableColumn<RouteRecord, String> col(String title, java.util.function.Function<RouteRecord, String> valGetter, double minWidth) {
        TableColumn<RouteRecord, String> c = new TableColumn<>(title);
        c.setCellValueFactory(d -> new ReadOnlyStringWrapper(valGetter.apply(d.getValue())));
        c.setMinWidth(minWidth);
        return c;
    }

    public void reloadHistory() {
        masterRecords.clear();
        if (localStorage != null) {
            List<RouteRecord> loaded = localStorage.loadAllRoutes();
            masterRecords.addAll(loaded);
        }
        updateCountLabel();
    }

    private void updateCountLabel() {
        countLabel.setText("Showing " + filteredRecords.size() + " of " + masterRecords.size() + " saved calculation records");
    }

    /**
     * Restores the selected record as the application's current route.
     * Restoration is only possible when the stored path still exists on
     * the active graph; the feedback label says so honestly when it does
     * not (previously, selecting a row merely changed a label while the
     * hint text promised a restore that never happened).
     */
    private void restoreSelectedRoute() {
        RouteRecord selected = historyTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            feedbackLabel.setText("Select a history row first, then click Restore Selected Route.");
            return;
        }
        routeService.restoreRoute(selected).ifPresentOrElse(
                route -> feedbackLabel.setText("Restored route " + route.getPathString()
                        + " (cost " + String.format("%.2f", route.getTotalCost())
                        + " recomputed on the current graph). Open Route Planner or Topology to view it highlighted."),
                () -> feedbackLabel.setText("Cannot restore: the path " + selected.getPathText()
                        + " does not exist on the currently active graph ("
                        + routeService.getNetworkContextName() + ").")
        );
    }

    private void clearAllHistory() {
        masterRecords.clear();
        if (localStorage != null) {
            localStorage.clearHistory();
        }
        updateCountLabel();
        feedbackLabel.setText("Route history cleared.");
    }

    private void exportToCsv() {
        if (masterRecords.isEmpty()) {
            feedbackLabel.setText("No records available to export.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Route History to CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV File (*.csv)", "*.csv"));
        chooser.setInitialFileName("cnro_route_history.csv");

        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file != null) {
            try {
                exportService.exportRoutesToCsv(filteredRecords, file);
                feedbackLabel.setText("Saved " + filteredRecords.size() + " records to " + file.getName());
            } catch (Exception ex) {
                feedbackLabel.setText("Export failed: " + ex.getMessage());
            }
        }
    }
}
