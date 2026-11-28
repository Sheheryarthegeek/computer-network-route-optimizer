package com.cnro.network;

import java.util.Objects;

/**
 * Immutable value object holding intelligence, classification, hostname,
 * and autonomous system data for a network node.
 */
public class IpIntelligence {

    public enum ResolutionStatus {
        RESOLVED("Resolved via Reverse DNS PTR"),
        PENDING("Resolution in progress..."),
        UNRESOLVED("No PTR record available"),
        PRIVATE_NETWORK("Private / LAN (Lookup suppressed)"),
        TIMED_OUT("Lookup timed out");

        private final String description;

        ResolutionStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    private final String ipAddress;
    private final IpClassification classification;
    private final String resolvedHostname;
    private final ResolutionStatus resolutionStatus;
    private final String organization;
    private final String asn;
    private final String friendlyLabel;
    private final String dataSource;

    public IpIntelligence(
            String ipAddress,
            IpClassification classification,
            String resolvedHostname,
            ResolutionStatus resolutionStatus,
            String organization,
            String asn,
            String friendlyLabel,
            String dataSource) {

        this.ipAddress = ipAddress != null ? ipAddress.trim() : "Unknown";
        this.classification = classification != null ? classification : IpClassification.UNKNOWN;
        this.resolvedHostname = resolvedHostname != null ? resolvedHostname.trim() : "";
        this.resolutionStatus = resolutionStatus != null ? resolutionStatus : ResolutionStatus.UNRESOLVED;
        this.organization = (organization != null && !organization.isBlank()) ? organization.trim() : "Unknown Organization";
        this.asn = asn != null ? asn.trim() : "";
        this.friendlyLabel = (friendlyLabel != null && !friendlyLabel.isBlank()) ? friendlyLabel.trim() : this.ipAddress;
        this.dataSource = dataSource != null ? dataSource.trim() : "Local Classifier";
    }

    public static IpIntelligence createDefault(String ip, int hopNumber) {
        IpClassification classification = IpClassifier.classify(ip);
        String label = "Hop " + hopNumber;
        String org = "Unknown";
        ResolutionStatus status = ResolutionStatus.PENDING;

        if (classification.isPrivateOrInternal()) {
            status = ResolutionStatus.PRIVATE_NETWORK;
            if (classification == IpClassification.PRIVATE_IPV4) {
                if (hopNumber == 1) {
                    label = "Default Gateway (Hop 1)";
                    org = "Local Router / LAN Gateway";
                } else {
                    label = "Internal Router (Hop " + hopNumber + ")";
                    org = "Private Network (RFC 1918)";
                }
            } else if (classification == IpClassification.CGNAT) {
                label = "ISP Core / CGNAT (Hop " + hopNumber + ")";
                org = "Carrier-Grade NAT (RFC 6598)";
            } else if (classification == IpClassification.LOOPBACK) {
                label = "Host Loopback";
                org = "Local Device Loopback";
            }
        }

        return new IpIntelligence(
                ip,
                classification,
                "",
                status,
                org,
                "",
                label,
                "Subnet Classifier"
        );
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public IpClassification getClassification() {
        return classification;
    }

    public String getResolvedHostname() {
        return resolvedHostname;
    }

    public ResolutionStatus getResolutionStatus() {
        return resolutionStatus;
    }

    public String getOrganization() {
        return organization;
    }

    public String getAsn() {
        return asn;
    }

    public String getFriendlyLabel() {
        return friendlyLabel;
    }

    public String getDataSource() {
        return dataSource;
    }

    public boolean hasHostname() {
        return !resolvedHostname.isEmpty() && !resolvedHostname.equalsIgnoreCase(ipAddress);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IpIntelligence that)) return false;
        return Objects.equals(ipAddress, that.ipAddress);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ipAddress);
    }

    @Override
    public String toString() {
        return friendlyLabel + " (" + ipAddress + ") [" + classification + "]";
    }
}
