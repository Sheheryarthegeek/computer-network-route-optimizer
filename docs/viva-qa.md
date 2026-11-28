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
> **Answer:** In `DynamicGraphBuilder.java`, every hop that responded with a valid IPv4 address is instantiated as a `Router` vertex with an ID formatted as `H<hopNumber>` (e.g., `H1`, `H3`); the hop's IP address is stored on the router itself. Unresponsive/timed-out hops are excluded from graph nodes — but they are **not** deleted from the measurement: they stay in the hop table and the hops CSV as `TIMED_OUT`, and every responding hop after them is still parsed and graphed.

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

---

### Q18: Which numbers in CNRO are *measured* and which are *estimated*?
> **Answer:** Measured: each hop's round-trip time, because the OS `tracert`/`traceroute` tool reports the actual probe replies, and CNRO averages the (usually three) probes per hop. Estimated: the per-link edge weights in the live graph. Traceroute only gives the *cumulative* RTT to each hop, never the latency of an individual link, so CNRO derives a link weight as the RTT delta between consecutive hops, $\max(0.5, RTT_{i+1} - RTT_i)$, and labels it an estimate (Δ) in the UI. Router identities are likewise labelled by evidence: a PTR hostname is reported as resolved, a private/CGNAT address is classified by RFC range, and nothing is presented as a verified ISP router name.

---

### Q19: A router in the middle of a traceroute times out. What exactly does CNRO do?
> **Answer:** The silent hop is kept in the measurement as a hop with `responded = false` — it appears in the hop table and in the exported hops CSV as `TIMED_OUT`. Parsing continues, so every responding hop *after* the gap is still discovered (this is covered by `TracerouteDownstreamTest`). In the graph, the silent hop gets no vertex, and — critically — **no edge is drawn across the gap**: an edge is only created between two strictly consecutive *responding* hops, because claiming hop 1 connects directly to hop 3 would invent a link that was never observed.

---

### Q20: Why does the Live Network page show no alternative routes for a traceroute?
> **Answer:** Because a traceroute discovers exactly one linear chain of hops — a path graph. On a path graph there is mathematically only one simple path between the first and last hop, so Yen's algorithm correctly returns exactly one route, and CNRO shows exactly one. Inventing "alternatives" would mean claiming the internet offers detours that were never measured. Multiple paths are demonstrated honestly in **Simulation Mode**, where the topology is a mesh the user designs, and the UI keeps the two modes visually and logically separate.

---

### Q21: Explain Yen's algorithm in one minute — root path, spur node, banning.
> **Answer:** First run Dijkstra to get the shortest path $A_1$. To find the next path, walk along $A_1$ and treat each vertex in turn as a **spur node**. The part of $A_1$ before the spur node is the fixed **root path**. Temporarily ban (a) the next edge used by every previously accepted path that shares this root path, and (b) all root-path vertices except the spur node itself — this is what guarantees the result is *loopless* and different from earlier paths. Run Dijkstra from the spur node to the destination on the reduced graph; root path + spur path is a candidate. Push all candidates into a min-heap and accept the cheapest as the next path. Repeat until $k$ paths are accepted or the heap empties — the heap emptying early is exactly how the linear-graph case in Q20 ends with one route.

---

### Q22: Can CNRO change how your ISP routes your traffic?
> **Answer:** No — and the application never claims otherwise. CNRO is an *analysis and education* tool: it observes paths with the same traceroute mechanism built into the operating system, models them as graphs, and computes what the optimal path *would be* on the observed or simulated topology. Real forwarding decisions are made by ISP routers running OSPF/BGP, which no desktop application can override. The audit report and About page state this explicitly.

---

### Q23: BFS vs DFS — what differs, and what does each tell you about a network?
> **Answer:** Both explore connectivity in $O(V + E)$ time and $O(V)$ space, ignoring weights. **BFS** uses a FIFO queue and visits routers level by level, in non-decreasing hop distance from the source — so the first time BFS reaches a router, it has found the fewest-hops path to it. **DFS** uses recursion (an implicit stack) and follows one branch to its end before backtracking, producing a deep, tree-like exploration order. On CNRO's sample network from R1, BFS gives `R1 -> R2 -> R4 -> R5 -> R3` while DFS gives `R1 -> R2 -> R3 -> R5 -> R4` — same graph, same start, different orders, which is exactly the contrast the Simulator demonstrates with numbered badges on the canvas.

---

### Q24: Why do BFS and DFS ignore link weights when Dijkstra exists?
> **Answer:** They answer a different question. Traversals ask *"what is reachable, and in what order?"* — connectivity, not cost. Weight-based optimisation is Dijkstra's job (and Yen's for alternatives). Mixing weights into BFS/DFS would destroy their defining properties: BFS's level order is only guaranteed because every edge counts as one hop. CNRO keeps the three algorithm families separate and labels them as such; `GraphTraversalTest` even verifies that a 999-cost link is visited before a 0.5-cost link when adjacency order says so.

---

### Q25: How does CNRO demonstrate a disconnected network?
> **Answer:** Three ways, all in Simulation Mode. (1) Add a router and never connect it, or use **Remove Router / Remove Link** in the Simulator to cut an existing network apart. (2) Run BFS or DFS: the result lists the **unreached** routers by name and reports "Visited X of Y routers", because a traversal only covers the source's connected component. (3) Run Dijkstra to a router in another component: it returns `RouteResult.notFound` and the page displays "No path found" instead of crashing or inventing a route.
