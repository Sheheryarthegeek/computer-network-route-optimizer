# Automated Testing & Verification Suite

Testing is an essential requirement of the **Computer Network Route Optimizer (CNRO)**. The application features an automated regression test suite built on **JUnit 5**, ensuring mathematical correctness of all graph operations, pathfinding algorithms, input validation, and persistence.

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
[INFO] Running com.cnro.algorithms.DijkstraTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.algorithms.GraphTraversalTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.config.AppConfigTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.graph.NetworkGraphTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.service.ExportServiceTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.service.RouteServiceTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.service.SimulationTopologyServiceTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.cnro.storage.LocalStorageTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 44, Failures: 0, Errors: 0, Skipped: 0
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

### 2.3 Persistence & Storage (`LocalStorageTest.java` - 2 Tests)
- `testAppendAndLoadRoutes`: Appends records to a temporary CSV file and verifies exact deserialization.
- `testClearHistory`: Confirms purging the history file removes all persisted records.

### 2.4 Route Service Behaviour (`RouteServiceTest.java` - 5 Tests)
- A linear graph returns the single real Dijkstra route with its correct total cost.
- Successful calculations are appended to persistent history.
- History restore revalidates the stored path against the *current* graph and recomputes its cost from current edge weights (a deliberately corrupted stored cost of `999` restores as the true `22.0`); paths from a different topology are refused.

### 2.5 Settings (`AppConfigTest.java` - 3 Tests)
- The theme setting survives a full save/reload round-trip through `LocalStorage`; a fresh directory yields the documented default (`DARK`); null storage is tolerated.

### 2.6 Graph Traversals (`GraphTraversalTest.java` - 11 Tests)
- Exact BFS visit order on the sample network from R1 (`R1, R2, R4, R5, R3`) and from R3; exact DFS order from R1 (`R1, R2, R3, R5, R4`), with parent-map assertions for both trees.
- BFS level property: hop-depth along the parent chain is non-decreasing in visit order.
- Every traversal-tree edge is verified to be a real connection in the graph; a traversal tree over $n$ visited nodes has exactly $n-1$ edges.
- Disconnected graph (two components + one isolated router): only the source component is visited and the rest are reported unreached, for both BFS and DFS.
- Linear chain, single-router graph, invalid/null source rejection, and proof that traversals ignore weights (adjacency order decides).

### 2.7 Exports (`ExportServiceTest.java` - 4 Tests)
- Routes CSV header and quoted rows.
- Audit report contains graph metrics and the route summary.
- Embedded quotes in CSV fields are escaped by doubling; a null target file is rejected.

### 2.8 Simulation Topologies (`SimulationTopologyServiceTest.java` - 3 Tests)
- Every preset topology (Campus Backbone, Enterprise WAN, Full Mesh K4) loads with its documented router/link counts and is fully routable by Dijkstra.
