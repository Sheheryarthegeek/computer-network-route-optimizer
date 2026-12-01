# University Proposal Compliance Audit

Audit date: 2026-11-28. Branch: `muse/cnro-completion`.
Method: every requirement was checked against the **actual source code**
(class + method), its JavaFX wiring (page + control), and its automated
tests — not against README claims. The audit found two requirements
entirely missing (BFS, DFS) and two partially complete; all gaps were
then implemented on this branch, and the "After" column records the
final state.

## Requirement-by-requirement table

| # | Proposal requirement | Before | Evidence (class · method · UI · tests) | After |
|---|---|---|---|---|
| 1 | Java simulation of computers/routers as graph nodes | ✅ COMPLETE | `model/Router.java`; `graph/NetworkGraph.java#addRouter`; Simulator page + presets create routers; `NetworkGraphTest` (11 tests) | ✅ |
| 2 | Weighted connections as graph edges | ✅ COMPLETE | `model/Connection.java` (weight); `NetworkGraph#addConnection`; weight badges drawn by `ui/components/TopologyCanvas.java` | ✅ |
| 3 | Adjacency-list graph representation | ✅ COMPLETE | `NetworkGraph`: `Map<String, List<Connection>> adjacencyList` + `getConnectionsFrom`; documented in `docs/algorithms.md` §1 | ✅ |
| 4 | User-defined routers and connections | ✅ COMPLETE | `ui/pages/NetworkSimulatorPage.java#addRouter` / `#addLink` ("Add Router ＋", "Connect Routers 🔗") | ✅ |
| 5 | Nodes and connections displayed visually | ✅ COMPLETE | `TopologyCanvas#redraw` (nodes, weighted edges, pan/zoom); exposed on Network Simulator, Topology Explorer, and Live Network pages | ✅ |
| 6 | **BFS traversal to explore connectivity** | ❌ **MISSING** | Zero BFS code, UI, or tests existed anywhere in `src/` (verified by full-text search) | ✅ `algorithms/GraphTraversal.java#bfs`; Simulator "Run BFS 🌊" with printed visit order + canvas step badges; `GraphTraversalTest` |
| 7 | **DFS traversal to explore connectivity** | ❌ **MISSING** | Zero DFS code, UI, or tests existed anywhere in `src/` | ✅ `GraphTraversal#dfs` (recursive preorder); Simulator "Run DFS 🌲"; `GraphTraversalTest` |
| 8 | Dijkstra minimum-cost routes, non-negative weights | ✅ COMPLETE | `algorithms/Dijkstra.java#findShortestPath` (binary-heap PQ); `NetworkGraph#addConnection` rejects negative/non-finite weights; `DijkstraTest` (5 tests) | ✅ |
| 9 | User selection of source and destination | ✅ COMPLETE | `ui/pages/RoutePlannerPage.java` source/destination combos; Simulator solve-card combos | ✅ |
| 10 | Display of selected path and total cost | ✅ COMPLETE | Route Planner: per-hop step rows + total cost label; Simulator: `resultSummaryLabel` ("Found: … Total Cost: …"); canvas route highlight | ✅ |
| 11 | Input validation | ✅ COMPLETE | `NetworkGraph` throws on null/duplicate/self-loop/negative weight; Simulator rejects empty/duplicate IDs, non-numeric or ≤ 0 weights with feedback; `network/TracerouteMonitor.java#validateTarget`; `DijkstraTest#testInvalidInputsThrow` | ✅ |
| 12 | Unreachable destinations & disconnected graphs | ⚠️ PARTIALLY COMPLETE | Handling existed (`RouteResult.notFound`, "No path found" UI, `DijkstraTest#testDisconnectedGraphReturnsNotFound`, `DijkstraTest#testDisconnectedGraphReturnsNotFound`) — but **no UI control could disconnect a node**: `NetworkGraph#removeRouter/#removeConnection` had zero UI callers | ✅ Simulator gained **Remove Router 🗑** and **Remove Link ✂**; BFS/DFS additionally report unreached routers by name |
| 13 | Testing with multiple sample networks | ✅ COMPLETE | `data/SampleNetwork.java` (5-node) + `SimulationTopologyService` presets (Campus Backbone, Enterprise WAN, Mesh K4); `SimulationTopologyServiceTest` and `DijkstraTest` run against several distinct graphs | ✅ |
| 14 | Documentation of time & space complexity | ⚠️ PARTIALLY COMPLETE | `docs/algorithms.md` documented the graph, Dijkstra $O((V{+}E)\log V)$ / $O(V)$, — but BFS/DFS complexity was absent because the algorithms were | ✅ `docs/algorithms.md` §3 documents BFS & DFS: $O(V + E)$ time, $O(V)$ space each |

## Practical verification (can a user actually do it?)

| # | Action | Before | After |
|---|---|---|---|
| 1 | Open Network Simulation Mode | ✅ Sidebar "Network Simulator" | ✅ |
| 2 | Create/load a network of ≥ 5 nodes | ✅ Presets (Campus default; Sample 5-Node) or manual Add Router | ✅ |
| 3 | Create multiple weighted connections | ✅ "Connect Routers 🔗" with weight field | ✅ |
| 4 | Select source and destination | ✅ Solve-card combos | ✅ |
| 5 | Run BFS and see the traversal order | ❌ No BFS existed | ✅ "Run BFS 🌊": order printed (e.g. `R1 -> R2 -> R4 -> R5 -> R3`), tree highlighted, numbered step badges |
| 6 | Run DFS and see the traversal order | ❌ No DFS existed | ✅ "Run DFS 🌲": e.g. `R1 -> R2 -> R3 -> R5 -> R4` on the sample network |
| 7 | Run Dijkstra, see optimal path + total cost | ✅ "Solve Shortest Path ⚡" | ✅ |
| 8 | Disconnect a node and see it unreachable | ⚠️ Only by adding a never-connected router; no remove control | ✅ Remove Router / Remove Link, then Dijkstra reports "No path found" and traversals list the node as unreached |

## Scope alignment (updated 2026-12-02)

Traversals, editing, and disconnection live in the Network Simulator,
where the graph is known and user-defined. `GraphTraversal` operates on
whatever `NetworkGraph` it is given, and the only UI wiring is the
Simulator page.

Note (2026-12-02): the Live Network mode (real traceroute/ping
probing), the Network Analytics page, and the Configuration page were
removed at the project owner's request, because the approved proposal
explicitly **excludes** real devices, live internet routing, and
production monitoring — the project is now simulation-only, exactly as
proposed. Route History and CSV/audit-report export were kept.

## Test evidence

Full suite after this audit's implementation: **86 tests, 0 failures**
(75 previous + 11 new `GraphTraversalTest`). Note (2026-12-02): Yen's algorithm and the Alternative Routes page were later removed at the project owner's request — Yen was not a proposal requirement — bringing the suite to **75 tests, 0 failures**, `mvn clean test` →
BUILD SUCCESS. A further note (2026-12-02): removing the Live
Network, Analytics, and Configuration features (see above) removed
their tests as well, bringing the suite to **44 tests, 0 failures**.
New tests cover exact BFS/DFS visit orders and parent
trees on the sample network, the BFS level property, tree-edge
validity, disconnected-graph unreached reporting, linear chains,
single-node graphs, invalid-source rejection, and proof that
traversals ignore edge weights.
