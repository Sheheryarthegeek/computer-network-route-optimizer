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
[INFO] Running com.cnro.graph.DynamicGraphBuilderTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.graph.NetworkGraphTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.network.TracerouteMonitorTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.storage.LocalStorageTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 34, Failures: 0, Errors: 0, Skipped: 0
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
