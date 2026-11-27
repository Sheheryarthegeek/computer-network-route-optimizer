
package com.cnro.network;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TracerouteMonitor {

    private static final Pattern IP_PATTERN = Pattern.compile(
            "\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"
    );

    private static final Pattern TIME_PATTERN = Pattern.compile(
            "(<\\s*\\d+|\\d+)\\s*ms",
            Pattern.CASE_INSENSITIVE
    );

    public List<NetworkMeasurement.Hop> trace(String target)
            throws Exception {

        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Target cannot be empty.");
        }

        ProcessBuilder builder = new ProcessBuilder(
                "tracert", "-d", "-h", "12", "-w", "1000", target
        );

        builder.redirectErrorStream(true);

        Process process = builder.start();

        List<NetworkMeasurement.Hop> hops = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {

            String line;

            while ((line = reader.readLine()) != null) {

                Matcher hopNumberMatcher = Pattern.compile(
                        "^\\s*(\\d+)\\s+"
                ).matcher(line);

                if (!hopNumberMatcher.find()) {
                    continue;
                }

                int hopNumber = Integer.parseInt(
                        hopNumberMatcher.group(1)
                );

                Matcher ipMatcher = IP_PATTERN.matcher(line);

                String ipAddress = ipMatcher.find()
                        ? ipMatcher.group()
                        : "No response";

                Matcher timeMatcher = TIME_PATTERN.matcher(line);

                double totalLatency = 0;
                int timeCount = 0;

                while (timeMatcher.find()) {
                    String value = timeMatcher.group(1)
                            .replaceAll("\\s+", "");

                    if (value.startsWith("<")) {
                        totalLatency += Double.parseDouble(
                                value.substring(1)
                        ) / 2.0;
                    } else {
                        totalLatency += Double.parseDouble(value);
                    }

                    timeCount++;
                }

                boolean responded = timeCount > 0
                        || !ipAddress.equals("No response");

                double averageLatency = timeCount > 0
                        ? totalLatency / timeCount
                        : -1;

                hops.add(new NetworkMeasurement.Hop(
                        hopNumber,
                        ipAddress,
                        averageLatency,
                        responded
                ));
            }
        }

        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new RuntimeException("Traceroute timed out for " + target);
        }

        return hops;
    }
}
