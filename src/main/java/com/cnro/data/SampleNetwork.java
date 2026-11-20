
package com.cnro.data;

import com.cnro.graph.NetworkGraph;
import com.cnro.model.Router;

public class SampleNetwork {

    public static NetworkGraph createNetwork() {

        NetworkGraph graph = new NetworkGraph();

        // Create five routers
        graph.addRouter(new Router("R1", "Router 1"));
        graph.addRouter(new Router("R2", "Router 2"));
        graph.addRouter(new Router("R3", "Router 3"));
        graph.addRouter(new Router("R4", "Router 4"));
        graph.addRouter(new Router("R5", "Router 5"));

        // Add seven weighted connections
        graph.addConnection("R1", "R2", 10);
        graph.addConnection("R2", "R3", 5);
        graph.addConnection("R3", "R5", 8);
        graph.addConnection("R5", "R4", 7);
        graph.addConnection("R4", "R1", 15);
        graph.addConnection("R1", "R5", 12);
        graph.addConnection("R2", "R4", 10);

        return graph;
    }
}
