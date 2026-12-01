# Architecture & System Design — Computer Network Route Optimizer (CNRO)

## 1. System Overview

**Computer Network Route Optimizer (CNRO)** is an educational desktop application built with Java 21 LTS and JavaFX 21. It models computer networks as weighted undirected graphs and computes optimal paths using fundamental Data Structures and Algorithms (DSA). It is a simulation only — it never connects to real network devices or the live internet.

---

## 2. Architectural Layers

CNRO adheres to a clean, decoupled layered architecture separating UI presentation, domain services, graph algorithms, and file persistence.

```mermaid
flowchart TD
    subgraph UI ["Presentation Layer (JavaFX)"]
        APP["App (Main Window & Sidebar)"]
        P_OVERVIEW["OverviewPage"]
        P_TOPO["TopologyPage"]
        P_PLANNER["RoutePlannerPage"]
        P_SIM["NetworkSimulatorPage"]
        P_HIST["RouteHistoryPage"]
        P_ABOUT["AboutPage"]
        CANVAS["TopologyCanvas (Pan, Zoom, Glow)"]
    end

    subgraph SERVICES ["Domain Service Layer"]
        RS["RouteService"]
        ES["ExportService"]
    end

    subgraph ALGORITHMS ["Algorithm & Data Structure Engine"]
        DIJKSTRA["Dijkstra (Min-PriorityQueue SSSP)"]
        GT["GraphTraversal (BFS / DFS)"]
        RR["RouteResult"]
    end

    subgraph GRAPH ["Graph Modeling"]
        NG["NetworkGraph (Adjacency Lists)"]
        ROUTER["Router (Node)"]
        CONN["Connection (Edge)"]
        SAMPLE["SampleNetwork (5 Nodes, 7 Links)"]
    end

    subgraph STORAGE ["Persistence & Config"]
        LS["LocalStorage (CSV Serialization)"]
        AC["AppConfig (Settings)"]
        RR_REC["RouteRecord"]
    end

    APP --> P_OVERVIEW & P_TOPO & P_PLANNER & P_SIM & P_HIST & P_ABOUT
    P_OVERVIEW & P_TOPO & P_PLANNER --> CANVAS
    RS --> DIJKSTRA & GT & NG & LS
    DIJKSTRA --> RR
```

---

## 3. Core Component Responsibilities

### 3.1 Presentation Layer (`com.cnro.ui`)
- **`App`**: Main JavaFX application shell. Manages topbar status, breadcrumb navigation, and sidebar navigation switching without reloading pages.
- **`TopologyCanvas`**: High-performance canvas visualizer supporting dynamic affine transformations (mouse dragging for panning, mouse wheel for zooming), node selection, edge selection, and pulsing route highlights.
- **`OverviewPage`**: Executive dashboard with high-level network health metrics, topology preview, and instant route calculation widget.
- **`TopologyPage`**: Dedicated interactive graph explorer with router node searching and an inspector side panel.
- **`RoutePlannerPage`**: Dijkstra-focused pathfinder showing step-by-step link traversals and cost breakdowns.
- **`NetworkSimulatorPage`**: Offline sandbox for building custom topologies (add/remove routers and links, preset networks) and running BFS/DFS traversals with canvas step badges.
- **`RouteHistoryPage`**: Searchable and filterable history table reading from local persistent storage with CSV export.
- **`AboutPage`**: Project metadata and built-in academic viva defense guide with question/answer accordion.

### 3.2 Service Layer (`com.cnro.service`)
- **`RouteService`**: Central coordinator for active graph state, pathfinding calculations, and listener notification for UI synchronization.
- **`ExportService`**: Formats and exports route calculation histories to RFC 4180-compliant CSV files and human-readable audit text reports.

### 3.3 Graph Data Structure Layer (`com.cnro.graph`, `com.cnro.model`)
- **`NetworkGraph`**: Represents an undirected weighted graph using a `LinkedHashMap<String, Router>` for vertex lookup and `LinkedHashMap<String, List<Connection>>` for adjacency lists. Guarantees $O(1)$ vertex lookup and $O(\text{deg}(v))$ neighbor traversal.
- **`Router`**: Represents a network device vertex with unique ID, human-readable name, and optional IPv4 address.
- **`Connection`**: Represents an undirected link edge with source, destination, and numerical weight/latency.

### 3.4 Algorithm Layer (`com.cnro.algorithms`)
- **`Dijkstra`**: Single-source shortest path algorithm utilizing Java's `PriorityQueue` (binary min-heap) to achieve $O((V + E) \log V)$ time complexity.
- **`GraphTraversal`**: Breadth-first and depth-first traversals ($O(V + E)$) reporting visit order, parent tree, and unreached vertices for disconnected graphs.
- **`RouteResult`**: Immutable container holding the path sequence, total cost, hop count, and algorithm name.

### 3.5 Storage Layer (`com.cnro.storage`, `com.cnro.config`)
- **`LocalStorage`**: Lightweight file-based persistence storing route history in CSV format under `~/.cnro/` without requiring external database engines.
- **`AppConfig`**: Manages the persisted UI theme setting across application launches.
