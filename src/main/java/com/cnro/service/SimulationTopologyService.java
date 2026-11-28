package com.cnro.service;

import com.cnro.data.SampleNetwork;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Service managing simulated network topologies, predefined academic test graphs,
 * and topology import/export functionality.
 */
public class SimulationTopologyService {

    public NetworkGraph createSampleFiveNode() {
        return SampleNetwork.createNetwork();
    }

    public NetworkGraph createCampusBackbone() {
        for (TopologyPreset p : getPredefinedPresets()) {
            if (p.getName().contains("Campus Backbone")) return p.getGraph();
        }
        return SampleNetwork.createNetwork();
    }

    public NetworkGraph createEnterpriseWan() {
        for (TopologyPreset p : getPredefinedPresets()) {
            if (p.getName().contains("Enterprise Multi-Homed")) return p.getGraph();
        }
        return SampleNetwork.createNetwork();
    }

    public NetworkGraph createMeshK4() {
        for (TopologyPreset p : getPredefinedPresets()) {
            if (p.getName().contains("Full Mesh")) return p.getGraph();
        }
        return SampleNetwork.createNetwork();
    }

    public void exportTopology(NetworkGraph graph, File file) throws IOException {
        exportTopologyToFile(graph, file);
    }

    public NetworkGraph importTopology(File file) throws IOException {
        return importTopologyFromFile(file);
    }

    public static class TopologyPreset {
        private final String name;
        private final String description;
        private final NetworkGraph graph;

        public TopologyPreset(String name, String description, NetworkGraph graph) {
            this.name = name;
            this.description = description;
            this.graph = graph;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public NetworkGraph getGraph() {
            return graph.copy();
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /**
     * Retrieves all predefined academic topologies designed for viva demonstrations.
     */
    public List<TopologyPreset> getPredefinedPresets() {
        List<TopologyPreset> presets = new ArrayList<>();

        // 1. Standard Sample Network (5 Routers, 7 Links)
        presets.add(new TopologyPreset(
                "Standard 5-Node Sample Network",
                "5 Routers, 7 Links: Demonstrates 3 loopless paths from R1 to R5.",
                SampleNetwork.createNetwork()
        ));

        // 2. Campus Core & Distribution Backbone (6 Routers, 9 Links)
        NetworkGraph campus = new NetworkGraph();
        campus.addRouter(new Router("Core-1", "Campus Core Gateway 1"));
        campus.addRouter(new Router("Core-2", "Campus Core Gateway 2"));
        campus.addRouter(new Router("Dist-East", "East Distribution Switch"));
        campus.addRouter(new Router("Dist-West", "West Distribution Switch"));
        campus.addRouter(new Router("Access-1", "Academic Complex Access"));
        campus.addRouter(new Router("Access-2", "Research Lab Complex"));

        campus.addConnection("Core-1", "Core-2", 2.0);
        campus.addConnection("Core-1", "Dist-East", 5.0);
        campus.addConnection("Core-1", "Dist-West", 6.0);
        campus.addConnection("Core-2", "Dist-East", 4.0);
        campus.addConnection("Core-2", "Dist-West", 5.5);
        campus.addConnection("Dist-East", "Access-1", 8.0);
        campus.addConnection("Dist-East", "Access-2", 12.0);
        campus.addConnection("Dist-West", "Access-1", 11.0);
        campus.addConnection("Dist-West", "Access-2", 7.5);

        presets.add(new TopologyPreset(
                "Campus Backbone Network (6 Nodes)",
                "Redundant dual-core distribution topology with 9 interconnections.",
                campus
        ));

        // 3. Enterprise Multi-Homed WAN (7 Routers, 10 Links)
        NetworkGraph wan = new NetworkGraph();
        wan.addRouter(new Router("HQ-GW", "Headquarters Edge Gateway"));
        wan.addRouter(new Router("ISP-A", "Tier-1 Primary ISP Transit"));
        wan.addRouter(new Router("ISP-B", "Tier-2 Backup ISP Transit"));
        wan.addRouter(new Router("Cloud-East", "AWS US-East VPC Router"));
        wan.addRouter(new Router("Cloud-West", "GCP US-West VPC Router"));
        wan.addRouter(new Router("Branch-1", "Regional Branch Office 1"));
        wan.addRouter(new Router("Branch-2", "Regional Branch Office 2"));

        wan.addConnection("HQ-GW", "ISP-A", 14.0);
        wan.addConnection("HQ-GW", "ISP-B", 22.0);
        wan.addConnection("ISP-A", "Cloud-East", 18.0);
        wan.addConnection("ISP-A", "Branch-1", 25.0);
        wan.addConnection("ISP-B", "Cloud-West", 20.0);
        wan.addConnection("ISP-B", "Branch-2", 28.0);
        wan.addConnection("Cloud-East", "Cloud-West", 8.0);
        wan.addConnection("Cloud-East", "Branch-1", 15.0);
        wan.addConnection("Cloud-West", "Branch-2", 16.0);
        wan.addConnection("Branch-1", "Branch-2", 30.0);

        presets.add(new TopologyPreset(
                "Enterprise Multi-Homed WAN (7 Nodes)",
                "7-node multi-homed ISP network with cloud interconnections and branch offices.",
                wan
        ));

        // 4. Complete Mesh Network K4 (4 Nodes, 6 Links)
        NetworkGraph mesh = new NetworkGraph();
        mesh.addRouter(new Router("M1", "Mesh Node 1"));
        mesh.addRouter(new Router("M2", "Mesh Node 2"));
        mesh.addRouter(new Router("M3", "Mesh Node 3"));
        mesh.addRouter(new Router("M4", "Mesh Node 4"));

        mesh.addConnection("M1", "M2", 4.0);
        mesh.addConnection("M1", "M3", 8.0);
        mesh.addConnection("M1", "M4", 15.0);
        mesh.addConnection("M2", "M3", 3.0);
        mesh.addConnection("M2", "M4", 9.0);
        mesh.addConnection("M3", "M4", 5.0);

        presets.add(new TopologyPreset(
                "Full Mesh Network K4 (4 Nodes)",
                "Complete graph with 4 nodes where all vertices are directly adjacent.",
                mesh
        ));

        return presets;
    }

    /**
     * Exports a simulated NetworkGraph to CNRO's human-readable sectioned
     * text format: a [ROUTERS] section (id,name,ip per line) followed by a
     * [CONNECTIONS] section (source,destination,weight per line). This is
     * deliberately plain text a student can read and edit by hand; it is
     * not JSON, and the UI labels it accordingly.
     */
    public void exportTopologyToFile(NetworkGraph graph, File file) throws IOException {
        if (graph == null || file == null) return;

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write("# CNRO Network Topology Export\n");
            writer.write("# Format: ROUTERS section followed by CONNECTIONS section\n");
            writer.write("[ROUTERS]\n");
            for (Router r : graph.getRouters()) {
                writer.write(String.format("%s,%s,%s\n", r.getId(), r.getName(), r.getIpAddress()));
            }
            writer.write("[CONNECTIONS]\n");
            for (Connection c : graph.getAllConnections()) {
                writer.write(String.format("%s,%s,%.2f\n", c.getSource().getId(), c.getDestination().getId(), c.getWeight()));
            }
        }
    }

    /**
     * Imports a NetworkGraph from an exported topology file.
     */
    public NetworkGraph importTopologyFromFile(File file) throws IOException {
        if (file == null || !file.exists()) {
            throw new FileNotFoundException("Topology file not found.");
        }

        NetworkGraph graph = new NetworkGraph();
        boolean inRouters = false;
        boolean inConnections = false;

        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                if (line.equalsIgnoreCase("[ROUTERS]")) {
                    inRouters = true;
                    inConnections = false;
                    continue;
                } else if (line.equalsIgnoreCase("[CONNECTIONS]")) {
                    inRouters = false;
                    inConnections = true;
                    continue;
                }

                if (inRouters) {
                    String[] parts = line.split(",");
                    if (parts.length >= 1) {
                        String id = parts[0].trim();
                        String name = parts.length > 1 ? parts[1].trim() : id;
                        String ip = parts.length > 2 ? parts[2].trim() : "";
                        graph.addRouter(new Router(id, name, ip, true, null));
                    }
                } else if (inConnections) {
                    String[] parts = line.split(",");
                    if (parts.length >= 3) {
                        String src = parts[0].trim();
                        String dst = parts[1].trim();
                        double weight = Double.parseDouble(parts[2].trim());
                        graph.addConnection(src, dst, weight);
                    }
                }
            }
        }
        return graph;
    }
}
