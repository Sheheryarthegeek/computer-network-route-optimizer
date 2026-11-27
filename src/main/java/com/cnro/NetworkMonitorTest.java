
package com.cnro;

import com.cnro.network.NetworkInfo;
import com.cnro.network.NetworkMeasurement;
import com.cnro.network.PingMonitor;
import com.cnro.network.TracerouteMonitor;

public class NetworkMonitorTest {

    public static void main(String[] args) {

        String target = "1.1.1.1";

        try {
            System.out.println("==================================");
            System.out.println(" CNRO - LIVE NETWORK MONITOR");
            System.out.println("==================================");

            // 1. Get local network information
            System.out.println("\n[1] YOUR NETWORK INTERFACES");

            NetworkInfo networkInfo = new NetworkInfo();

            for (NetworkInfo.InterfaceInfo info :
                    networkInfo.getActiveInterfaces()) {

                System.out.println("Interface: " + info.getDisplayName());
                System.out.println("Name: " + info.getName());
                System.out.println("Local IP: " + info.getIpAddress());
                System.out.println();
            }

            // 2. Test actual connectivity
            System.out.println("[2] PING TEST");
            System.out.println("Target: " + target);

            PingMonitor pingMonitor = new PingMonitor();

            NetworkMeasurement measurement =
                    pingMonitor.measure(target);

            System.out.println("Reachable: " + measurement.isReachable());

            if (measurement.getAverageLatencyMs() >= 0) {
                System.out.printf(
                        "Average latency: %.2f ms%n",
                        measurement.getAverageLatencyMs()
                );
            } else {
                System.out.println("Average latency: unavailable");
            }

            // 3. Discover actual network hops
            System.out.println("\n[3] TRACEROUTE TEST");
            System.out.println("Tracing route to " + target);

            TracerouteMonitor tracerouteMonitor =
                    new TracerouteMonitor();

            var hops = tracerouteMonitor.trace(target);

            for (NetworkMeasurement.Hop hop : hops) {

                System.out.printf(
                        "Hop %02d | %-16s | %s%n",
                        hop.getHopNumber(),
                        hop.getIpAddress(),
                        hop.hasResponded()
                                ? String.format("%.2f ms",
                                        hop.getLatencyMs())
                                : "No response"
                );
            }

            System.out.println("\nTotal observed hops: " + hops.size());
            System.out.println("Measurement time: "
                    + measurement.getTimestamp());

            System.out.println("\n==================================");
            System.out.println(" NETWORK TEST COMPLETED");
            System.out.println("==================================");

        } catch (Exception e) {
            System.err.println("Network test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
