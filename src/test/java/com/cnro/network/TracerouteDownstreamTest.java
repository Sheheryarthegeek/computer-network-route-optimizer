package com.cnro.network;

import com.cnro.graph.DynamicGraphBuilder;
import com.cnro.graph.NetworkGraph;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guards the core live-discovery invariant: a traceroute timeout at one
 * hop must NOT make the hops after it disappear, and no connection may be
 * invented across the gap left by the silent hop.
 */
@DisplayName("Traceroute Timeout & Downstream Hop Preservation Tests")
public class TracerouteDownstreamTest {

    /** Feeds transcript lines through the same parser the live probe uses. */
    private static List<NetworkMeasurement.Hop> parseTranscript(String... lines) {
        List<NetworkMeasurement.Hop> hops = new ArrayList<>();
        for (String line : lines) {
            NetworkMeasurement.Hop hop = TracerouteMonitor.parseTracerouteLine(line);
            if (hop != null) {
                hops.add(hop);
            }
        }
        return hops;
    }

    @Test
    @DisplayName("Windows tracert: hops after a timeout are still parsed, in order")
    public void testWindowsTimeoutPreservesDownstreamHops() {
        List<NetworkMeasurement.Hop> hops = parseTranscript(
                "  1     1 ms     1 ms     1 ms  192.168.1.1",
                "  2     *        *        *     Request timed out.",
                "  3    21 ms    20 ms    22 ms  203.0.113.5",
                "  4    25 ms    24 ms    26 ms  1.1.1.1"
        );

        assertEquals(4, hops.size(), "No hop may be dropped because an earlier hop timed out");

        assertEquals(1, hops.get(0).getHopNumber());
        assertTrue(hops.get(0).hasResponded());

        assertEquals(2, hops.get(1).getHopNumber());
        assertFalse(hops.get(1).hasResponded());
        assertEquals("No response", hops.get(1).getIpAddress());

        assertEquals(3, hops.get(2).getHopNumber());
        assertTrue(hops.get(2).hasResponded());
        assertEquals("203.0.113.5", hops.get(2).getIpAddress());
        assertEquals(21.0, hops.get(2).getLatencyMs(), 0.01);

        assertEquals(4, hops.get(3).getHopNumber());
        assertEquals("1.1.1.1", hops.get(3).getIpAddress());
        assertEquals(25.0, hops.get(3).getLatencyMs(), 0.01);
    }

    @Test
    @DisplayName("Linux traceroute: '* * *' hop is kept and later hops still parse")
    public void testLinuxTimeoutPreservesDownstreamHops() {
        List<NetworkMeasurement.Hop> hops = parseTranscript(
                " 1  192.168.1.1  1.102 ms  0.987 ms  0.954 ms",
                " 2  * * *",
                " 3  203.0.113.5  20.123 ms  19.876 ms  20.001 ms"
        );

        assertEquals(3, hops.size());
        assertTrue(hops.get(0).hasResponded());
        assertFalse(hops.get(1).hasResponded());
        assertTrue(hops.get(2).hasResponded());
        assertEquals("203.0.113.5", hops.get(2).getIpAddress());
        assertEquals(20.0, hops.get(2).getLatencyMs(), 0.01);
    }

    @Test
    @DisplayName("Graph building: no edge across the gap, but the post-gap edge exists")
    public void testGraphPreservesDownstreamWithoutInventingEdges() {
        List<NetworkMeasurement.Hop> hops = List.of(
                new NetworkMeasurement.Hop(1, "192.168.1.1", 1.0, true),
                new NetworkMeasurement.Hop(2, "No response", -1.0, false),
                new NetworkMeasurement.Hop(3, "203.0.113.5", 21.0, true),
                new NetworkMeasurement.Hop(4, "1.1.1.1", 25.0, true)
        );

        NetworkGraph graph = new DynamicGraphBuilder().build(hops);

        // All three responding hops become vertices; the silent hop does not.
        assertEquals(3, graph.getRouterCount());
        assertNotNull(graph.getRouter("H1"));
        assertNotNull(graph.getRouter("H3"));
        assertNotNull(graph.getRouter("H4"));

        // H3<->H4 are strictly consecutive responders: real sequential edge.
        assertTrue(graph.hasConnection("H3", "H4"));
        // H1<->H3 are NOT consecutive (hop 2 is silent): no invented edge.
        assertFalse(graph.hasConnection("H1", "H3"));
        assertEquals(1, graph.getConnectionCount());
    }

    @Test
    @DisplayName("Consecutive timeouts at the end keep every earlier responding hop")
    public void testTrailingTimeouts() {
        List<NetworkMeasurement.Hop> hops = parseTranscript(
                "  1     1 ms     1 ms     1 ms  192.168.1.1",
                "  2     9 ms    10 ms    11 ms  10.0.0.1",
                "  3     *        *        *     Request timed out.",
                "  4     *        *        *     Request timed out."
        );

        assertEquals(4, hops.size());
        NetworkMeasurement m = new NetworkMeasurement("1.1.1.1",
                java.time.LocalDateTime.now(), true, 5.5, hops);
        assertEquals(2, m.getRespondingHopCount());
        assertEquals(2, m.getTimedOutHopCount());
        assertEquals(50.0, m.getResponseRatePercent(), 0.01);
    }
}
