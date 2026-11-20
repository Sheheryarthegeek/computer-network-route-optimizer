
package com.cnro;

import com.cnro.algorithms.AlternativeRoutes;
import com.cnro.algorithms.RouteResult;
import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;

import java.util.List;

public class AlternativeRoutesTest {

    public static void main(String[] args) {

        // Load our sample network.
        NetworkGraph graph = SampleNetwork.createNetwork();

        // Create the alternative route algorithm.
        AlternativeRoutes algorithm = new AlternativeRoutes();

        // Find the three best routes from R1 to R5.
        List<RouteResult> routes =
                algorithm.findKShortestPaths(
                        graph,
                        "R1",
                        "R5",
                        3
                );

        System.out.println("==================================");
        System.out.println("   ALTERNATIVE ROUTE COMPARISON");
        System.out.println("==================================");

        if (routes.isEmpty()) {
            System.out.println("No routes available.");
            return;
        }

        for (int i = 0; i < routes.size(); i++) {

            RouteResult route = routes.get(i);

            System.out.println("\nRoute " + (i + 1));

            System.out.print("Path: ");

            for (int j = 0; j < route.getPath().size(); j++) {

                Router router = route.getPath().get(j);

                System.out.print(router.getId());

                if (j < route.getPath().size() - 1) {
                    System.out.print(" -> ");
                }
            }

            System.out.println();
            System.out.println("Total Cost: " + route.getTotalCost());
            System.out.println("Hops: " + route.getHopCount());
        }

        System.out.println("\n==================================");
    }
}
