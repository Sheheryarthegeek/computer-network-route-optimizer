
package com.cnro;

import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.algorithms.Dijkstra;
import com.cnro.algorithms.RouteResult;

public class DijkstraTest {

    public static void main(String[] args) {

        // Load our sample network.
        NetworkGraph graph = SampleNetwork.createNetwork();

        // Create the Dijkstra algorithm.
        Dijkstra dijkstra = new Dijkstra();

        // Find the shortest route from R2 to R5.
        RouteResult result = dijkstra.findShortestPath(
                graph,
                "R2",
                "R5"
        );

        // Display the result.
        System.out.println("===== DIJKSTRA TEST =====");

        System.out.println("Source: R2");
        System.out.println("Destination: R5");

        System.out.println("Shortest Route: " + result.getPath());

        System.out.println("Total Cost: " + result.getTotalCost());

        System.out.println("Total Hops: " + result.getHopCount());

        System.out.println("=========================");
    }
}
