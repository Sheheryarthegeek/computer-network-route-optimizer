package com.cnro.model;

import java.util.Objects;

/**
 * Represents a router or network node in the graph topology.
 */
public class Router {

    private final String id;
    private final String name;
    private final String ipAddress;

    public Router(String id, String name) {
        this(id, name, null);
    }

    public Router(String id, String name, String ipAddress) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Router ID cannot be null or empty.");
        }
        this.id = id.trim();
        this.name = (name == null || name.isBlank()) ? this.id : name.trim();
        this.ipAddress = ipAddress != null ? ipAddress.trim() : "";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Router other)) return false;
        return id.equalsIgnoreCase(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id.toLowerCase());
    }

    @Override
    public String toString() {
        if (name.equalsIgnoreCase(id)) {
            return id;
        }
        return name + " (" + id + ")";
    }
}
