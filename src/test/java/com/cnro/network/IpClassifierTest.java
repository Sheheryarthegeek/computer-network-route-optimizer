package com.cnro.network;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("IP Address Classification Engine Tests")
class IpClassifierTest {

    @Test
    @DisplayName("RFC 1918 Private IPv4 Addresses are correctly detected")
    void testPrivateIpv4() {
        assertEquals(IpClassification.PRIVATE_IPV4, IpClassifier.classify("192.168.1.1"));
        assertEquals(IpClassification.PRIVATE_IPV4, IpClassifier.classify("192.168.100.254"));
        assertEquals(IpClassification.PRIVATE_IPV4, IpClassifier.classify("10.0.0.1"));
        assertEquals(IpClassification.PRIVATE_IPV4, IpClassifier.classify("10.255.255.254"));
        assertEquals(IpClassification.PRIVATE_IPV4, IpClassifier.classify("172.16.0.1"));
        assertEquals(IpClassification.PRIVATE_IPV4, IpClassifier.classify("172.31.255.255"));

        assertTrue(IpClassifier.classify("192.168.1.1").isPrivateOrInternal());
        assertTrue(IpClassifier.classify("10.0.0.1").isPrivateOrInternal());
    }

    @Test
    @DisplayName("RFC 6598 Carrier-Grade NAT (CGNAT) 100.64.0.0/10 is correctly classified")
    void testCgnat() {
        assertEquals(IpClassification.CGNAT, IpClassifier.classify("100.64.0.1"));
        assertEquals(IpClassification.CGNAT, IpClassifier.classify("100.100.50.25"));
        assertEquals(IpClassification.CGNAT, IpClassifier.classify("100.127.255.254"));

        assertTrue(IpClassifier.classify("100.64.0.1").isPrivateOrInternal());
    }

    @Test
    @DisplayName("RFC 1122 Loopback and RFC 3927 Link-Local are correctly classified")
    void testLoopbackAndLinkLocal() {
        assertEquals(IpClassification.LOOPBACK, IpClassifier.classify("127.0.0.1"));
        assertEquals(IpClassification.LOOPBACK, IpClassifier.classify("127.255.255.255"));
        assertEquals(IpClassification.LINK_LOCAL, IpClassifier.classify("169.254.1.1"));

        assertTrue(IpClassifier.classify("127.0.0.1").isPrivateOrInternal());
        assertTrue(IpClassifier.classify("169.254.1.1").isPrivateOrInternal());
    }

    @Test
    @DisplayName("Public routable IPv4 addresses are identified")
    void testPublicIpv4() {
        assertEquals(IpClassification.PUBLIC_IPV4, IpClassifier.classify("1.1.1.1"));
        assertEquals(IpClassification.PUBLIC_IPV4, IpClassifier.classify("8.8.8.8"));
        assertEquals(IpClassification.PUBLIC_IPV4, IpClassifier.classify("140.82.121.4"));

        assertFalse(IpClassifier.classify("1.1.1.1").isPrivateOrInternal());
        assertFalse(IpClassifier.classify("8.8.8.8").isPrivateOrInternal());
    }

    @Test
    @DisplayName("IPv6 addresses are properly classified")
    void testIpv6() {
        assertEquals(IpClassification.IPV6, IpClassifier.classify("2001:4860:4860::8888"));
        assertEquals(IpClassification.LOOPBACK, IpClassifier.classify("::1"));
    }

    @Test
    @DisplayName("Invalid or null IP strings degrade gracefully")
    void testInvalidIps() {
        assertEquals(IpClassification.UNKNOWN, IpClassifier.classify(null));
        assertEquals(IpClassification.UNKNOWN, IpClassifier.classify(""));
        assertEquals(IpClassification.UNKNOWN, IpClassifier.classify("not.an.ip.address"));
    }
}
