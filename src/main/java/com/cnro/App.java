
package com.cnro;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;
import com.cnro.data.SampleNetwork;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.RouteResult;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ScrollPane;


import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import com.cnro.model.Connection;

public class App extends Application {

    private final String background = "#0B1120";
    private final String panel = "#151F32";
    private final String accent = "#22D3EE";
    private final String textColor = "#E2E8F0";

    @Override
    public void start(Stage stage) {


        NetworkGraph graph = SampleNetwork.createNetwork();
        Dijkstra dijkstra = new Dijkstra();
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: " + background + ";");

        // SIDEBAR
        VBox sidebar = new VBox(18);
        sidebar.setPadding(new Insets(25));
        sidebar.setPrefWidth(230);
        sidebar.setStyle("-fx-background-color: #101A2B;");

        Label logo = new Label("CNRO");
        logo.setStyle(
            "-fx-text-fill: " + accent +
            "; -fx-font-size: 28px; -fx-font-weight: bold;"
        );

        Label menuTitle = new Label("MAIN MENU");
        menuTitle.setStyle(
            "-fx-text-fill: #64748B; -fx-font-size: 11px;"
        );

        Button dashboardBtn = createMenuButton("Dashboard");
        Button topologyBtn = createMenuButton("Network Topology");
        Button routeBtn = createMenuButton("Find Route");
        Button historyBtn = createMenuButton("Route History");

        sidebar.getChildren().addAll(
            logo,
            new Label(" "),
            menuTitle,
            dashboardBtn,
            topologyBtn,
            routeBtn,
            historyBtn
        );

        // TOP BAR
        HBox topBar = new HBox();
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(22, 30, 22, 30));
        topBar.setStyle("-fx-background-color: " + panel + ";");

        Label pageTitle = new Label("Network Dashboard");
        pageTitle.setStyle(
            "-fx-text-fill: " + textColor +
            "; -fx-font-size: 23px; -fx-font-weight: bold;"
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label status = new Label("● SYSTEM READY");
        status.setStyle(
            "-fx-text-fill: #34D399; -fx-font-size: 12px;"
        );

        topBar.getChildren().addAll(pageTitle, spacer, status);

        // MAIN CONTENT
        VBox content = new VBox(22);
        content.setPadding(new Insets(30));

        Label welcome = new Label("Welcome to CNRO");
        welcome.setStyle(
            "-fx-text-fill: " + textColor +
            "; -fx-font-size: 25px; -fx-font-weight: bold;"
        );

        Label description = new Label(
            "Monitor your network and calculate optimal routes."
        );
        description.setStyle("-fx-text-fill: #94A3B8;");

        // STATISTICS CARDS
        HBox statistics = new HBox(18);

        statistics.getChildren().addAll(
    createStatCard(
        "TOTAL ROUTERS",
        String.valueOf(graph.getRouterCount()),
        "Network nodes"
    ),

    createStatCard(
        "CONNECTIONS",
        String.valueOf(graph.getConnectionCount()),
        "Network links"
    ),

    createStatCard(
        "ACTIVE ROUTES",
        "0",
        "Calculated routes"
    )
);

        // NETWORK WORKSPACE
        VBox networkPanel = new VBox(15);
        networkPanel.setPadding(new Insets(25));
        networkPanel.setStyle(
            "-fx-background-color: " + panel +
            "; -fx-background-radius: 12;"
        );

        Label networkTitle = new Label("Network Topology");
        networkTitle.setStyle(
            "-fx-text-fill: " + textColor +
            "; -fx-font-size: 19px; -fx-font-weight: bold;"
        );

        Canvas topologyCanvas = new Canvas(900, 260);

drawNetwork(topologyCanvas, graph, Collections.emptyList());

StackPane visualizationArea = new StackPane(topologyCanvas);
visualizationArea.setMinHeight(260);
visualizationArea.setStyle(
    "-fx-background-color: #0B1527;" +
    "-fx-background-radius: 8;"
);
        visualizationArea.setMinHeight(260);
        visualizationArea.setStyle(
            "-fx-background-color: #0B1527;" +
            "-fx-background-radius: 8;"
        );

        networkPanel.getChildren().addAll(
            networkTitle,
            visualizationArea
        );


// ROUTE CALCULATOR

VBox routePanel = new VBox(15);
routePanel.setPadding(new Insets(25));

routePanel.setStyle(
    "-fx-background-color: " + panel +
    "; -fx-background-radius: 12;"
);

Label routeTitle = new Label("Find Shortest Route");

routeTitle.setStyle(
    "-fx-text-fill: " + textColor +
    "; -fx-font-size: 19px; -fx-font-weight: bold;"
);

ComboBox<String> sourceSelector = new ComboBox<>();
ComboBox<String> destinationSelector = new ComboBox<>();

for (Router router : graph.getRouters()) {
    sourceSelector.getItems().add(router.getId());
    destinationSelector.getItems().add(router.getId());
}

sourceSelector.setValue("R1");
destinationSelector.setValue("R5");

Button findRouteButton = new Button("Find Shortest Route");

findRouteButton.setStyle(
    "-fx-background-color: " + accent +
    "; -fx-text-fill: #0B1120;" +
    "-fx-font-weight: bold;" +
    "-fx-padding: 12 20 12 20;" +
    "-fx-cursor: hand;"
);

Label routeResult = new Label("Select routers to calculate a route.");

routeResult.setStyle(
    "-fx-text-fill: " + textColor +
    "; -fx-font-size: 14px;"
);

findRouteButton.setOnAction(event -> {

    String sourceId = sourceSelector.getValue();
    String destinationId = destinationSelector.getValue();

    if (sourceId == null || destinationId == null) {
        routeResult.setText("Please select both routers.");
        return;
    }

    try {
        RouteResult result = dijkstra.findShortestPath(
            graph,
            sourceId,
            destinationId
        );

        if (result.isRouteFound()) {
            drawNetwork(
            topologyCanvas,
            graph,
            result.getPath()
        );

            StringBuilder routeText = new StringBuilder();

            for (int i = 0; i < result.getPath().size(); i++) {

                routeText.append(
                    result.getPath().get(i).getId()
                );

                if (i < result.getPath().size() - 1) {
                    routeText.append(" → ");
                }
            }

            routeResult.setText(
                "Shortest Route: " + routeText +
                "\nTotal Cost: " + result.getTotalCost() +
                "\nTotal Hops: " + result.getHopCount()
            );

        } else {
    routeResult.setText("No route found.");

    drawNetwork(
        topologyCanvas,
        graph,
        Collections.emptyList()
    );
}

    } catch (IllegalArgumentException exception) {

    routeResult.setText(exception.getMessage());

    drawNetwork(
        topologyCanvas,
        graph,
        Collections.emptyList()
    );
}
});

HBox routeSelectors = new HBox(
    15,
    new VBox(8, new Label("Source Router"), sourceSelector),
    new VBox(8, new Label("Destination Router"), destinationSelector)
);

routePanel.getChildren().addAll(
    routeTitle,
    routeSelectors,
    findRouteButton,
    routeResult
);


content.getChildren().addAll(
    welcome,
    description,
    statistics,
    networkPanel,
    routePanel
);

root.setLeft(sidebar);
root.setTop(topBar);

// Make dashboard content scrollable
ScrollPane scrollPane = new ScrollPane(content);

scrollPane.setFitToWidth(true);
scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

scrollPane.setStyle(
    "-fx-background: " + background + ";" +
    "-fx-background-color: " + background + ";" +
    "-fx-border-color: transparent;"
);

root.setCenter(scrollPane);

        Scene scene = new Scene(root, 1150, 750);

        stage.setTitle("Computer Network Route Optimizer");
        stage.setMinWidth(950);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();
    }



private void drawNetwork(
        Canvas canvas,
        NetworkGraph graph,
        List<Router> highlightedPath) {

    GraphicsContext gc = canvas.getGraphicsContext2D();

    gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

    // Router positions
    Map<String, double[]> positions = new HashMap<>();

    positions.put("R1", new double[]{100, 75});
    positions.put("R2", new double[]{320, 55});
    positions.put("R3", new double[]{570, 75});
    positions.put("R4", new double[]{220, 210});
    positions.put("R5", new double[]{680, 210});

    // Identify routers belonging to the shortest path.
    Set<String> highlightedRouters = new HashSet<>();

    for (Router router : highlightedPath) {
        highlightedRouters.add(router.getId());
    }

    // Draw network connections.
    for (Connection connection : graph.getAllConnections()) {

        String sourceId = connection.getSource().getId();
        String destinationId = connection.getDestination().getId();

        double[] source = positions.get(sourceId);
        double[] destination = positions.get(destinationId);

        if (source == null || destination == null) {
            continue;
        }

        boolean isHighlighted = false;

        // Check whether this connection belongs to the route.
        for (int i = 0; i < highlightedPath.size() - 1; i++) {

            String pathSource = highlightedPath.get(i).getId();
            String pathDestination =
                    highlightedPath.get(i + 1).getId();

            if ((sourceId.equals(pathSource)
                    && destinationId.equals(pathDestination))
                ||
                (sourceId.equals(pathDestination)
                    && destinationId.equals(pathSource))) {

                isHighlighted = true;
                break;
            }
        }

        // Highlight shortest route connections.
        if (isHighlighted) {
            gc.setStroke(Color.web("#22D3EE"));
            gc.setLineWidth(5);
        } else {
            gc.setStroke(Color.web("#475569"));
            gc.setLineWidth(2);
        }

        gc.strokeLine(
                source[0], source[1],
                destination[0], destination[1]
        );

        // Display connection weight.
        double middleX = (source[0] + destination[0]) / 2;
        double middleY = (source[1] + destination[1]) / 2;

        gc.setFill(
                isHighlighted
                        ? Color.web("#67E8F9")
                        : Color.web("#94A3B8")
        );

        gc.setFont(Font.font("Arial", 13));

        gc.fillText(
                String.valueOf(connection.getWeight()),
                middleX + 5,
                middleY - 7
        );
    }

    // Draw routers.
    for (Router router : graph.getRouters()) {

        double[] position = positions.get(router.getId());

        if (position == null) {
            continue;
        }

        double x = position[0];
        double y = position[1];

        boolean isHighlighted =
                highlightedRouters.contains(router.getId());

        // Router background.
        gc.setFill(
                isHighlighted
                        ? Color.web("#155E75")
                        : Color.web("#164E63")
        );

        gc.fillOval(x - 24, y - 24, 48, 48);

        // Router border.
        gc.setStroke(
                isHighlighted
                        ? Color.web("#67E8F9")
                        : Color.web("#22D3EE")
        );

        gc.setLineWidth(isHighlighted ? 4 : 2);

        gc.strokeOval(x - 24, y - 24, 48, 48);

        // Router ID.
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", 13));

        gc.fillText(
                router.getId(),
                x - 10,
                y + 5
        );
    }
}

    private Button createMenuButton(String title) {

        Button button = new Button(title);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setPadding(new Insets(12));

        button.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #CBD5E1;" +
            "-fx-font-size: 13px;" +
            "-fx-cursor: hand;"
        );

        return button;
    }

    private VBox createStatCard(
        String title,
        String value,
        String description
    ) {

        VBox card = new VBox(12);
        card.setPadding(new Insets(20));
        card.setPrefHeight(125);
        card.setMaxWidth(Double.MAX_VALUE);

        card.setStyle(
            "-fx-background-color: " + panel +
            "; -fx-background-radius: 10;"
        );

        Label heading = new Label(title);
        heading.setStyle(
            "-fx-text-fill: #94A3B8; -fx-font-size: 11px;"
        );

        Label number = new Label(value);
        number.setStyle(
            "-fx-text-fill: " + accent +
            "; -fx-font-size: 27px; -fx-font-weight: bold;"
        );

        Label detail = new Label(description);
        detail.setStyle("-fx-text-fill: #64748B;");

        card.getChildren().addAll(heading, number, detail);

        HBox.setHgrow(card, Priority.ALWAYS);

        return card;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
