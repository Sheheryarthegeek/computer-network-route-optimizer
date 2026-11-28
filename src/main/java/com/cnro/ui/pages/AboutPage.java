package com.cnro.ui.pages;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Accordion;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * About CNRO Page and Built-in University Viva Preparation Guide.
 */
public class AboutPage extends VBox {

    public AboutPage() {
        setSpacing(20);
        setPadding(new Insets(28, 30, 34, 30));
        getStyleClass().add("dashboard-content");

        buildUI();
    }

    private void buildUI() {
        VBox heading = new VBox(5);
        Label eyebrow = new Label("ACADEMIC SHOWCASE / DSA VIVA & EXAM GUIDE");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("About CNRO & Viva Defense Guide");
        title.getStyleClass().add("page-heading");
        Label sub = new Label("Computer Network Route Optimizer (CNRO) is an academic desktop application designed to bridge fundamental Data Structures and Algorithms with real-world telecommunications.");
        sub.getStyleClass().add("page-description");
        heading.getChildren().addAll(eyebrow, title, sub);

        // Project Metadata Card
        VBox metaCard = buildMetadataCard();

        // Viva Preparation Accordion
        VBox vivaSection = buildVivaSection();

        getChildren().addAll(heading, metaCard, vivaSection);
    }

    private VBox buildMetadataCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-panel");
        card.setPadding(new Insets(20));

        Label t = new Label("Academic Project Specifications");
        t.getStyleClass().add("panel-heading");

        HBox grid = new HBox(30,
                new VBox(4, metaLabel("INSTITUTION"), metaValue("Salim Habib University")),
                new VBox(4, metaLabel("PROGRAM"), metaValue("BS Computer Science")),
                new VBox(4, metaLabel("SEMESTER / COURSE"), metaValue("3rd Semester | Data Structures & Algorithms")),
                new VBox(4, metaLabel("ENGINEERING STACK"), metaValue("Java 21 LTS | JavaFX 21 | Maven"))
        );

        card.getChildren().addAll(t, grid);
        return card;
    }

    private VBox buildVivaSection() {
        VBox section = new VBox(12);
        section.getStyleClass().add("surface-panel");
        section.setPadding(new Insets(20));

        Label t = new Label("University Viva Demonstration Q&A Cheat Sheet");
        t.getStyleClass().add("panel-heading");
        Label sub = new Label("Detailed theoretical foundations and technical questions for project presentation and viva examination.");
        sub.getStyleClass().add("panel-subtitle");

        Accordion accordion = new Accordion();

        accordion.getPanes().addAll(
                qPane("1. What is a graph, and why is a computer network modeled as one?",
                        "A graph G = (V, E) is a non-linear data structure consisting of a set of vertices (V) representing entities, and edges (E) representing relationships between them.\n\n" +
                        "In computer networks, vertices represent routers, switches, or hosts, while edges represent physical or logical communication links (cables, fiber optics, wireless channels). Modeling the network as a graph enables the application of rigorous graph theory algorithms—such as shortest path routing, minimum spanning trees, and maximum flow—to optimize data packet transmission and network topology design."),

                qPane("2. Why use an Adjacency List instead of an Adjacency Matrix?",
                        "An Adjacency Matrix requires O(V²) space regardless of how many links exist, which is highly inefficient for sparse networks where each router connects to only a few neighbors (E << V²).\n\n" +
                        "An Adjacency List requires O(V + E) space, storing only actual existing links. Furthermore, iterating over a router's immediate neighbors takes O(deg(v)) in an adjacency list compared to O(V) in an adjacency matrix, making Dijkstra's algorithm significantly faster."),

                qPane("3. What is Dijkstra's Algorithm, and how does the Min-PriorityQueue optimize it?",
                        "Dijkstra's Algorithm solves the Single-Source Shortest Path (SSSP) problem on weighted graphs with non-negative edge weights using a greedy strategy.\n\n" +
                        "A naive Dijkstra implementation scans all vertices in O(V) time to find the unvisited node with minimum distance, leading to O(V²) complexity. By using a Binary Min-Heap (PriorityQueue in Java), extracting the minimum distance node takes O(log V) time, and updating distances (edge relaxation) takes O(E log V). This reduces total time complexity to O((V + E) log V)."),

                qPane("4. What is Yen's K-Shortest Loopless Paths Algorithm?",
                        "Yen's algorithm computes ranked alternative routes (1st, 2nd, ..., Kth shortest) without cycles. It works by branching off previously discovered paths at various 'spur nodes'.\n\n" +
                        "The candidate path is divided into a 'root path' (from source to spur node) and a 'spur path' (calculated by Dijkstra on a temporary subgraph where previously used edges sharing the same root are banned). Node banning prevents cycles. The best candidate is selected using a priority queue, guaranteeing optimal fallback ranking."),

                qPane("5. What is traceroute, and why do some intermediate hops time out?",
                        "Traceroute discovers network routes by sending packets with incrementing IP Time-to-Live (TTL) values. When a router receives a packet with TTL=1, it decrements the TTL to 0, drops the packet, and sends back an ICMP 'Time Exceeded' message revealing its IP.\n\n" +
                        "Timeouts ('Request timed out' or '*') occur because many enterprise and backbone network routers configure ICMP rate-limiting or firewall policies to drop ICMP packets for security and CPU protection. A timeout does not mean the router or destination is down, but that the router declined to send an ICMP reply."),

                qPane("6. What is Round-Trip Time (RTT), and how does it differ from physical link latency?",
                        "RTT is the total cumulative time taken for a packet to travel from the source host to the target and back. Traceroute measures end-to-end RTT from the client to each respective hop.\n\n" +
                        "Link latency is the one-way delay across a single physical wire between two adjacent routers. The difference between consecutive RTTs is an *approximate estimated link cost*, not exact physical link latency, due to queuing delays, asymmetric routing, and return path variations.")
        );

        accordion.setExpandedPane(accordion.getPanes().get(0));

        section.getChildren().addAll(t, sub, accordion);
        return section;
    }

    private TitledPane qPane(String question, String answer) {
        Label ansLabel = new Label(answer);
        ansLabel.setWrapText(true);
        ansLabel.getStyleClass().add("about-answer");
        ansLabel.setStyle("-fx-font-size: 12px; -fx-line-spacing: 4px;");

        VBox content = new VBox(ansLabel);
        content.setPadding(new Insets(12));
        content.getStyleClass().add("route-card");

        TitledPane pane = new TitledPane(question, content);
        pane.getStyleClass().add("qa-question");
        pane.setStyle("-fx-font-weight: bold;");
        return pane;
    }

    private Label metaLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("mini-label");
        return l;
    }

    private Label metaValue(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("selected-metric");
        l.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");
        return l;
    }
}
