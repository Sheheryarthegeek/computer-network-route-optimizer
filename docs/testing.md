# Automated Testing & Verification Suite

Testing is an essential requirement of the **Computer Network Route Optimizer (CNRO)**. The application features an automated regression test suite built on **JUnit 5**, ensuring mathematical correctness of all graph operations, pathfinding algorithms, input validation, network parsing, and persistence.

---

## 1. Running the Automated Test Suite

To run all automated test suites using the Maven wrapper, execute:

```bash
# Windows
mvnw.cmd test

# Linux / macOS
./mvnw test
```

### Expected Output
```text
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.cnro.algorithms.AlternativeRoutesTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.algorithms.DijkstraTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.algorithms.GraphTraversalTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.algorithms.YenLinearTopologyTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.config.AppConfigTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.graph.DynamicGraphBuilderTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.graph.NetworkGraphTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.network.IpClassifierTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.network.PingMonitorTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.network.TracerouteDownstreamTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.network.TracerouteMonitorTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.service.ExportServiceTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.service.RouteServiceTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.service.SimulationTopologyServiceTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.storage.LocalStorageTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 86, Failures: 0, Errors: 0, Skipped: 0
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

---

## 2. Test Suite Breakdown

### 2.1 Graph Data Structure (`NetworkGraphTest.java` - 11 Tests)
- `testEmptyGraph`: Verifies graph initializes with zero nodes and edges.
- `testAddRouter`: Confirms vertex insertion and name mapping.
- `testDuplicateRouterThrows`: Validates `IllegalArgumentException` on duplicate router IDs.
- `testInvalidRouterThrows`: Validates rejection of null and blank identifiers.
- `testAddConnection`: Confirms undirected bidirectional adjacency insertion and unique physical edge storage.
- `testConnectionWithNonExistentRouter`: Ensures both endpoints must exist prior to connection.
- `testSelfConnectionThrows`: Prevents loop self-connections ($u \to u$).
- `testUpdateConnectionWeight`: Confirms updating an existing link's weight does not create duplicate edges.
- `testRemoveConnection`: Tests bidirectional link deletion.
- `testRemoveRouter`: Verifies cascading deletion of incident edges in adjacent neighbor lists when a node is removed.
- `testDensityAndDegree`: Mathematically verifies graph density ($2|E| / (|V|(|V|-1))$) and average node degree.

### 2.2 Dijkstra's Shortest Path (`DijkstraTest.java` - 5 Tests)
- `testShortestPathR1toR5`: Confirms optimal direct route on sample network (R1 $\to$ R5, Cost 12.0, 1 hop).
- `testShortestPathR2toR5`: Verifies multi-hop pathfinding (R2 $\to$ R3 $\to$ R5, Cost 13.0, 2 hops).
- `testSameSourceAndDestination`: Verifies self-route returns cost 0.0 with a single-node path.
- `testDisconnectedGraphReturnsNotFound`: Confirms unreachable destinations return `isRouteFound() == false` with infinite cost.
- `testInvalidInputsThrow`: Rejects null graphs, null IDs, and missing endpoints.

### 2.3 Yen's K-Shortest Paths (`AlternativeRoutesTest.java` - 6 Tests)
- `testR1toR5ThreeShortestPaths`: Validates sample network alternative paths:
  1. R1 $\to$ R5 (Cost 12.0)
  2. R1 $\to$ R4 $\to$ R5 (Cost 22.0)
  3. R1 $\to$ R2 $\to$ R3 $\to$ R5 (Cost 23.0)
- `testStrictlyLooplessProperty`: Mathematically asserts that every alternative route contains zero repeated router vertices.
- `testKEqualsOne`: Confirms $K=1$ returns identical output to Dijkstra.
- `testKLargerThanAvailablePaths`: Confirms requesting $K$ greater than available paths returns all possible loopless paths without hanging or throwing exceptions.
- `testUnreachableReturnsEmpty`: Verifies empty list returned when destination is unreachable.
- `testInvalidParameters`: Validates bounds checking on $K \ge 1$ and null inputs.

### 2.4 Dynamic Graph Generation (`DynamicGraphBuilderTest.java` - 4 Tests)
- `testEmptyHops`: Verifies empty hop list returns an empty graph.
- `testConsecutiveRespondingHops`: Validates vertex and edge generation for consecutive responding hops.
- `testTimedOutHopsDoNotConnectAcrossGap`: **Critical test:** Verifies that a timed-out intermediate hop excludes itself from graph nodes and **never** creates an edge across the gap.
- `testEstimatedLinkCost`: Confirms edge weight is calculated from positive RTT delta.

### 2.5 Network Monitoring & Target Validation (`TracerouteMonitorTest.java` - 6 Tests)
- `testValidTargets`: Verifies valid IPv4 addresses and standard hostnames are accepted.
- `testInvalidTargetsThrow`: Validates rejection of empty targets and malicious command injection strings (e.g. `;`, `|`).
- `testParseSubMillisecondHop`: Tests parsing Windows `<1 ms` values into $0.5\text{ ms}$.
- `testParseStandardHop`: Tests parsing multi-probe latency outputs into accurate averages.
- `testParseTimedOutHop`: Tests parsing `* * * Request timed out.` into `responded = false`.
- `testNetworkMeasurementAnalytics`: Validates min, max, jitter, and response rate calculations.

### 2.6 Persistence & Storage (`LocalStorageTest.java` - 2 Tests)
- `testAppendAndLoadRoutes`: Appends records to a temporary CSV file and verifies exact deserialization.
- `testClearHistory`: Confirms purging the history file removes all persisted records.

### 2.7 Cross-Platform Ping Parsing (`PingMonitorTest.java` - 7 Tests)
- Parses the Windows dialect (`Received = n`, `Average = nms`) and the Linux dialect (`n received`, `rtt min/avg/max/mdev`) into identical `PingStats`.
- All-timeout output in both dialects yields `received = 0` and latency `-1` — no latency is ever invented for an unreachable target.
- Truncated output with visible per-reply times but no statistics block still reports reachability, recovering the count and average from the replies.
- Targets that look like ping flags (leading `-`) are rejected before any process is started.

### 2.8 Timeout & Downstream Preservation (`TracerouteDownstreamTest.java` - 4 Tests)
- Full Windows `tracert` and Linux `traceroute` transcripts with a mid-path timeout: every hop is parsed in order, including all hops *after* the silent one.
- Graph construction over `[responded, timeout, responded, responded]` keeps all three responding routers, creates the real post-gap edge, and creates **no** edge across the gap.

### 2.9 Yen's on Linear Topologies (`YenLinearTopologyTest.java` - 3 Tests)
- A linear chain `A-B-C-D` (the shape a traceroute discovers) returns exactly **one** route even when $k = 5$ — alternative routes are never invented.
- A detour topology returns exactly its two real loopless paths, ranked by cost.

### 2.10 Route Service Behaviour (`RouteServiceTest.java` - 8 Tests)
- The Alternative Routes $k$ value is honoured (sample network: $k{=}5 \to 5$ routes, $k{=}2 \to 2$, default $\to 3$) and clamped to $1..10$.
- Mode-change listeners fire only on an actual mode change.
- History restore revalidates the stored path against the *current* graph and recomputes its cost from current edge weights (a deliberately corrupted stored cost of `999` restores as the true `22.0`); paths from a different topology are refused.

### 2.11 Configuration (`AppConfigTest.java` - 4 Tests)
- Full save/reload round-trip of every setting through `LocalStorage`.
- Numeric settings are clamped (`maxHops` $1..30$, `timeoutMs` $200..5000$, `pingCount` $1..10$); a fresh directory yields the documented defaults; null storage is tolerated.

### 2.12 Graph Traversals (`GraphTraversalTest.java` - 11 Tests)
- Exact BFS visit order on the sample network from R1 (`R1, R2, R4, R5, R3`) and from R3; exact DFS order from R1 (`R1, R2, R3, R5, R4`), with parent-map assertions for both trees.
- BFS level property: hop-depth along the parent chain is non-decreasing in visit order.
- Every traversal-tree edge is verified to be a real connection in the graph; a traversal tree over $n$ visited nodes has exactly $n-1$ edges.
- Disconnected graph (two components + one isolated router): only the source component is visited and the rest are reported unreached, for both BFS and DFS.
- Linear chain, single-router graph, invalid/null source rejection, and proof that traversals ignore weights (adjacency order decides).

### 2.13 Exports (`ExportServiceTest.java` - 6 Tests)
- Routes CSV header and quoted rows; hops CSV exports timed-out hops as `TIMED_OUT` instead of dropping them.
- Audit report contains graph metrics and the route summary, and states plainly when no live measurement exists.
- Embedded quotes in CSV fields are escaped by doubling; a null target file is rejected.
