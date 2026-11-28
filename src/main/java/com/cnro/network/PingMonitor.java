
package com.cnro.network;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Executes ICMP ping probes against a target and reports reachability and
 * average round-trip latency.
 * <p>
 * Platform aware: Windows {@code ping} uses {@code -n/-w} and prints
 * "Received = n" / "Average = nms", while Linux/macOS {@code ping} uses
 * {@code -c/-W} and prints "n received" plus an
 * "rtt min/avg/max/mdev = a/b/c/d ms" summary. Both output dialects are
 * parsed; parsing is separated into {@link #parsePingOutput(String)} so it
 * can be unit-tested without sending real packets.
 */
public class PingMonitor {

    /** Default number of echo requests per measurement. */
    public static final int DEFAULT_PING_COUNT = 4;

    /** Per-reply timeout handed to the OS ping binary, in milliseconds. */
    private static final int REPLY_TIMEOUT_MS = 1500;

    private static final Pattern WINDOWS_RECEIVED =
            Pattern.compile("Received\\s*=\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern WINDOWS_AVERAGE =
            Pattern.compile("Average\\s*=\\s*(\\d+(?:\\.\\d+)?)\\s*ms", Pattern.CASE_INSENSITIVE);
    private static final Pattern UNIX_RECEIVED =
            Pattern.compile("(\\d+)\\s+(?:packets\\s+)?received", Pattern.CASE_INSENSITIVE);
    private static final Pattern UNIX_RTT =
            Pattern.compile("(?:rtt|round-trip)\\s+min/avg/max(?:/mdev)?\\s*=\\s*"
                    + "\\d+(?:\\.\\d+)?/(\\d+(?:\\.\\d+)?)/", Pattern.CASE_INSENSITIVE);
    private static final Pattern REPLY_TIME =
            Pattern.compile("time[=<]\\s*(\\d+(?:\\.\\d+)?)\\s*ms", Pattern.CASE_INSENSITIVE);

    /** Parsed outcome of one ping run. */
    public record PingStats(int received, double averageLatencyMs) {
        public boolean reachable() {
            return received > 0;
        }
    }

    public NetworkMeasurement measure(String target) throws Exception {
        return measure(target, DEFAULT_PING_COUNT);
    }

    public NetworkMeasurement measure(String target, int pingCount) throws Exception {
        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Target cannot be empty.");
        }
        String cleanTarget = target.trim();
        if (cleanTarget.startsWith("-")) {
            // ProcessBuilder passes arguments without a shell, but a leading
            // dash would still be interpreted as a ping option flag.
            throw new IllegalArgumentException("Invalid target: '" + cleanTarget + "'.");
        }
        int count = Math.max(1, Math.min(pingCount, 20));

        ProcessBuilder builder = new ProcessBuilder(buildCommand(cleanTarget, count));
        builder.redirectErrorStream(true);

        Process process = builder.start();

        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append(System.lineSeparator());
            }
        }

        // Overall guard: count replies * per-reply timeout + slack.
        long guardSeconds = (long) count * (REPLY_TIMEOUT_MS / 1000 + 1) + 5;
        if (!process.waitFor(guardSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new RuntimeException("Ping timed out for " + cleanTarget);
        }

        PingStats stats = parsePingOutput(output.toString());
        return new NetworkMeasurement(
                cleanTarget,
                LocalDateTime.now(),
                stats.reachable(),
                stats.averageLatencyMs(),
                List.of()
        );
    }

    /**
     * Builds the OS-appropriate ping command line.
     * Windows: {@code ping -n <count> -w <timeoutMs> target}
     * Linux:   {@code ping -c <count> -W <timeoutSeconds> target}
     * macOS:   {@code ping -c <count> -W <timeoutMs> target} (BSD -W is ms)
     */
    static List<String> buildCommand(String target, int count) {
        String os = System.getProperty("os.name", "").toLowerCase();
        List<String> cmd = new ArrayList<>();
        cmd.add("ping");
        if (os.contains("win")) {
            cmd.add("-n");
            cmd.add(String.valueOf(count));
            cmd.add("-w");
            cmd.add(String.valueOf(REPLY_TIMEOUT_MS));
        } else if (os.contains("mac") || os.contains("darwin")) {
            cmd.add("-c");
            cmd.add(String.valueOf(count));
            cmd.add("-W");
            cmd.add(String.valueOf(REPLY_TIMEOUT_MS));
        } else {
            cmd.add("-c");
            cmd.add(String.valueOf(count));
            cmd.add("-W");
            cmd.add(String.valueOf(Math.max(1, REPLY_TIMEOUT_MS / 1000)));
        }
        cmd.add(target);
        return cmd;
    }

    /**
     * Parses Windows or Unix ping output into received-count and average
     * latency. Returns {@code averageLatencyMs = -1} when no timing data is
     * present (e.g. all requests timed out).
     */
    public static PingStats parsePingOutput(String output) {
        if (output == null || output.isBlank()) {
            return new PingStats(0, -1);
        }

        int received = 0;
        Matcher winReceived = WINDOWS_RECEIVED.matcher(output);
        if (winReceived.find()) {
            received = Integer.parseInt(winReceived.group(1));
        } else {
            Matcher unixReceived = UNIX_RECEIVED.matcher(output);
            if (unixReceived.find()) {
                received = Integer.parseInt(unixReceived.group(1));
            }
        }

        double averageLatency = -1;
        Matcher winAvg = WINDOWS_AVERAGE.matcher(output);
        if (winAvg.find()) {
            averageLatency = Double.parseDouble(winAvg.group(1));
        } else {
            Matcher unixRtt = UNIX_RTT.matcher(output);
            if (unixRtt.find()) {
                averageLatency = Double.parseDouble(unixRtt.group(1));
            }
        }

        if (averageLatency < 0) {
            // Fall back to averaging the per-reply times. This also covers
            // truncated output where the statistics block never printed:
            // visible replies still prove reachability, so the received
            // count is recovered from them instead of reporting 0.
            Matcher reply = REPLY_TIME.matcher(output);
            double total = 0;
            int n = 0;
            while (reply.find()) {
                total += Double.parseDouble(reply.group(1));
                n++;
            }
            if (n > 0) {
                averageLatency = total / n;
                if (received == 0) {
                    received = n;
                }
            }
        }

        return new PingStats(received, averageLatency);
    }
}
