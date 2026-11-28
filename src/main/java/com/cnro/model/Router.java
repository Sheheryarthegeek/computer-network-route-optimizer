package com.cnro.model;

import com.cnro.network.IpIntelligence;

import java.util.Objects;

/**
 * Represents a router node in the network graph.
 * Supports both simulated graph nodes and live discovered router hops.
 */
public class Router {

    private final String id;
    private final String name;
    private final String ipAddress;
    private final boolean simulated;
    private volatile IpIntelligence intelligence;

    public Router(String id, String name) {
        this(id, name, null, true, null);
    }

    public Router(String id, String name, String ipAddress) {
        this(id, name, ipAddress, true, null);
    }

    public Router(String id, String name, boolean simulated) {
        this(id, name, null, simulated, null);
    }

    public Router(String id, String name, String ipAddress, boolean simulated, IpIntelligence intelligence) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Router ID cannot be null or empty.");
        }
        this.id = id.trim();
        this.name = (name == null || name.isBlank()) ? this.id : name.trim();
        this.ipAddress = ipAddress != null ? ipAddress.trim() : "";
        this.simulated = simulated;
        this.intelligence = intelligence;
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

    public IpIntelligence getIntelligence() {
        return intelligence;
    }

    public void setIntelligence(IpIntelligence intelligence) {
        this.intelligence = intelligence;
    }

    /**
     * User-friendly label for topology rendering and lists.
     */
    public String getDisplayLabel() {
        if (intelligence != null && intelligence.getFriendlyLabel() != null && !intelligence.getFriendlyLabel().isBlank()) {
            return intelligence.getFriendlyLabel();
        }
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
