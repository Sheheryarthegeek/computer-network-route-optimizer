package com.cnro.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Persistent record of a calculated route for session and long-term history tracking.
 */
public class RouteRecord {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String id;
    private final String timestamp;
    private final String source;
    private final String destination;
    private final String pathText;
    private final double totalCost;
    private final int hopCount;
    private final String algorithm;
    private final String networkContext;

    public RouteRecord(
            String id,
            String timestamp,
            String source,
            String destination,
            String pathText,
            double totalCost,
            int hopCount,
            String algorithm,
            String networkContext) {

        this.id = id != null ? id : String.valueOf(System.currentTimeMillis());
        this.timestamp = timestamp != null ? timestamp : LocalDateTime.now().format(FORMATTER);
        this.source = source != null ? source : "";
        this.destination = destination != null ? destination : "";
        this.pathText = pathText != null ? pathText : "";
        this.totalCost = totalCost;
        this.hopCount = hopCount;
        this.algorithm = algorithm != null ? algorithm : "Dijkstra";
        this.networkContext = networkContext != null ? networkContext : "Sample Network";
    }

    public static RouteRecord fromRoute(
            String source,
            String destination,
            String pathText,
            double totalCost,
            int hopCount,
            String algorithm,
            String networkContext) {

        return new RouteRecord(
                String.valueOf(System.currentTimeMillis()),
                LocalDateTime.now().format(FORMATTER),
                source,
                destination,
                pathText,
                totalCost,
                hopCount,
                algorithm,
                networkContext
        );
    }

    public String getId() {
        return id;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public String getPathText() {
        return pathText;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public int getHopCount() {
        return hopCount;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public String getNetworkContext() {
        return networkContext;
    }
}
