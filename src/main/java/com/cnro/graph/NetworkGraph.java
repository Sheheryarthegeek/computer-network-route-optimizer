package com.cnro.graph;

import com.cnro.model.Connection;
import com.cnro.model.Router;

import java.util.*;

/**
 * Weighted, undirected network graph representation using adjacency lists.
 * Models routers as vertices and network connections as weighted edges.
 */
public class NetworkGraph {

    // Unique router ID -> Router node
    private final Map<String, Router> routers;

    // Router ID -> List of outgoing connections from that router
    private final Map<String, List<Connection>> adjacencyList;

    // Unique physical undirected connections
    private final List<Connection> allConnections;

    public NetworkGraph() {
        this.routers = new LinkedHashMap<>();
        this.adjacencyList = new LinkedHashMap<>();
        this.allConnections = new ArrayList<>();
    }

    /**
     * Adds a router to the network.
     *
     * @param router The router to add.
     * @throws IllegalArgumentException if router is null, ID is empty, or ID already exists.
     */
    public void addRouter(Router router) {
        if (router == null) {
            throw new IllegalArgumentException("Router cannot be null.");
        }

        String id = router.getId();
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Router ID cannot be empty.");
        }

        if (routers.containsKey(id)) {
            throw new IllegalArgumentException("Router already exists: " + id);
        }

        routers.put(id, router);
        adjacencyList.put(id, new ArrayList<>());
    }

    /**
     * Adds an undirected weighted connection between two existing routers.
     * If a connection already exists between them, updates the edge weight.
     *
     * @param sourceId      Identifier of first router.
     * @param destinationId Identifier of second router.
     * @param weight        Estimated cost / latency of the connection.
     */
    public void addConnection(String sourceId, String destinationId, double weight) {
        if (sourceId == null || destinationId == null) {
            throw new IllegalArgumentException("Router IDs cannot be null.");
        }

        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException("Connection weight must be finite and non-negative.");
        }

        if (!routers.containsKey(sourceId) || !routers.containsKey(destinationId)) {
            throw new IllegalArgumentException(
                    "Both routers must exist in the graph before connecting them: " + sourceId + " <-> " + destinationId
            );
        }

        if (sourceId.equals(destinationId)) {
            throw new IllegalArgumentException("A router cannot connect to itself (" + sourceId + ").");
        }

        // If connection already exists, remove previous connection first to prevent duplicates
        if (hasConnection(sourceId, destinationId)) {
            removeConnection(sourceId, destinationId);
        }

        Router source = routers.get(sourceId);
        Router destination = routers.get(destinationId);

        Connection forward = new Connection(source, destination, weight);
        Connection reverse = new Connection(destination, source, weight);

        allConnections.add(forward);
        adjacencyList.get(sourceId).add(forward);
        adjacencyList.get(destinationId).add(reverse);
    }

    /**
     * Checks if a connection exists between two routers.
     */
    public boolean hasRouter(String routerId) {
        return routers.containsKey(routerId);
    }

    public int getDegree(String routerId) {
        List<Connection> conns = adjacencyList.get(routerId);
        return conns != null ? conns.size() : 0;
    }

    public boolean hasConnection(String routerA, String routerB) {
        if (!routers.containsKey(routerA) || !routers.containsKey(routerB)) {
            return false;
        }
        for (Connection c : adjacencyList.get(routerA)) {
            if (c.getDestination().getId().equals(routerB)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Removes an undirected connection between two routers if present.
     */
    public boolean removeConnection(String routerA, String routerB) {
        if (!hasConnection(routerA, routerB)) {
            return false;
        }

        adjacencyList.get(routerA).removeIf(c -> c.getDestination().getId().equals(routerB));
        adjacencyList.get(routerB).removeIf(c -> c.getDestination().getId().equals(routerA));

        allConnections.removeIf(c ->
                (c.getSource().getId().equals(routerA) && c.getDestination().getId().equals(routerB)) ||
                (c.getSource().getId().equals(routerB) && c.getDestination().getId().equals(routerA))
        );
        return true;
    }

    /**
     * Removes a router and all its associated connections.
     */
    public boolean removeRouter(String routerId) {
        if (!routers.containsKey(routerId)) {
            return false;
        }

        // Remove connections to this router in neighbors
        List<Connection> incident = new ArrayList<>(adjacencyList.get(routerId));
        for (Connection conn : incident) {
            String neighborId = conn.getDestination().getId();
            if (adjacencyList.containsKey(neighborId)) {
                adjacencyList.get(neighborId).removeIf(c -> c.getDestination().getId().equals(routerId));
            }
        }

        allConnections.removeIf(c ->
                c.getSource().getId().equals(routerId) || c.getDestination().getId().equals(routerId)
        );

        adjacencyList.remove(routerId);
        routers.remove(routerId);
        return true;
    }

    /**
     * Retrieves a router by its ID.
     */
    public Router getRouter(String id) {
        return routers.get(id);
    }

    /**
     * Retrieves all routers in the graph.
     */
    public Collection<Router> getRouters() {
        return Collections.unmodifiableCollection(routers.values());
    }

    /**
     * Retrieves all outgoing connections from a specific router.
     */
    public List<Connection> getConnectionsFrom(String routerId) {
        if (!adjacencyList.containsKey(routerId)) {
            throw new IllegalArgumentException("Router not found: " + routerId);
        }
        return Collections.unmodifiableList(adjacencyList.get(routerId));
    }

    /**
     * Retrieves all unique physical connections.
     */
    public List<Connection> getAllConnections() {
        return Collections.unmodifiableList(allConnections);
    }

    public int getRouterCount() {
        return routers.size();
    }

    public int getConnectionCount() {
        return allConnections.size();
    }

    /**
     * Clears all routers and connections from the graph.
     */
    public void clear() {
        routers.clear();
        adjacencyList.clear();
        allConnections.clear();
    }

    /**
     * Calculates the graph density for undirected graphs: 2 * |E| / (|V| * (|V| - 1)).
     */
    public double getDensity() {
        int v = routers.size();
        if (v < 2) return 0.0;
        int e = allConnections.size();
        return (2.0 * e) / (v * (v - 1));
    }

    /**
     * Computes the average node degree across the network.
     */
    public double getAverageDegree() {
        if (routers.isEmpty()) return 0.0;
        return (2.0 * allConnections.size()) / routers.size();
    }

    /**
     * Deep-copies the current graph topology.
     */
    public NetworkGraph copy() {
        NetworkGraph clone = new NetworkGraph();
        for (Router r : routers.values()) {
            clone.addRouter(new Router(r.getId(), r.getName(), r.getIpAddress()));
        }
        for (Connection c : allConnections) {
            clone.addConnection(c.getSource().getId(), c.getDestination().getId(), c.getWeight());
        }
        return clone;
    }
}
