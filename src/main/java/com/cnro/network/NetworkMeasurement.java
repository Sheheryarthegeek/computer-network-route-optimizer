package com.cnro.network;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Encapsulates network measurement data obtained from live traceroute / ping probes.
 */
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

        this.target = target != null ? target : "Unknown";
        this.timestamp = timestamp != null ? timestamp : LocalDateTime.now();
        this.reachable = reachable;
        this.averageLatencyMs = averageLatencyMs;
        this.hops = hops != null ? List.copyOf(hops) : Collections.emptyList();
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

    public int getRespondingHopCount() {
        int count = 0;
        for (Hop h : hops) {
            if (h.hasResponded()) count++;
        }
        return count;
    }

    public int getTimedOutHopCount() {
        return hops.size() - getRespondingHopCount();
    }

    public double getMinLatencyMs() {
        double min = Double.MAX_VALUE;
        for (Hop h : hops) {
            if (h.hasResponded() && h.getLatencyMs() >= 0 && h.getLatencyMs() < min) {
                min = h.getLatencyMs();
            }
        }
        return min == Double.MAX_VALUE ? -1.0 : min;
    }

    public double getMaxLatencyMs() {
        double max = -1.0;
        for (Hop h : hops) {
            if (h.hasResponded() && h.getLatencyMs() > max) {
                max = h.getLatencyMs();
            }
        }
        return max;
    }

    /**
     * Latency jitter: standard deviation of responding hop RTTs.
     */
    public double getJitterMs() {
        List<Double> latencies = new ArrayList<>();
        for (Hop h : hops) {
            if (h.hasResponded() && h.getLatencyMs() >= 0) {
                latencies.add(h.getLatencyMs());
            }
        }
        if (latencies.size() < 2) return 0.0;

        double sum = 0.0;
        for (double v : latencies) sum += v;
        double mean = sum / latencies.size();

        double sqDiffSum = 0.0;
        for (double v : latencies) {
            sqDiffSum += Math.pow(v - mean, 2);
        }
        return Math.sqrt(sqDiffSum / (latencies.size() - 1));
    }

    public double getResponseRatePercent() {
        if (hops.isEmpty()) return 0.0;
        return (double) getRespondingHopCount() / hops.size() * 100.0;
    }

    public NetworkMeasurement withHops(List<Hop> newHops) {
        return new NetworkMeasurement(target, timestamp, reachable, averageLatencyMs, newHops);
    }

    /**
     * Represents a single discovered router hop along the traceroute probe path.
     */
    public static class Hop {
        private final int hopNumber;
        private final String ipAddress;
        private final double latencyMs;
        private final boolean responded;

        public Hop(int hopNumber, String ipAddress, double latencyMs, boolean responded) {
            this.hopNumber = hopNumber;
            this.ipAddress = ipAddress != null ? ipAddress.trim() : "No response";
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

        @Override
        public String toString() {
            return "Hop #" + hopNumber + ": " + ipAddress + " (" +
                    (responded ? String.format("%.2f ms", latencyMs) : "TIMED OUT") + ")";
        }
    }
}
