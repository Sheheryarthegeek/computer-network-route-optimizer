# Computer Network Route Optimizer (CNRO)

[![Java 21](https://img.shields.io/badge/Java-21%20LTS-007396?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![JavaFX 21](https://img.shields.io/badge/JavaFX-21.0.5-orange?logo=java&logoColor=white)](https://openjfx.io/)
[![Maven 3.10](https://img.shields.io/badge/Maven-3.10.2-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![JUnit 5](https://img.shields.io/badge/JUnit-5.11.4-25A162?logo=junit5&logoColor=white)](https://junit.org/junit5/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A desktop-based **Computer Network Monitoring, Graph Visualization, and Route Optimization Application** developed as a university Data Structures and Algorithms (DSA) project.

Designed with a modern **Linear / Vercel-inspired desktop aesthetic**, CNRO features dual **Dark (Obsidian & Emerald)** and **Light (Paper & Cobalt)** themes, models computer networks as weighted undirected graphs, and computes optimal paths using fundamental graph algorithms. It is a purely educational **simulation** — it does not connect to real network devices or the live internet, exactly as the project proposal specifies.

---

## 🎓 Academic Context

| Parameter | Details |
|---|---|
| **Degree Program** | Bachelor of Science in Computer Science (BSCS) |
| **Academic Term** | 3rd Semester |
| **Institution** | **Salim Habib University (SHU)** |
| **Course** | Data Structures and Algorithms (DSA) |
| **Language & Platform** | Java 21 LTS, JavaFX 21, Maven 3.10 |
| **Repository** | [github.com/Sheheryarthegeek/computer-network-route-optimizer](https://github.com/Sheheryarthegeek/computer-network-route-optimizer) |

---

## 🌟 Key Features

### 1. Network Simulation Sandbox
- **Simulation Mode (Offline Viva Sandbox):** Dedicated offline interactive sandbox for viva demonstrations. Load predefined topologies (Campus Backbone, Enterprise WAN, Full Mesh K4), add/remove custom routers and links, tune weights, and execute pathfinding algorithms without internet access.
- **User-defined networks:** Routers and weighted connections are created by the user and stored in an adjacency-list graph, as required by the project proposal.

### 2. BFS & DFS Graph Traversals (Connectivity Exploration)
- Breadth-First Search (FIFO queue, level-by-level) and Depth-First Search (recursive, branch-first) over the adjacency-list graph, as required by the project proposal — both $O(V + E)$ time, $O(V)$ space.
- Run them in the **Network Simulator**: the exact visit order is printed, the traversal tree is highlighted on the canvas, and every visited router carries a numbered badge showing its visit step.
- Disconnected networks are reported honestly: routers a traversal cannot reach are listed by name ("Visited X of Y routers").

### 3. Dijkstra's Shortest Path Algorithm
- Solves the Single-Source Shortest Path (SSSP) problem with mathematical optimality.
- Utilizes Java's binary `PriorityQueue` (Min-Heap) for $O((V + E) \log V)$ computational complexity.
- Visual step-by-step breakdown card displaying individual hop traversals, edge costs, and total path latency.

### 4. Interactive Network Topology Visualizer
- Hardware-accelerated JavaFX `Canvas` with affine transformations for smooth panning and mouse-wheel zooming.
- Theme-adaptive color rendering for both Dark and Light themes.
- Active path highlighting with glowing emerald/cyan links and pulsing router node rings.
- Click-to-inspect nodes and connections with degree count and neighbor tables.

### 5. Modern Linear / Vercel Rebranding & Dual Themes
- **Dark Theme:** High-contrast, minimal obsidian palette (`#0B0F17`, `#0F172A`, `#111827`) with emerald (`#10B981`) and cyan (`#06B6D4`) accents.
- **Light Theme:** Ultra-clean paper palette (`#F8FAFC`, `#FFFFFF`, `#0F172A`) with cobalt (`#0284C7`) and emerald accents.
- Seamless theme switching via topbar button or configuration settings with persistent user preference.
- 3-tier sidebar organization: **WORKSPACE**, **INSIGHTS**, and **SYSTEM**.

### 6. Persistent Route History & CSV Exports
- File-based persistence under `~/.cnro/route_history.csv` saving calculations across sessions.
- Search and filter records dynamically by source, destination, algorithm, or date.
- Export calculation histories to RFC 4180-compliant CSV files, and generate a text audit report of the graph and the selected route.

---

## 🏛 Software Architecture

CNRO is engineered with a decoupled multi-layer architecture:

```mermaid
flowchart LR
    UI["Presentation (JavaFX Pages)"] <--> SERVICES["Domain Services"]
    SERVICES <--> ALGORITHMS["Dijkstra & BFS/DFS Engine"]
    SERVICES <--> GRAPH["NetworkGraph (Adjacency List)"]
    SERVICES <--> STORAGE["LocalStorage (CSV)"]
```

For full architectural diagrams, component responsibilities, and data flows, see [docs/architecture.md](docs/architecture.md).

---

## 🚀 Quickstart & Installation

### Prerequisites
- **Java Development Kit (JDK):** Version 21 LTS or newer.
- **Git**

### 1. Clone the Repository
```bash
git clone https://github.com/Sheheryarthegeek/computer-network-route-optimizer.git
cd computer-network-route-optimizer
```

### 2. Run the Application
Using the included Maven wrapper:

**Windows:**
```powershell
.\mvnw.cmd clean javafx:run
```

**macOS / Linux:**
```bash
./mvnw clean javafx:run
```

Or using an installed Maven:
```bash
mvn clean javafx:run
```

### 3. Run Automated Tests
```bash
mvn test
```
The project includes 44 comprehensive JUnit 5 tests covering graph models, Dijkstra optimality, BFS/DFS graph traversals, theme-setting persistence, route-history restore, and CSV/report exports.

---

## 📁 Repository Structure

```text
computer-network-route-optimizer/
├── pom.xml                                    # Maven configuration & dependencies
├── mvnw / mvnw.cmd                            # Maven Wrapper scripts
├── src/
│   ├── main/
│   │   ├── java/com/cnro/
│   │   │   ├── App.java                       # Main application shell & navigation
│   │   │   ├── algorithms/                    # Dijkstra & BFS/DFS traversals
│   │   │   ├── config/                        # Application configuration & persistence
│   │   │   ├── data/                          # Predefined sample networks
│   │   │   ├── graph/                         # Adjacency list graph
│   │   │   ├── model/                         # Router, Connection, RouteRecord models
│   │   │   ├── service/                       # RouteService, SimulationTopologyService, ExportService
│   │   │   ├── storage/                       # Local CSV persistence
│   │   │   └── ui/                            # ThemeManager, TopologyCanvas, and 6 feature pages
│   │   └── resources/css/                     # dashboard.css, theme-dark.css, theme-light.css
│   └── test/java/com/cnro/                    # 44 JUnit 5 unit and integration tests
└── docs/                                      # Technical documentation & viva guide
```

---

## 📄 License
This project is licensed under the MIT License. Developed for academic purposes at Salim Habib University.
