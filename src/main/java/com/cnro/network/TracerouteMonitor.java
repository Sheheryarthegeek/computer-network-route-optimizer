package com.cnro.network;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Executes live traceroute probes to discover intermediate network router hops.
 * Uses safe ProcessBuilder arguments and supports cancellation and real-time streaming.
 */
public class TracerouteMonitor {

    private static final Pattern IP_PATTERN = Pattern.compile(
            "\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"
    );

    private static final Pattern TIME_PATTERN = Pattern.compile(
            "(<\\s*\\d+|\\d+(?:\\.\\d+)?)\\s*ms",
            Pattern.CASE_INSENSITIVE
    );

    // Valid target regex: IPv4 address or standard domain name
    private static final Pattern VALID_TARGET_PATTERN = Pattern.compile(
            "^(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,}|(?:\\d{1,3}\\.){3}\\d{1,3}|localhost$"
    );

    private volatile Process activeProcess;
    private volatile boolean cancelled = false;

    /**
     * Listener interface to receive discovered hops in real-time as the probe executes.
     */
    @FunctionalInterface
    public interface HopListener {
        void onHopDiscovered(NetworkMeasurement.Hop hop);
    }

    /**
     * Executes traceroute with default parameters (12 hops, 1000ms timeout).
     */
    public List<NetworkMeasurement.Hop> trace(String target) throws Exception {
        return trace(target, 15, 1000, null);
    }

    /**
     * Executes traceroute with custom parameters and optional real-time callback.
     */
    public List<NetworkMeasurement.Hop> trace(
            String target,
            int maxHops,
            int timeoutMs,
            HopListener listener) throws Exception {

        cancelled = false;
        validateTarget(target);

        int hopsCount = Math.max(1, Math.min(maxHops, 30));
        int waitTime = Math.max(200, Math.min(timeoutMs, 5000));

        ProcessBuilder builder = buildProcess(target.trim(), hopsCount, waitTime);
        builder.redirectErrorStream(true);

        Process process = builder.start();
        this.activeProcess = process;

        List<NetworkMeasurement.Hop> hops = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (cancelled) {
                    break;
                }

                NetworkMeasurement.Hop hop = parseTracerouteLine(line);
                if (hop != null) {
                    hops.add(hop);
                    if (listener != null) {
                        try {
                            listener.onHopDiscovered(hop);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        } finally {
            if (activeProcess != null && activeProcess.isAlive()) {
                activeProcess.destroyForcibly();
            }
            activeProcess = null;
        }

        if (cancelled) {
            throw new InterruptedException("Traceroute was cancelled by the user.");
        }

        return hops;
    }

    /**
     * Cancels any actively running traceroute process.
     */
    public void cancel() {
        cancelled = true;
        Process proc = activeProcess;
        if (proc != null && proc.isAlive()) {
            proc.destroyForcibly();
        }
    }

    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Validates that target is safe and properly formatted to prevent malformed queries.
     */
    public static void validateTarget(String target) {
        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Target IP address or hostname cannot be empty.");
        }
        String clean = target.trim();
        if (clean.length() > 253) {
            throw new IllegalArgumentException("Target length exceeds maximum allowable domain length (253 characters).");
        }
        if (!VALID_TARGET_PATTERN.matcher(clean).matches()) {
            throw new IllegalArgumentException(
                    "Invalid target format: '" + clean + "'. Must be a valid IPv4 address (e.g. 1.1.1.1) or hostname (e.g. cloudflare.com)."
            );
        }
    }

    /**
     * Builds platform-appropriate ProcessBuilder for Windows tracert or Unix traceroute.
     */
    private ProcessBuilder buildProcess(String target, int maxHops, int timeoutMs) {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return new ProcessBuilder(
                    "tracert", "-d", "-h", String.valueOf(maxHops), "-w", String.valueOf(timeoutMs), target
            );
        } else {
            // Linux/macOS
            int timeoutSec = Math.max(1, timeoutMs / 1000);
            return new ProcessBuilder(
                    "traceroute", "-n", "-m", String.valueOf(maxHops), "-w", String.valueOf(timeoutSec), target
            );
        }
    }

    /**
     * Parses a single line from tracert / traceroute output into a Hop object.
     */
    public static NetworkMeasurement.Hop parseTracerouteLine(String line) {
        if (line == null || line.isBlank()) {
            return null;
        }

        // Match leading hop number, e.g. "  1   <1 ms    1 ms   192.168.1.1" or " 1  * * *"
        Matcher hopMatcher = Pattern.compile("^\\s*(\\d{1,2})\\s+").matcher(line);
        if (!hopMatcher.find()) {
            return null;
        }

        int hopNumber = Integer.parseInt(hopMatcher.group(1));

        // Search for IP address in line
        Matcher ipMatcher = IP_PATTERN.matcher(line);
        String ipAddress = ipMatcher.find() ? ipMatcher.group() : "No response";

        // Extract latency values (e.g. "<1 ms", "12 ms", "14.5 ms")
        Matcher timeMatcher = TIME_PATTERN.matcher(line);
        double totalLatency = 0.0;
        int timeCount = 0;

        while (timeMatcher.find()) {
            String val = timeMatcher.group(1).replaceAll("\\s+", "");
            try {
                if (val.startsWith("<")) {
                    totalLatency += Double.parseDouble(val.substring(1)) / 2.0;
                } else {
                    totalLatency += Double.parseDouble(val);
                }
                timeCount++;
            } catch (NumberFormatException ignored) {
            }
        }

        boolean responded = timeCount > 0 || !ipAddress.equals("No response");
        double avgLatency = timeCount > 0 ? (totalLatency / timeCount) : -1.0;

        return new NetworkMeasurement.Hop(hopNumber, ipAddress, avgLatency, responded);
    }
}
