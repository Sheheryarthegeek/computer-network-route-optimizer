
package com.cnro.network;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PingMonitor {

    public NetworkMeasurement measure(String target) throws Exception {

        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Target cannot be empty.");
        }

        ProcessBuilder builder = new ProcessBuilder(
                "ping", "-n", "4", "-w", "1500", target
        );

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

        if (!process.waitFor(10, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new RuntimeException("Ping timed out for " + target);
        }

        String result = output.toString();

        Matcher receivedMatcher = Pattern.compile(
                "Received\\s*=\\s*(\\d+)", Pattern.CASE_INSENSITIVE
        ).matcher(result);

        int received = receivedMatcher.find()
                ? Integer.parseInt(receivedMatcher.group(1)) : 0;

        Matcher averageMatcher = Pattern.compile(
                "Average\\s*=\\s*(\\d+)ms", Pattern.CASE_INSENSITIVE
        ).matcher(result);

        double averageLatency = -1;

        if (averageMatcher.find()) {
            averageLatency = Double.parseDouble(averageMatcher.group(1));
        } else if (received > 0) {
            Matcher timeMatcher = Pattern.compile(
                    "time[=<](\\d+)ms", Pattern.CASE_INSENSITIVE
            ).matcher(result);

            double total = 0;
            int count = 0;

            while (timeMatcher.find()) {
                total += Double.parseDouble(timeMatcher.group(1));
                count++;
            }

            if (count > 0) {
                averageLatency = total / count;
            }
        }

        return new NetworkMeasurement(
                target,
                LocalDateTime.now(),
                received > 0,
                averageLatency,
                List.of()
        );
    }
}
