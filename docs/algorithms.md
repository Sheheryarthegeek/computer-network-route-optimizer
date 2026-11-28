# Algorithms & Data Structures Specification

This document details the algorithmic foundations and data structure implementations used within the **Computer Network Route Optimizer (CNRO)**.

---

## 1. Graph Representation: Adjacency List

A computer network is modeled mathematically as an undirected, weighted graph:

$$G = (V, E, w)$$

Where:
- $V$: Set of vertices representing routers ($|V|$ total routers).
- $E$: Set of edges representing bidirectional physical communication links ($|E|$ total connections).
- $w: E \to \mathbb{R}^+$: Edge weighting function representing link cost / latency in milliseconds.

### Adjacency List Implementation

CNRO implements an Adjacency List backed by Java collections:
- `Map<String, Router> routers`: `LinkedHashMap` preserving insertion order and ensuring $O(1)$ vertex lookup by router ID.
- `Map<String, List<Connection>> adjacencyList`: Maps router ID to its incident connections.
- `List<Connection> allConnections`: Maintains physical undirected connections without duplicates.

### Complexity Comparison

| Operation | Adjacency Matrix | Adjacency List (CNRO) |
|---|---|---|
| **Space Complexity** | $O(V^2)$ | **$O(V + E)$** |
| **Add Router (Vertex)** | $O(V^2)$ (realloc) | **$O(1)$** |
| **Add Connection (Edge)** | $O(1)$ | **$O(1)$** |
| **Iterate Neighbors of $v$** | $O(V)$ | **$O(\text{deg}(v))$** |
| **Edge Existence Check** | $O(1)$ | **$O(\text{deg}(v))$** |

**Rationale:** Real-world communication networks are sparse graphs where each router connects to only a small subset of the total network ($E \ll V^2$). The adjacency list saves memory and accelerates neighbor traversal during shortest-path calculations.

---

## 2. Dijkstra's Algorithm (Single-Source Shortest Path)

Dijkstra's algorithm finds the minimum-cost route between a source node $s$ and a destination node $d$ on graphs with non-negative edge weights ($w(u, v) \ge 0$).

### Algorithmic Procedure
1. Initialize distance array $dist[v] \leftarrow \infty$ for all $v \in V$, and $dist[s] \leftarrow 0$.
2. Maintain predecessor map $prev[v]$ to facilitate backward path reconstruction.
3. Insert $(s, 0)$ into a Min-PriorityQueue $PQ$.
4. While $PQ$ is not empty:
   - Extract $(u, d_u)$ with minimum distance from $PQ$.
   - If $d_u > dist[u]$, discard entry (stale queue element).
   - If $u = d$, terminate early (optimal shortest distance to destination found).
   - For each incident edge $(u, v) \in E$ with weight $w$:
     - **Edge Relaxation:** If $dist[u] + w < dist[v]$:
       - $dist[v] \leftarrow dist[u] + w$
       - $prev[v] \leftarrow u$
       - Insert $(v, dist[v])$ into $PQ$.
5. Reconstruct optimal path by following $prev$ pointers backwards from $d$ to $s$.

### Complexity Analysis
- Extracting minimum from binary heap: $O(V \log V)$.
- Edge relaxation across all adjacent links: $O(E \log V)$.
- **Total Time Complexity:** $\mathbf{O((V + E) \log V)}$
- **Total Space Complexity:** $\mathbf{O(V)}$ for distance map, predecessor map, and priority queue.

---

## 3. Yen's K-Shortest Loopless Paths Algorithm

In telecommunications and traffic engineering, relying on a single shortest route introduces a single point of failure. Yen's algorithm computes up to $K$ distinct loopless paths ordered by ascending cost.

### Algorithmic Procedure
- Let $A$ be a list of accepted shortest paths ($A[0]$ is the optimal Dijkstra path).
- Let $B$ be a min-priority queue of candidate paths ordered by total cost.
- For each $k$ from $1$ to $K - 1$:
  - Consider the previous path $A[k - 1]$.
  - For each router $i$ from index $0$ to $|A[k - 1]| - 2$:
    - **Spur Node:** $spur \leftarrow A[k - 1][i]$.
    - **Root Path:** Path prefix from source to $spur$.
    - **Edge Banning:** Ban any link $(spur, next)$ that appears in any previously accepted path in $A$ sharing the identical root path.
    - **Node Banning:** Ban all nodes in the root path prior to $spur$ to prevent loops and cycles.
    - **Spur Path Search:** Run Dijkstra on the temporary subgraph from $spur$ to destination.
    - If a spur path is found:
      - Total Candidate Path = Root Path + Spur Path.
      - If candidate path has not been seen before, insert into candidate heap $B$.
  - If $B$ is empty, break (no further loopless paths exist).
  - Extract the lowest-cost path from $B$ and append to $A$.

### Complexity Analysis
- For each of the $K$ paths, up to $V$ spur nodes are evaluated, each executing Dijkstra on a subgraph.
- **Total Time Complexity:** $\mathbf{O(K \cdot V \cdot (V + E) \log V)}$
- **Total Space Complexity:** $\mathbf{O(K \cdot V)}$

---

## 4. Graph Traversals: BFS and DFS (Connectivity Exploration)

Implemented in `com.cnro.algorithms.GraphTraversal`. Both traversals explore the **unweighted** connectivity structure of the graph — edge weights are deliberately ignored, because the question they answer is *"what is reachable from here, and in what order?"*, not *"what is cheapest?"*. Neighbours are explored in adjacency-list insertion order, so the visit order is deterministic for a given graph.

### 4.1 Breadth-First Search (BFS)
- **Procedure:** A FIFO queue (`ArrayDeque`) holds discovered routers. The source is marked visited and enqueued; repeatedly, the front router is dequeued, recorded in the visit order, and each of its not-yet-visited neighbours is marked, given the current router as its **parent**, and enqueued.
- **Property:** Routers are visited in non-decreasing **hop distance** from the source (level by level), and the parent map forms a BFS tree whose edges are all real graph connections.
- **Time Complexity:** $\mathbf{O(V + E)}$ — every vertex is enqueued once and every adjacency entry is scanned once.
- **Space Complexity:** $\mathbf{O(V)}$ — visited set, parent map, and queue.

### 4.2 Depth-First Search (DFS)
- **Procedure:** Recursive descent: visiting a router records it, then recurses into each unvisited neighbour in adjacency order, so one branch is followed to its end before backtracking. The discovering router is recorded as each node's parent, forming a DFS tree.
- **Property:** Produces the textbook preorder visit sequence; on a linear chain it returns the chain in order.
- **Time Complexity:** $\mathbf{O(V + E)}$.
- **Space Complexity:** $\mathbf{O(V)}$ — visited set, parent map, and the recursion stack (worst case $O(V)$ deep on a chain).

### 4.3 Disconnected Graphs
A traversal only reaches the source's connected component. `TraversalResult` therefore also reports the **unreached** routers (in graph order) and `isGraphConnected()`, which the Simulator displays explicitly — a disconnected network is demonstrated, not hidden. Both traversals are covered by `GraphTraversalTest` (11 tests), including exact visit orders on the sample network, the BFS level property, tree-edge validity, and disconnected-graph reporting.

---

## 5. Dynamic Graph Generation from Traceroute RTT

### The Scientific Distinction: RTT vs Link Latency
Traceroute measures Round-Trip Time (RTT) from the probe client to each hop $H_i$:

$$RTT(H_i) = t_{\text{forward}}(S \to H_i) + t_{\text{return}}(H_i \to S) + t_{\text{queuing}}$$

Consecutive RTT difference $\Delta RTT = RTT(H_{i+1}) - RTT(H_i)$ is an **estimated link cost**, not exact physical link latency, because:
1. Routing paths can be asymmetric (the return path from $H_{i+1}$ may differ from $H_i$).
2. Intermediate routers prioritize forwarding over ICMP generation, adding variable queuing jitter.

### Graph Construction Rules
1. **Node Generation:** A router vertex $H_i$ is instantiated only if hop $i$ responded with a valid IPv4 address.
2. **Strict Adjacency:** An undirected edge $(H_i, H_{i+1})$ is created **if and only if** both hop $i$ and hop $i+1$ responded.
3. **No Cross-Timeout Edges:** If hop $i$ timed out, CNRO **never** invents an edge between $H_{i-1}$ and $H_{i+1}$.
4. **Estimated Weight Formula:**
   $$\text{Weight}(H_i, H_{i+1}) = \max\left(0.5, \text{round}(RTT(H_{i+1}) - RTT(H_i), 2)\right)$$
   If $\Delta RTT \le 0$ due to network jitter, a floor cost of $1.0\text{ ms}$ is assigned.
