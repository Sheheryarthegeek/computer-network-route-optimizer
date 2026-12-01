package com.cnro.service;

import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.RouteRecord;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service to export route records to CSV and generate audit reports.
 */
public class ExportService {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Exports a list of RouteRecords to a designated CSV file.
     */
    public void exportRoutesToCsv(List<RouteRecord> records, File targetFile) throws IOException {
        if (targetFile == null) {
            throw new IllegalArgumentException("Target file cannot be null.");
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile, StandardCharsets.UTF_8))) {
            writer.write("ID,Timestamp,Source,Destination,Path,TotalCost,Hops,Algorithm,NetworkContext");
            writer.newLine();

            if (records != null) {
                for (RouteRecord r : records) {
                    writer.write(String.format("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%.2f,%d,\"%s\",\"%s\"",
                            escapeCsv(r.getId()),
                            escapeCsv(r.getTimestamp()),
                            escapeCsv(r.getSource()),
                            escapeCsv(r.getDestination()),
                            escapeCsv(r.getPathText()),
                            r.getTotalCost(),
                            r.getHopCount(),
                            escapeCsv(r.getAlgorithm()),
                            escapeCsv(r.getNetworkContext())
                    ));
                    writer.newLine();
                }
            }
        }
    }

    /**
     * Generates a formal Network Audit & Optimization Report in structured text format.
     */
    public String generateNetworkAuditReport(
            NetworkGraph graph,
            RouteResult selectedRoute) {

        StringBuilder sb = new StringBuilder();
        sb.append("=================================================================\n");
        sb.append("      COMPUTER NETWORK ROUTE OPTIMIZER (CNRO) - AUDIT REPORT     \n");
        sb.append("=================================================================\n");
        sb.append("Generated On: ").append(LocalDateTime.now().format(TIMESTAMP_FORMAT)).append("\n");
        sb.append("Institution : Salim Habib University | BS Computer Science\n");
        sb.append("Course      : Data Structures and Algorithms (DSA)\n");
        sb.append("-----------------------------------------------------------------\n\n");

        sb.append("1. GRAPH TOPOLOGY METRICS\n");
        sb.append("   - Total Router Nodes       : ").append(graph.getRouterCount()).append("\n");
        sb.append("   - Total Physical Links     : ").append(graph.getConnectionCount()).append("\n");
        sb.append("   - Graph Density            : ").append(String.format("%.4f", graph.getDensity())).append("\n");
        sb.append("   - Average Node Degree      : ").append(String.format("%.2f", graph.getAverageDegree())).append("\n\n");

        sb.append("2. LINK CONNECTIONS AND WEIGHTS\n");
        for (Connection c : graph.getAllConnections()) {
            sb.append(String.format("   - %-6s <---> %-6s | Weight/Latency: %.2f ms\n",
                    c.getSource().getId(), c.getDestination().getId(), c.getWeight()));
        }
        sb.append("\n");

        sb.append("3. SHORTEST-PATH OPTIMIZATION ANALYSIS\n");
        if (selectedRoute != null && selectedRoute.isRouteFound()) {
            sb.append("   - Algorithm                : ").append(selectedRoute.getAlgorithm()).append("\n");
            sb.append("   - Optimal Path             : ").append(selectedRoute.getPathString()).append("\n");
            sb.append("   - Total Accumulated Cost   : ").append(String.format("%.2f", selectedRoute.getTotalCost())).append("\n");
            sb.append("   - Total Hop Count          : ").append(selectedRoute.getHopCount()).append("\n");
        } else {
            sb.append("   - No active route calculation selected.\n");
        }
        sb.append("\n");

        sb.append("=================================================================\n");
        sb.append("                   END OF CNRO AUDIT REPORT                      \n");
        sb.append("=================================================================\n");

        return sb.toString();
    }

    private String escapeCsv(String val) {
        if (val == null) return "";
        return val.replace("\"", "\"\"");
    }
}
