
package com.cnro.network;

import java.time.LocalDateTime;
import java.util.List;

public class NetworkMeasurement {

    private final String target;
    private final LocalDateTime timestamp;
    private final boolean reachable;
    private final double averageLatencyMs;
    private final List<Hop> hops;

    public NetworkMeasurement(
            String target,
            LocalDateTime timestamp,
            boolean reachable,
            double averageLatencyMs,
            List<Hop> hops) {

        this.target = target;
        this.timestamp = timestamp;
        this.reachable = reachable;
        this.averageLatencyMs = averageLatencyMs;
        this.hops = List.copyOf(hops);
    }

    public String getTarget() {
        return target;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isReachable() {
        return reachable;
    }

    public double getAverageLatencyMs() {
        return averageLatencyMs;
    }

    public List<Hop> getHops() {
        return hops;
    }

    public NetworkMeasurement withHops(List<Hop> newHops) {
        return new NetworkMeasurement(
                target, timestamp, reachable, averageLatencyMs, newHops
        );
    }

    public static class Hop {
        private final int hopNumber;
        private final String ipAddress;
        private final double latencyMs;
        private final boolean responded;

        public Hop(int hopNumber, String ipAddress,
                   double latencyMs, boolean responded) {
            this.hopNumber = hopNumber;
            this.ipAddress = ipAddress;
            this.latencyMs = latencyMs;
            this.responded = responded;
        }

        public int getHopNumber() {
            return hopNumber;
        }

        public String getIpAddress() {
            return ipAddress;
        }

        public double getLatencyMs() {
            return latencyMs;
        }

        public boolean hasResponded() {
            return responded;
        }
    }
}
