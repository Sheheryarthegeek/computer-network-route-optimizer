# Architecture & System Design — Computer Network Route Optimizer (CNRO)

## 1. System Overview

**Computer Network Route Optimizer (CNRO)** is an enterprise Network Operations Center (NOC) desktop application built with Java 21 LTS and JavaFX 21. It models physical and logical computer networks as weighted undirected graphs, discovers live Internet path topologies using real-time traceroute probes, and computes optimal and alternative fallback paths using fundamental Data Structures and Algorithms (DSA).

---

## 2. Architectural Layers

CNRO adheres to a clean, decoupled layered architecture separating UI presentation, domain services, graph algorithms, networking I/O, and file persistence.

```mermaid
flowchart TD
    subgraph UI ["Presentation Layer (JavaFX)"]
        APP["App (Main Window & Sidebar)"]
        P_OVERVIEW["OverviewPage"]
        P_TOPO["TopologyPage"]
        P_PLANNER["RoutePlannerPage"]
        P_ALT["AlternativeRoutesPage"]
        P_LIVE["LiveNetworkPage"]
        P_HIST["RouteHistoryPage"]
        P_ANALYTICS["NetworkAnalyticsPage"]
        P_CONFIG["ConfigurationPage"]
        P_ABOUT["AboutPage"]
        CANVAS["TopologyCanvas (Pan, Zoom, Glow)"]
    end

    subgraph SERVICES ["Domain Service Layer"]
        RS["RouteService"]
        ES["ExportService"]
    end

    subgraph ALGORITHMS ["Algorithm & Data Structure Engine"]
        DIJKSTRA["Dijkstra (Min-PriorityQueue SSSP)"]
        YEN["AlternativeRoutes (Yen's K-Shortest Loopless)"]
        RR["RouteResult"]
    end

    subgraph GRAPH ["Graph Modeling"]
        NG["NetworkGraph (Adjacency Lists)"]
        DGB["DynamicGraphBuilder"]
        ROUTER["Router (Node)"]
        CONN["Connection (Edge)"]
        SAMPLE["SampleNetwork (5 Nodes, 7 Links)"]
    end

    subgraph NETWORK ["Live Network Monitoring"]
        TM["TracerouteMonitor (ProcessBuilder)"]
        PM["PingMonitor"]
        NI["NetworkInfo"]
        NM["NetworkMeasurement"]
    end

    subgraph STORAGE ["Persistence & Config"]
        LS["LocalStorage (CSV Serialization)"]
        AC["AppConfig (Settings)"]
        RR_REC["RouteRecord"]
    end

    APP --> P_OVERVIEW & P_TOPO & P_PLANNER & P_ALT & P_LIVE & P_HIST & P_ANALYTICS & P_CONFIG & P_ABOUT
    P_OVERVIEW & P_TOPO & P_PLANNER & P_ALT --> CANVAS
    P_OVERVIEW & P_TOPO & P_PLANNER & P_ALT & P_LIVE & P_HIST & P_ANALYTICS & P_CONFIG --> RS
    RS --> DIJKSTRA & YEN & NG & LS
    DIJKSTRA & YEN --> RR
    P_LIVE --> TM & DGB & ES
    DGB --> NG
    P_HIST & P_ANALYTICS --> ES
    P_CONFIG --> AC & LS
```

---

## 3. Core Component Responsibilities

### 3.1 Presentation Layer (`com.cnro.ui`)
- **`App`**: Main JavaFX application shell. Manages topbar status, breadcrumb navigation, and sidebar navigation switching without reloading pages.
- **`TopologyCanvas`**: High-performance canvas visualizer supporting dynamic affine transformations (mouse dragging for panning, mouse wheel for zooming), node selection, edge selection, and pulsing route highlights.
- **`OverviewPage`**: Executive dashboard with high-level network health metrics, topology preview, and instant route calculation widget.
- **`TopologyPage`**: Dedicated interactive graph explorer with router node searching and an inspector side panel.
- **`RoutePlannerPage`**: Dijkstra-focused pathfinder showing step-by-step link traversals and cost breakdowns.
- **`AlternativeRoutesPage`**: Side-by-side comparative cards for Yen's K-Shortest loopless alternative routes with relative cost delta percentages.
- **`LiveNetworkPage`**: Real-time traceroute probe with live hop streaming into a TableView, background thread execution via JavaFX `Task`, cancellation support, and dynamic graph adoption.
- **`RouteHistoryPage`**: Searchable and filterable history table reading from local persistent storage with CSV export.
- **`NetworkAnalyticsPage`**: Graph theoretical metrics (density, average degree) and automated link bottleneck detector.
- **`ConfigurationPage`**: Parameter tuning and interactive custom network simulation builder for viva demonstrations.
- **`AboutPage`**: Project metadata and built-in academic viva defense guide with question/answer accordion.

### 3.2 Service Layer (`com.cnro.service`)
- **`RouteService`**: Central coordinator for active graph state, pathfinding calculations, and listener notification for UI synchronization.
- **`ExportService`**: Formats and exports route calculation histories and traceroute hop sequences to RFC 4180-compliant CSV files and human-readable audit text reports.

### 3.3 Graph Data Structure Layer (`com.cnro.graph`, `com.cnro.model`)
- **`NetworkGraph`**: Represents an undirected weighted graph using a `LinkedHashMap<String, Router>` for vertex lookup and `LinkedHashMap<String, List<Connection>>` for adjacency lists. Guarantees $O(1)$ vertex lookup and $O(\text{deg}(v))$ neighbor traversal.
- **`Router`**: Represents a network device vertex with unique ID, human-readable name, and optional IPv4 address.
- **`Connection`**: Represents an undirected link edge with source, destination, and numerical weight/latency.

### 3.4 Algorithm Layer (`com.cnro.algorithms`)
- **`Dijkstra`**: Single-source shortest path algorithm utilizing Java's `PriorityQueue` (binary min-heap) to achieve $O((V + E) \log V)$ time complexity.
- **`AlternativeRoutes`**: Yen's K-shortest loopless paths algorithm. Employs spur nodes, root path prefixing, and edge/node banning on temporary subgraphs.
- **`RouteResult`**: Immutable container holding the path sequence, total cost, hop count, algorithm name, rank, and cost delta.

### 3.5 Networking Layer (`com.cnro.network`)
- **`TracerouteMonitor`**: Background process orchestrator invoking OS-native binaries (`tracert` on Windows, `traceroute` on Unix) using `ProcessBuilder`. Validates target inputs against RFC standards, supports thread cancellation, and streams hops asynchronously via `HopListener`.
- **`DynamicGraphBuilder`**: Transforms observed traceroute hops into a valid `NetworkGraph`. Enforces strict hop adjacency rules—only consecutive responding hops without intermediate timeouts are connected.

### 3.6 Storage Layer (`com.cnro.storage`, `com.cnro.config`)
- **`LocalStorage`**: Lightweight file-based persistence storing route history in CSV format under `~/.cnro/` without requiring external database engines.
- **`AppConfig`**: Manages user-configured settings (default probe destination, max hops, packet timeout) with persistence across application launches.
