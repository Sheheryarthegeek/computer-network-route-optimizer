package com.cnro.network;

import java.net.InetAddress;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * High-performance, asynchronous IP intelligence and reverse DNS PTR resolver.
 * Features thread-safe caching and offline resiliency.
 */
public class IpIntelligenceService {

    private static final Map<String, IpIntelligence> CACHE = new ConcurrentHashMap<>();

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "CNRO-IpIntelligence-Worker");
        t.setDaemon(true);
        return t;
    });

    /**
     * Dedicated pool for the blocking reverse-DNS calls themselves.
     * The worker pool above submits a PTR lookup and waits on it with a
     * timeout; running that lookup on the SAME fixed pool let all four
     * workers end up waiting for queued inner tasks that could never
     * start, so every lookup stalled until its timeout under load.
     * A separate cached pool removes the deadlock cycle entirely.
     */
    private static final ExecutorService DNS_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "CNRO-Ptr-Lookup");
        t.setDaemon(true);
        return t;
    });

    // Known Autonomous System / Organization prefixes for scientific inference
    private static final Map<String, AsnInfo> KNOWN_NETWORKS = Map.ofEntries(
            Map.entry("1.1.1.", new AsnInfo("Cloudflare, Inc.", "AS13335")),
            Map.entry("1.0.0.", new AsnInfo("Cloudflare, Inc.", "AS13335")),
            Map.entry("8.8.8.", new AsnInfo("Google LLC", "AS15169")),
            Map.entry("8.8.4.", new AsnInfo("Google LLC", "AS15169")),
            Map.entry("9.9.9.", new AsnInfo("Quad9 / Packet Clearing House", "AS19281")),
            Map.entry("149.112.112.", new AsnInfo("Quad9 / Global Anycast", "AS19281")),
            Map.entry("208.67.222.", new AsnInfo("Cisco OpenDNS", "AS36692")),
            Map.entry("208.67.220.", new AsnInfo("Cisco OpenDNS", "AS36692")),
            Map.entry("4.2.2.", new AsnInfo("Level 3 Communications / Lumen", "AS3356")),
            Map.entry("76.76.21.", new AsnInfo("Vercel Inc.", "AS16509")),
            Map.entry("140.82.11.", new AsnInfo("GitHub, Inc. / Microsoft", "AS36459")),
            Map.entry("140.82.12.", new AsnInfo("GitHub, Inc. / Microsoft", "AS36459"))
    );

    private static class AsnInfo {
        final String org;
        final String asn;

        AsnInfo(String org, String asn) {
            this.org = org;
            this.asn = asn;
        }
    }

    /**
     * Retrieves cached intelligence immediately, or returns initial subnet classification.
     */
    public IpIntelligence getIntelligence(String ipAddress, int hopNumber) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return IpIntelligence.createDefault("Unknown", hopNumber);
        }
        return CACHE.computeIfAbsent(ipAddress.trim(), ip -> IpIntelligence.createDefault(ip, hopNumber));
    }

    /**
     * Asynchronously performs reverse DNS PTR lookup and autonomous system identification.
     * Guaranteed never to block the caller thread.
     *
     * @param ipAddress  IP address to investigate.
     * @param hopNumber  Sequential hop position.
     * @param onComplete Callback invoked with the enriched IpIntelligence.
     */
    public void resolveAsync(String ipAddress, int hopNumber, Consumer<IpIntelligence> onComplete) {
        if (ipAddress == null || ipAddress.isBlank() || ipAddress.equalsIgnoreCase("No response")) {
            if (onComplete != null) onComplete.accept(IpIntelligence.createDefault(ipAddress, hopNumber));
            return;
        }

        String ip = ipAddress.trim();

        // 1. Check cache first
        if (CACHE.containsKey(ip)) {
            IpIntelligence existing = CACHE.get(ip);
            if (existing.getResolutionStatus() != IpIntelligence.ResolutionStatus.PENDING) {
                if (onComplete != null) onComplete.accept(existing);
                return;
            }
        }

        // 2. Classify IP type
        IpClassification classification = IpClassifier.classify(ip);

        // 3. For private / internal IPs, suppress external lookups
        if (classification.isPrivateOrInternal()) {
            IpIntelligence internal = IpIntelligence.createDefault(ip, hopNumber);
            CACHE.put(ip, internal);
            if (onComplete != null) onComplete.accept(internal);
            return;
        }

        // 4. For public IPs, dispatch background reverse DNS PTR query
        EXECUTOR.submit(() -> {
            IpIntelligence result;
            try {
                // Perform reverse DNS PTR lookup with timeout handling.
                // Runs on DNS_EXECUTOR, never on the worker pool that waits
                // for the result (see field comment).
                Future<String> ptrFuture = DNS_EXECUTOR.submit(() -> {
                    InetAddress addr = InetAddress.getByName(ip);
                    return addr.getCanonicalHostName();
                });

                String hostname;
                try {
                    hostname = ptrFuture.get(1500, TimeUnit.MILLISECONDS);
                } catch (TimeoutException te) {
                    ptrFuture.cancel(true);
                    hostname = null;
                }

                String resolvedHostname = "";
                IpIntelligence.ResolutionStatus status;

                if (hostname != null && !hostname.isBlank() && !hostname.equalsIgnoreCase(ip)) {
                    resolvedHostname = hostname.toLowerCase().trim();
                    status = IpIntelligence.ResolutionStatus.RESOLVED;
                } else {
                    status = IpIntelligence.ResolutionStatus.UNRESOLVED;
                }

                // Inferred Autonomous System / Organization
                AsnInfo known = findKnownNetwork(ip);
                String org = known != null ? known.org : inferOrgFromHostname(resolvedHostname);
                String asn = known != null ? known.asn : "";

                // Construct clean friendly label
                String label = constructFriendlyLabel(hopNumber, resolvedHostname, org, ip);

                result = new IpIntelligence(
                        ip,
                        classification,
                        resolvedHostname,
                        status,
                        org,
                        asn,
                        label,
                        status == IpIntelligence.ResolutionStatus.RESOLVED ? "Reverse DNS PTR" : "Autonomous System Table"
                );

            } catch (Exception e) {
                // Graceful fallback for offline / DNS failure
                AsnInfo known = findKnownNetwork(ip);
                result = new IpIntelligence(
                        ip,
                        classification,
                        "",
                        IpIntelligence.ResolutionStatus.UNRESOLVED,
                        known != null ? known.org : "Public Internet Host",
                        known != null ? known.asn : "",
                        "Hop " + hopNumber + " (" + ip + ")",
                        "Subnet Classifier (Offline)"
                );
            }

            CACHE.put(ip, result);
            if (onComplete != null) {
                onComplete.accept(result);
            }
        });
    }

    private AsnInfo findKnownNetwork(String ip) {
        for (Map.Entry<String, AsnInfo> entry : KNOWN_NETWORKS.entrySet()) {
            if (ip.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String inferOrgFromHostname(String hostname) {
        if (hostname == null || hostname.isBlank()) return "Public Internet Provider";
        String h = hostname.toLowerCase();
        if (h.contains("cloudflare")) return "Cloudflare Anycast Backbone";
        if (h.contains("google") || h.contains("1e100")) return "Google Global Infrastructure";
        if (h.contains("akamai")) return "Akamai Technologies CDN";
        if (h.contains("level3") || h.contains("lumen")) return "Lumen / Level 3 Transit";
        if (h.contains("teliacarrier") || h.contains("arelion")) return "Arelion (Telia Carrier)";
        if (h.contains("cogent")) return "Cogent Communications";
        if (h.contains("ptcl")) return "Pakistan Telecommunication Company (PTCL)";
        if (h.contains("nayatel")) return "Nayatel Fiber ISP";
        if (h.contains("stormfiber")) return "Cybernet / StormFiber ISP";
        return "Autonomous System Transit";
    }

    private String constructFriendlyLabel(int hopNumber, String hostname, String org, String ip) {
        if (hostname != null && !hostname.isBlank()) {
            // Shorten hostname if long (e.g. edge01.ord.net.cloudflare.com -> edge01.ord...cloudflare.com)
            String shortHost = hostname.length() > 24 ? hostname.substring(0, 21) + "..." : hostname;
            return "Hop " + hopNumber + " (" + shortHost + ")";
        }
        if (!org.equals("Public Internet Provider") && !org.equals("Unknown Organization")) {
            return "Hop " + hopNumber + " (" + org + ")";
        }
        return "Hop " + hopNumber + " (" + ip + ")";
    }

    public static void clearCache() {
        CACHE.clear();
    }
}
