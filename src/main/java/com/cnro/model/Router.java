package com.cnro.model;

import java.util.Objects;

/**
 * Represents a router node in the simulated network graph.
 */
public class Router {

    private final String id;
    private final String name;
    private final String ipAddress;
    private final boolean simulated;

    public Router(String id, String name) {
        this(id, name, null, true);
    }

    public Router(String id, String name, String ipAddress) {
        this(id, name, ipAddress, true);
    }

    public Router(String id, String name, boolean simulated) {
        this(id, name, null, simulated);
    }

    public Router(String id, String name, String ipAddress, boolean simulated) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Router ID cannot be null or empty.");
        }
        this.id = id.trim();
        this.name = (name == null || name.isBlank()) ? this.id : name.trim();
        this.ipAddress = ipAddress != null ? ipAddress.trim() : "";
        this.simulated = simulated;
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

    public boolean isSimulated() {
        return simulated;
    }

    /**
     * User-friendly label for topology rendering and lists.
     */
    public String getDisplayLabel() {
        return name;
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
