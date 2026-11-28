package com.cnro.network;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PingMonitor Output Parsing Tests (Windows & Unix dialects)")
public class PingMonitorTest {

    private static final String WINDOWS_OK = """
            Pinging 1.1.1.1 with 32 bytes of data:
            Reply from 1.1.1.1: bytes=32 time=12ms TTL=58
            Reply from 1.1.1.1: bytes=32 time=14ms TTL=58
            Reply from 1.1.1.1: bytes=32 time=13ms TTL=58
            Reply from 1.1.1.1: bytes=32 time=13ms TTL=58

            Ping statistics for 1.1.1.1:
                Packets: Sent = 4, Received = 4, Lost = 0 (0% loss),
            Approximate round trip times in milli-seconds:
                Minimum = 12ms, Maximum = 14ms, Average = 13ms
            """;

    private static final String LINUX_OK = """
            PING 1.1.1.1 (1.1.1.1) 56(84) bytes of data.
            64 bytes from 1.1.1.1: icmp_seq=1 ttl=58 time=12.1 ms
            64 bytes from 1.1.1.1: icmp_seq=2 ttl=58 time=14.3 ms
            64 bytes from 1.1.1.1: icmp_seq=3 ttl=58 time=13.2 ms
            64 bytes from 1.1.1.1: icmp_seq=4 ttl=58 time=13.2 ms

            --- 1.1.1.1 ping statistics ---
            4 packets transmitted, 4 received, 0% packet loss, time 3004ms
            rtt min/avg/max/mdev = 12.100/13.200/14.300/0.500 ms
            """;

    @Test
    @DisplayName("Windows ping output: received count and stated average are parsed")
    public void testWindowsOutput() {
        PingMonitor.PingStats stats = PingMonitor.parsePingOutput(WINDOWS_OK);
        assertEquals(4, stats.received());
        assertEquals(13.0, stats.averageLatencyMs(), 0.001);
        assertTrue(stats.reachable());
    }

    @Test
    @DisplayName("Linux ping output: received count and rtt average are parsed")
    public void testLinuxOutput() {
        PingMonitor.PingStats stats = PingMonitor.parsePingOutput(LINUX_OK);
        assertEquals(4, stats.received());
        assertEquals(13.2, stats.averageLatencyMs(), 0.001);
        assertTrue(stats.reachable());
    }

    @Test
    @DisplayName("All requests timed out (Windows): unreachable, no latency invented")
    public void testWindowsAllTimeout() {
        String out = """
                Pinging 10.255.255.1 with 32 bytes of data:
                Request timed out.
                Request timed out.
                Request timed out.
                Request timed out.

                Ping statistics for 10.255.255.1:
                    Packets: Sent = 4, Received = 0, Lost = 4 (100% loss),
                """;
        PingMonitor.PingStats stats = PingMonitor.parsePingOutput(out);
        assertEquals(0, stats.received());
        assertEquals(-1.0, stats.averageLatencyMs(), 0.001);
        assertFalse(stats.reachable());
    }

    @Test
    @DisplayName("All requests timed out (Linux): unreachable, no latency invented")
    public void testLinuxAllTimeout() {
        String out = """
                PING 10.255.255.1 (10.255.255.1) 56(84) bytes of data.

                --- 10.255.255.1 ping statistics ---
                4 packets transmitted, 0 received, 100% packet loss, time 3023ms
                """;
        PingMonitor.PingStats stats = PingMonitor.parsePingOutput(out);
        assertEquals(0, stats.received());
        assertEquals(-1.0, stats.averageLatencyMs(), 0.001);
        assertFalse(stats.reachable());
    }

    @Test
    @DisplayName("Partial output without statistics falls back to per-reply times")
    public void testReplyFallback() {
        String out = """
                Reply from 8.8.8.8: bytes=32 time=10ms TTL=117
                Reply from 8.8.8.8: bytes=32 time=20ms TTL=117
                """;
        PingMonitor.PingStats stats = PingMonitor.parsePingOutput(out);
        assertEquals(2, stats.received());
        assertEquals(15.0, stats.averageLatencyMs(), 0.001);
    }

    @Test
    @DisplayName("Empty or null output is unreachable with no latency")
    public void testEmptyOutput() {
        assertEquals(0, PingMonitor.parsePingOutput("").received());
        assertEquals(-1.0, PingMonitor.parsePingOutput(null).averageLatencyMs(), 0.001);
    }

    @Test
    @DisplayName("Targets that look like ping flags are rejected before execution")
    public void testFlagLikeTargetRejected() {
        PingMonitor monitor = new PingMonitor();
        assertThrows(IllegalArgumentException.class, () -> monitor.measure("-f"));
        assertThrows(IllegalArgumentException.class, () -> monitor.measure("   "));
        assertThrows(IllegalArgumentException.class, () -> monitor.measure(null));
    }
}
