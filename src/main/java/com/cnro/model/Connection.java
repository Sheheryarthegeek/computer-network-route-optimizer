
package com.cnro.model;

public class Connection {

    private Router source;
    private Router destination;
    private double weight;

    public Connection(Router source, Router destination, double weight) {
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

    @Override
    public String toString() {
        return source.getId() + " -> "
                + destination.getId()
                + " (Weight: " + weight + ")";
    }
}