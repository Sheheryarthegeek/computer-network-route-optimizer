# University Viva Examination & Project Defense Guide

**Student:** Sheheryar Ahmed Khan  
**Course:** Data Structures and Algorithms (DSA)  
**Semester:** 3rd Semester, BS Computer Science  
**Institution:** Salim Habib University  
**Project:** Computer Network Route Optimizer (CNRO)

---

## Technical Viva Questions & Answers

### Q1: What is a Graph in Data Structures?
> **Answer:** A graph $G = (V, E)$ is a non-linear data structure consisting of a finite set of vertices (or nodes) $V$ and a set of edges $E$ that connect pairs of vertices. Graphs can be directed (digraphs) or undirected, and weighted or unweighted.

---

### Q2: Why is a computer network represented as a graph?
> **Answer:** Computer networks naturally mirror graph topology. Network devices (routers, switches, autonomous systems, hosts) correspond to vertices ($V$), and physical transmission media (Ethernet cables, fiber-optic lines, microwave links) correspond to edges ($E$). Representing the network as a graph enables the application of graph algorithms—such as shortest path routing, minimum spanning trees, and maximum flow—to optimize routing efficiency and fault tolerance.

---

### Q3: What is an Adjacency List, and why did you choose it over an Adjacency Matrix?
> **Answer:** An Adjacency List represents a graph by storing a list of neighbors for every vertex. 
> We chose it because:
> 1. **Space Efficiency:** An adjacency matrix uses $O(V^2)$ memory, which is wasteful for computer networks where each router only connects to a few neighbors (sparse graph where $E \ll V^2$). The adjacency list uses only $O(V + E)$ space.
> 2. **Algorithmic Performance:** In Dijkstra's algorithm, exploring the incident edges of a vertex takes $O(\text{deg}(v))$ time with an adjacency list, compared to $O(V)$ in an adjacency matrix.

---

### Q4: What is a weighted edge, and what does the weight represent in CNRO?
> **Answer:** A weighted edge assigns a numerical value (weight) $w(u, v)$ to the connection between nodes $u$ and $v$. In CNRO:
> - In the **Sample Network**, weights represent simulated transmission latency/cost in milliseconds.
> - In the **Live Network**, weights represent estimated link latency derived from incremental Round-Trip Time (RTT) deltas between adjacent responding hops.

---

### Q5: Why did you choose Dijkstra's algorithm for route calculation?
> **Answer:** Dijkstra's algorithm is the industry standard for Single-Source Shortest Path (SSSP) on networks with non-negative edge weights. Protocols like OSPF (Open Shortest Path First) and IS-IS directly use Dijkstra's algorithm. It guarantees the mathematically optimal path in $O((V + E) \log V)$ time when implemented with a min-priority queue.

---

### Q6: How does a PriorityQueue work, and how does it optimize Dijkstra?
> **Answer:** A PriorityQueue is an abstract data type where each element has an associated priority, commonly implemented using a Binary Min-Heap. In Dijkstra's algorithm, the priority queue orders unvisited vertices by their tentative distance from the source. Extracting the minimum-distance vertex takes $O(\log V)$ instead of the $O(V)$ required by an unsorted array, reducing overall time complexity from $O(V^2)$ to $O((V + E) \log V)$.

---

### Q7: What is the exact Time and Space Complexity of your Dijkstra implementation?
> **Answer:**
> - **Time Complexity:** $O((V + E) \log V)$. There are at most $V$ `poll()` operations (each $O(\log V)$) and at most $E$ distance updates/insertions (each $O(\log V)$).
> - **Space Complexity:** $O(V)$ auxiliary space to maintain the distance map, predecessor map, and priority queue.

---

### Q8: What is Yen's K-Shortest Loopless Paths algorithm?
> **Answer:** Yen's algorithm computes up to $K$ alternative shortest paths ordered by ascending cost without any cycles (loopless). It operates by taking previously accepted paths and systematically branching off at each vertex (designated as a "spur node"). By banning edges used by preceding routes with the same prefix and banning root nodes to prevent cycles, it runs Dijkstra on temporary subgraphs to generate candidate paths, selecting the best candidate using a min-heap.

---

### Q9: What is a Traceroute, and how does it work under the hood?
> **Answer:** Traceroute is a network diagnostic tool that maps the path packets take to reach a destination. It sends packets with incrementing IP Time-to-Live (TTL) values starting at 1. When router $i$ receives a packet with $\text{TTL}=1$, it decrements TTL to 0, discards the packet, and sends back an ICMP "Time Exceeded" message (Type 11), thereby revealing the router's IP address and round-trip time.

---

### Q10: Why do some intermediate hops time out during traceroute?
> **Answer:** A timeout ("* * * Request timed out") occurs when a router declines to respond with an ICMP Time Exceeded packet. This is common because:
> 1. Network administrators frequently configure firewalls or rate-limiting on ICMP packets for security and CPU protection.
> 2. Asymmetric routing where return packets are dropped or filtered.
> A timeout does **not** indicate a broken connection if downstream hops continue to respond.

---

### Q11: What is Round-Trip Time (RTT), and how does it differ from physical link latency?
> **Answer:**
> - **RTT (Round-Trip Time):** The total cumulative time taken for a packet to travel from the source host to a remote router and for the response to return to the source.
> - **Link Latency:** The one-way propagation and transmission delay across a single wire or fiber link between two directly adjacent routers.
> - **Difference:** Traceroute measures cumulative end-to-end RTT from the client. The difference between consecutive hops ($RTT_{i+1} - RTT_i$) is an **estimated link cost**, not exact physical latency, due to asymmetric routing, return path variance, and queuing delays.

---

### Q12: How are measured traceroute hops converted into graph nodes?
> **Answer:** In `DynamicGraphBuilder.java`, every hop that responded with a valid IPv4 address is instantiated as a `Router` vertex with an ID formatted as `H<hopNumber>_<IP>` (e.g., `H1_192_168_1_1`). Unresponsive/timed-out hops are excluded from graph nodes.

---

### Q13: How are graph edges created in the dynamic live topology?
> **Answer:** An undirected edge is created between hop $i$ and hop $i+1$ **if and only if both hops responded and are strictly consecutive in hop sequence**. If hop 2 timed out between hop 1 and hop 3, CNRO **never** invents an edge across the gap. The edge weight is assigned as the positive RTT delta ($\max(0.5, RTT_{i+1} - RTT_i)$).

---

### Q14: How are alternative routes visualized and highlighted on the topology?
> **Answer:** The `TopologyCanvas` component inspects the active `RouteResult`. It extracts the sequence of adjacent router pairs into an active edge set. During rendering, active edges are stroked with a high-intensity cyan glow effect (`javafx.scene.effect.Glow`), active nodes receive an animated cyan pulse ring, and unselected background links are muted to `#26384F`.

---

### Q15: What happens when a destination router is unreachable?
> **Answer:** In `Dijkstra.java`, if the destination vertex's tentative distance remains positive infinity ($\infty$) after the priority queue empties, the destination belongs to a disconnected graph component. Dijkstra immediately returns `RouteResult.notFound("Dijkstra")`, and the UI displays a clean notification without crashing.

---

### Q16: How does CNRO guarantee that the UI never freezes during live traceroutes?
> **Answer:** CNRO runs all operating system network probes asynchronously using JavaFX's `Task<T>` executed on a separate daemon background thread (`CNRO-Traceroute-Worker`). Hop discovery callbacks use `Platform.runLater()` to safely dispatch UI table and canvas updates to the JavaFX Application Thread.

---

### Q17: How is route calculation history persisted across sessions?
> **Answer:** Through `LocalStorage.java`, which serializes `RouteRecord` objects to an RFC 4180-compliant CSV file located at `~/.cnro/route_history.csv`. This avoids the unnecessary overhead of an external SQL database while guaranteeing full persistence across restarts.
