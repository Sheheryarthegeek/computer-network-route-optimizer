
package com.cnro;

import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.RouteResult;
import com.cnro.graph.DynamicGraphBuilder;
import com.cnro.graph.NetworkGraph;
import com.cnro.network.NetworkMeasurement;
import com.cnro.network.TracerouteMonitor;

import java.util.List;

public class DynamicGraphTest {

    public static void main(String[] args) {

        String target = "1.1.1.1";

        try {
            System.out.println("==================================");
            System.out.println(" CNRO - DYNAMIC NETWORK GRAPH");
            System.out.println("==================================");

            // Collect fresh real traceroute measurements.
            TracerouteMonitor monitor = new TracerouteMonitor();

            List<NetworkMeasurement.Hop> hops = monitor.trace(target);

            // Convert the measurements into a graph.
            DynamicGraphBuilder builder = new DynamicGraphBuilder();

            NetworkGraph graph = builder.build(hops);

            System.out.println("\nTARGET: " + target);
            System.out.println("OBSERVED ROUTERS: "
                    + graph.getRouterCount());
            System.out.println("VALID CONNECTIONS: "
                    + graph.getConnectionCount());

            System.out.println("\n[NETWORK NODES]");

            graph.getRouters().forEach(router ->
                    System.out.println(router.getId() + " -> " + router.getName())
            );

            System.out.println("\n[NETWORK CONNECTIONS]");

            graph.getAllConnections().forEach(connection ->
                    System.out.printf(
                            "%s -> %s | Estimated cost: %.2f ms%n",
                            connection.getSource().getName(),
                            connection.getDestination().getName(),
                            connection.getWeight()
                    )
            );

            // Test routing on the generated graph.
            if (graph.getRouterCount() >= 2
                    && graph.getConnectionCount() > 0) {

                List<NetworkMeasurement.Hop> connectedHops =
                        hops.stream()
                                .filter(h -> h.hasResponded()
                                        && h.getLatencyMs() >= 0)
                                .toList();

                if (connectedHops.size() >= 2) {

                    String sourceId = "IP_" +
                            connectedHops.get(0).getIpAddress()
                                    .replace('.', '_');

                    String destinationId = "IP_" +
                            connectedHops.get(connectedHops.size() - 1)
                                    .getIpAddress().replace('.', '_');

                    if (graph.getRouter(sourceId) != null
                            && graph.getRouter(destinationId) != null
                            && !sourceId.equals(destinationId)) {

                        RouteResult result =
                                new Dijkstra().findShortestPath(
                                        graph, sourceId, destinationId
                                );

                        System.out.println("\n[DIJKSTRA RESULT]");
                        System.out.println(result);
                    }
                }
            } else {
                System.out.println(
                        "\nNot enough valid connections for route calculation."
                );
            }

            System.out.println("\n==================================");
            System.out.println(" DYNAMIC GRAPH TEST COMPLETED");
            System.out.println("==================================");

        } catch (Exception e) {
            System.err.println("Test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
