# Computer Network Route Optimizer (CNRO)

[![Java 21](https://img.shields.io/badge/Java-21%20LTS-007396?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![JavaFX 21](https://img.shields.io/badge/JavaFX-21.0.5-orange?logo=java&logoColor=white)](https://openjfx.io/)
[![Maven 3.10](https://img.shields.io/badge/Maven-3.10.2-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![JUnit 5](https://img.shields.io/badge/JUnit-5.11.4-25A162?logo=junit5&logoColor=white)](https://junit.org/junit5/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A desktop-based **Computer Network Monitoring, Graph Visualization, and Route Optimization Application** developed as a university Data Structures and Algorithms (DSA) project.

Designed in the style of an enterprise **Network Operations Center (NOC)**, CNRO models computer networks as weighted undirected graphs, discovers physical Internet path topologies using real-time traceroute probes, and computes optimal and alternative fallback paths using fundamental graph algorithms.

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

### 1. Weighted Graph Data Structure (Adjacency List)
- Models routers as vertices and network connections as weighted undirected edges.
- Space complexity $O(V + E)$ utilizing `LinkedHashMap` for $O(1)$ vertex lookup and $O(\text{deg}(v))$ neighbor traversal.
- Real-time graph theoretical metrics: network density, average node degree, and incident connection inspection.

### 2. Dijkstra's Shortest Path Algorithm
- Solves the Single-Source Shortest Path (SSSP) problem with mathematical optimality.
- Utilizes Java's binary `PriorityQueue` (Min-Heap) for $O((V + E) \log V)$ computational complexity.
- Visual step-by-step breakdown card displaying individual hop traversals, edge costs, and total path latency.

### 3. Alternative Route Calculation (Yen's Algorithm)
- Implements Yen's K-Shortest Loopless Paths algorithm to find up to $K$ ranked alternative backup routes.
- Evaluates spur nodes, root path prefixes, and temporary edge/node banning to mathematically guarantee zero cycles.
- Ranks routes with relative percentage cost deltas ($+\Delta\%$) compared to the optimal path.

### 4. Live Network Discovery & Dynamic Graph Builder
- Executes real-time operating system traceroute probes asynchronously via background threads (`Task<T>`).
- Live hop-by-hop streaming into the UI TableView as each router responds.
- **Scientific RTT Modeling:** Accurately distinguishes between measured Round-Trip Time (RTT) and estimated link cost ($\Delta RTT$).
- **Strict Connectivity:** Only connects consecutive responding hops without intermediate timeouts.
- **1-Click Adoption:** Adopt discovered live topologies directly into the Route Planner for Dijkstra optimization!

### 5. Interactive Network Topology Visualizer
- Hardware-accelerated JavaFX `Canvas` with affine transformations for smooth panning and mouse-wheel zooming.
- Active path highlighting with high-intensity glowing cyan links and pulsing router node rings.
- Click-to-inspect nodes and connections with a dedicated inspector sidebar panel.

### 6. Persistent Route History & CSV Exports
- File-based persistence under `~/.cnro/route_history.csv` saving calculations across sessions.
- Search and filter records dynamically by source, destination, algorithm, or date.
- Export calculation histories and raw traceroute hop tables to RFC 4180-compliant CSV files.

### 7. Performance Analytics & Bottleneck Link Detector
- Evaluates minimum, maximum, average RTT, and latency jitter (standard deviation).
- Automatically identifies the bottleneck connection with the highest latency jump.
- Generates formal, formatted Network Audit & Path Optimization Reports.

### 8. Custom Network Simulator (Viva Mode)
- Built-in simulation builder allowing students and examiners to construct custom arbitrary graphs (adding routers and weighted links) to demonstrate graph algorithms live without internet access.

---

## 🏛 Software Architecture

CNRO is engineered with a decoupled multi-layer architecture:

```mermaid
flowchart LR
    UI["Presentation (JavaFX Pages)"] <--> SERVICES["Domain Services"]
    SERVICES <--> ALGORITHMS["Dijkstra & Yen's Engine"]
    SERVICES <--> GRAPH["NetworkGraph (Adjacency List)"]
    SERVICES <--> STORAGE["LocalStorage (CSV)"]
    SERVICES <--> NETWORKING["TracerouteMonitor"]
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
The project bundles the Maven Wrapper, eliminating manual Maven setup:

```bash
# Windows
mvnw.cmd javafx:run

# Linux / macOS
./mvnw javafx:run
```

---

## 🧪 Automated Testing

CNRO includes a comprehensive automated test suite with **34 unit and integration tests** built on **JUnit 5**:

```bash
# Run all automated tests
mvnw.cmd test
```

### Test Coverage Highlights
| Test Suite | Tests | Description |
|---|---|---|
| `NetworkGraphTest` | 11 | Vertex insertion, undirected edges, weight updates, node/edge deletion, density. |
| `DijkstraTest` | 5 | Direct path, multi-hop path, self-loop cost 0, disconnected graphs, error handling. |
| `AlternativeRoutesTest` | 6 | 3-path ranking, strict loopless assertion, $K=1$, $K > \text{paths}$, invalid inputs. |
| `DynamicGraphBuilderTest` | 4 | Responding hops, timed-out hop exclusion, gap handling, estimated weights. |
| `TracerouteMonitorTest` | 6 | IPv4/hostname validation, injection defense, `<1 ms` and timeout line parsing. |
| `LocalStorageTest` | 2 | CSV file appending, deserialization, and history purging. |

For detailed test case descriptions, see [docs/testing.md](docs/testing.md).

---

## 📚 Complete Project Documentation

- **[System Architecture Guide](docs/architecture.md)** — Architectural design, class interactions, and subsystem diagrams.
- **[Algorithms & DSA Reference](docs/algorithms.md)** — Mathematical proofs, pseudocode, and time/space complexity analysis of Dijkstra, Yen's, and Adjacency Lists.
- **[Operations & User Manual](docs/user-guide.md)** — Step-by-step instructions for every page and workflow.
- **[Testing & Verification Report](docs/testing.md)** — Complete JUnit 5 regression test documentation.
- **[University Viva Defense Guide](docs/viva-qa.md)** — Comprehensive questions and answers for academic examination and presentation.

---

## 📄 License
This project is open-source and available under the [MIT License](LICENSE).
