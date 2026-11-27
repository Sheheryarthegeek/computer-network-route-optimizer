package com.cnro.network;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TracerouteMonitor & NetworkMeasurement Tests")
public class TracerouteMonitorTest {

    @Test
    @DisplayName("Target validation accepts valid IPv4 addresses and standard hostnames")
    public void testValidTargets() {
        assertDoesNotThrow(() -> TracerouteMonitor.validateTarget("1.1.1.1"));
        assertDoesNotThrow(() -> TracerouteMonitor.validateTarget("8.8.8.8"));
        assertDoesNotThrow(() -> TracerouteMonitor.validateTarget("cloudflare.com"));
        assertDoesNotThrow(() -> TracerouteMonitor.validateTarget("salimhabib.edu.pk"));
        assertDoesNotThrow(() -> TracerouteMonitor.validateTarget("localhost"));
    }

    @Test
    @DisplayName("Target validation rejects empty strings and malicious/injection strings")
    public void testInvalidTargetsThrow() {
        assertThrows(IllegalArgumentException.class, () -> TracerouteMonitor.validateTarget(null));
        assertThrows(IllegalArgumentException.class, () -> TracerouteMonitor.validateTarget(""));
        assertThrows(IllegalArgumentException.class, () -> TracerouteMonitor.validateTarget("   "));
        assertThrows(IllegalArgumentException.class, () -> TracerouteMonitor.validateTarget("1.1.1.1; rm -rf /"));
        assertThrows(IllegalArgumentException.class, () -> TracerouteMonitor.validateTarget("1.1.1.1 | calc"));
        assertThrows(IllegalArgumentException.class, () -> TracerouteMonitor.validateTarget("invalid domain with spaces.com"));
    }

    @Test
    @DisplayName("Parsing Windows tracert line with '<1 ms' values computes sub-millisecond average")
    public void testParseSubMillisecondHop() {
        String line = "  1    <1 ms    <1 ms    <1 ms  192.168.1.1";
        NetworkMeasurement.Hop hop = TracerouteMonitor.parseTracerouteLine(line);

        assertNotNull(hop);
        assertEquals(1, hop.getHopNumber());
        assertEquals("192.168.1.1", hop.getIpAddress());
        assertTrue(hop.hasResponded());
        assertEquals(0.5, hop.getLatencyMs(), 0.01);
    }

    @Test
    @DisplayName("Parsing standard multi-probe tracert line averages latencies accurately")
    public void testParseStandardHop() {
        String line = "  2    10 ms    12 ms    14 ms  10.20.30.40";
        NetworkMeasurement.Hop hop = TracerouteMonitor.parseTracerouteLine(line);

        assertNotNull(hop);
        assertEquals(2, hop.getHopNumber());
        assertEquals("10.20.30.40", hop.getIpAddress());
        assertTrue(hop.hasResponded());
        assertEquals(12.0, hop.getLatencyMs(), 0.01);
    }

    @Test
    @DisplayName("Parsing timed-out tracert line returns responded=false and 'No response'")
    public void testParseTimedOutHop() {
        String line = "  3     *        *        *     Request timed out.";
        NetworkMeasurement.Hop hop = TracerouteMonitor.parseTracerouteLine(line);

        assertNotNull(hop);
        assertEquals(3, hop.getHopNumber());
        assertFalse(hop.hasResponded());
        assertEquals("No response", hop.getIpAddress());
        assertEquals(-1.0, hop.getLatencyMs(), 0.01);
    }

    @Test
    @DisplayName("NetworkMeasurement calculates min, max, jitter, and response rates accurately")
    public void testNetworkMeasurementAnalytics() {
        List<NetworkMeasurement.Hop> hops = List.of(
                new NetworkMeasurement.Hop(1, "192.168.1.1", 2.0, true),
                new NetworkMeasurement.Hop(2, "No response", -1.0, false),
                new NetworkMeasurement.Hop(3, "10.0.0.1", 10.0, true),
                new NetworkMeasurement.Hop(4, "172.16.0.1", 18.0, true)
        );

        NetworkMeasurement m = new NetworkMeasurement("1.1.1.1", LocalDateTime.now(), true, 10.0, hops);

        assertEquals(4, m.getHops().size());
        assertEquals(3, m.getRespondingHopCount());
        assertEquals(1, m.getTimedOutHopCount());
        assertEquals(75.0, m.getResponseRatePercent(), 0.01);
        assertEquals(2.0, m.getMinLatencyMs(), 0.01);
        assertEquals(18.0, m.getMaxLatencyMs(), 0.01);
        assertTrue(m.getJitterMs() > 0.0);
    }
}
