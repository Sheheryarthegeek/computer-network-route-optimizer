package com.cnro.network;

import java.net.InetAddress;

/**
 * Offline, high-performance IP address classifier based on IETF RFC specifications.
 */
public class IpClassifier {

    /**
     * Classifies an IP address string into its standard networking category.
     *
     * @param ipString The IPv4 or IPv6 address string.
     * @return Identified IpClassification.
     */
    public static IpClassification classify(String ipString) {
        if (ipString == null || ipString.isBlank() || ipString.equalsIgnoreCase("No response") || ipString.equalsIgnoreCase("Unknown")) {
            return IpClassification.UNKNOWN;
        }

        String ip = ipString.trim();

        // Check for IPv6
        if (ip.contains(":")) {
            if (ip.equals("::1") || ip.startsWith("0:0:0:0:0:0:0:1")) {
                return IpClassification.LOOPBACK;
            }
            if (ip.toLowerCase().startsWith("fe80:")) {
                return IpClassification.LINK_LOCAL;
            }
            return IpClassification.IPV6;
        }

        // Parse IPv4 octets
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return IpClassification.UNKNOWN;
        }

        int[] octets = new int[4];
        for (int i = 0; i < 4; i++) {
            try {
                int val = Integer.parseInt(parts[i]);
                if (val < 0 || val > 255) return IpClassification.UNKNOWN;
                octets[i] = val;
            } catch (NumberFormatException e) {
                return IpClassification.UNKNOWN;
            }
        }

        int o1 = octets[0];
        int o2 = octets[1];

        // 1. Loopback (127.0.0.0/8)
        if (o1 == 127) {
            return IpClassification.LOOPBACK;
        }

        // 2. Link-Local (169.254.0.0/16)
        if (o1 == 169 && o2 == 254) {
            return IpClassification.LINK_LOCAL;
        }

        // 3. RFC 1918 Private IPv4:
        //    - 10.0.0.0/8
        //    - 172.16.0.0/12 (172.16.0.0 - 172.31.255.255)
        //    - 192.168.0.0/16
        if (o1 == 10) {
            return IpClassification.PRIVATE_IPV4;
        }
        if (o1 == 172 && (o2 >= 16 && o2 <= 31)) {
            return IpClassification.PRIVATE_IPV4;
        }
        if (o1 == 192 && o2 == 168) {
            return IpClassification.PRIVATE_IPV4;
        }

        // 4. Carrier-Grade NAT (RFC 6598: 100.64.0.0/10 => 100.64.0.0 - 100.127.255.255)
        if (o1 == 100 && (o2 >= 64 && o2 <= 127)) {
            return IpClassification.CGNAT;
        }

        // 5. Default Public Routable IPv4
        return IpClassification.PUBLIC_IPV4;
    }
}
