package com.cnro.network;

/**
 * Standard classification categories for IP addresses encountered during network discovery.
 */
public enum IpClassification {
    PRIVATE_IPV4("Private IPv4 (RFC 1918)"),
    CGNAT("Carrier-Grade NAT (RFC 6598)"),
    LOOPBACK("Loopback Address (RFC 1122)"),
    LINK_LOCAL("Link-Local Address (RFC 3927)"),
    PUBLIC_IPV4("Public Internet IPv4"),
    IPV6("IPv6 Address"),
    UNKNOWN("Unknown / Unresolved");

    private final String description;

    IpClassification(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public String getDisplayName() {
        return description;
    }

    /**
     * Determines whether the IP is non-routable on the public internet (LAN / Private).
     */
    public boolean isPrivateOrInternal() {
        return this == PRIVATE_IPV4 || this == CGNAT || this == LOOPBACK || this == LINK_LOCAL;
    }

    @Override
    public String toString() {
        return description;
    }
}
