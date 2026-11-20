
package com.cnro.graph;

import com.cnro.model.Router;
import com.cnro.model.Connection;

import java.util.*;

public class NetworkGraph {

    // Stores all routers using their unique IDs.
    private Map<String, Router> routers;

    // Stores the connections belonging to each router.
    private Map<String, List<Connection>> adjacencyList;

    // Stores each physical connection only once.
    private List<Connection> allConnections;

    // Constructor
    public NetworkGraph() {
        routers = new LinkedHashMap<>();
        adjacencyList = new LinkedHashMap<>();
        allConnections = new ArrayList<>();
    }

    // Add a router to the network.
    public void addRouter(Router router) {

        if (router == null) {
            throw new IllegalArgumentException(
                "Router cannot be null."
            );
        }

        String id = router.getId();

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                "Router ID cannot be empty."
            );
        }

        if (routers.containsKey(id)) {
            throw new IllegalArgumentException(
                "Router already exists: " + id
            );
        }

        routers.put(id, router);
        adjacencyList.put(id, new ArrayList<>());
    }

    // Add an undirected weighted connection.
    public void addConnection(
            String sourceId,
            String destinationId,
            double weight) {

        if (sourceId == null || destinationId == null) {
            throw new IllegalArgumentException(
                "Router IDs cannot be null."
            );
        }

        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException(
                "Connection weight must be finite and non-negative."
            );
        }

        if (!routers.containsKey(sourceId) ||
            !routers.containsKey(destinationId)) {

            throw new IllegalArgumentException(
                "Both routers must exist before connecting them."
            );
        }

        if (sourceId.equals(destinationId)) {
            throw new IllegalArgumentException(
                "A router cannot connect to itself."
            );
        }

        Router source = routers.get(sourceId);
        Router destination = routers.get(destinationId);

        // Store one physical connection.
        Connection connection =
                new Connection(source, destination, weight);

        allConnections.add(connection);

        // Add the connection in both directions.
        adjacencyList.get(sourceId).add(connection);

        adjacencyList.get(destinationId).add(
                new Connection(destination, source, weight)
        );
    }

    // Get a router using its ID.
    public Router getRouter(String id) {
        return routers.get(id);
    }

    // Get all routers.
    public Collection<Router> getRouters() {
        return Collections.unmodifiableCollection(
                routers.values()
        );
    }

    // Get connections from a particular router.
    public List<Connection> getConnectionsFrom(String routerId) {

        if (!adjacencyList.containsKey(routerId)) {
            throw new IllegalArgumentException(
                "Router not found: " + routerId
            );
        }

        return Collections.unmodifiableList(
                adjacencyList.get(routerId)
        );
    }

    // Get all physical connections.
    public List<Connection> getAllConnections() {
        return Collections.unmodifiableList(allConnections);
    }

    // Get the total number of routers.
    public int getRouterCount() {
        return routers.size();
    }

    // Get the total number of physical connections.
    public int getConnectionCount() {
        return allConnections.size();
    }
}
