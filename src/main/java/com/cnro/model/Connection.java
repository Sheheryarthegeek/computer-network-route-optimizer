package com.cnro.model;

import java.util.Objects;

/**
 * Represents a weighted network connection (edge) between two routers.
 */
public class Connection {

    private final Router source;
    private final Router destination;
    private final double weight;

    public Connection(Router source, Router destination, double weight) {
        if (source == null || destination == null) {
            throw new IllegalArgumentException("Source and destination routers cannot be null.");
        }
        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException("Connection weight must be a non-negative finite value.");
        }
        this.source = source;
        this.destination = destination;
        this.weight = weight;
    }

    public Router getSource() {
        return source;
    }

    public Router getDestination() {
        return destination;
    }

    public double getWeight() {
        return weight;
    }

    public Router getOtherRouter(Router router) {
        if (router == null) return null;
        if (router.getId().equals(source.getId())) {
            return destination;
        } else if (router.getId().equals(destination.getId())) {
            return source;
        }
        return null;
    }

    /**
     * Normalized key representing this undirected link between router IDs.
     */
    public String getNormalizedEdgeKey() {
        String idA = source.getId();
        String idB = destination.getId();
        return idA.compareTo(idB) <= 0 ? idA + "::" + idB : idB + "::" + idA;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Connection that)) return false;
        return Double.compare(that.weight, weight) == 0 &&
                source.equals(that.source) &&
                destination.equals(that.destination);
    }

    @Override
    public int hashCode() {
        return Objects.hash(source, destination, weight);
    }

    @Override
    public String toString() {
        return source.getId() + " -> " + destination.getId() + " (Weight: " + weight + ")";
    }
}
