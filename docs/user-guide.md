# CNRO User Guide & Operations Manual

Welcome to the **Computer Network Route Optimizer (CNRO)** operations manual. This guide walks you through every feature and workflow within the desktop application.

---

## 1. System Requirements & Launch

### Prerequisites
- Java JDK 21 LTS or newer.
- Windows 10/11, macOS, or Linux.
- Maven 3.8+ (or use the bundled `./mvnw` / `mvnw.cmd` wrapper).

### Launching the Application
Execute the following command in the project root directory:

```bash
# Windows
mvnw.cmd javafx:run

# Linux / macOS
./mvnw javafx:run
```

---

## 2. Navigation & User Interface

CNRO uses an enterprise dark NOC (Network Operations Center) theme with a responsive sidebar divided into two primary zones:

1. **OPERATIONS**
   - **Overview (`▦`)**: Global health dashboard, metric cards, topology preview, and quick route finder.
   - **Network Topology (`⌘`)**: Full interactive canvas with pan, zoom, node search, and element inspection.
   - **Route Planner (`⇄`)**: Dijkstra pathfinder with step-by-step link traversal breakdown.
   - **Alternative Routes (`⑂`)**: Yen's K-shortest paths comparison with percentage cost deltas.
   - **Live Network (`◎`)**: Real-time traceroute probe with live hop streaming and dynamic graph adoption.
   - **Route History (`◷`)**: Searchable and filterable history table reading from persistent CSV storage.
2. **ANALYSIS & SETTINGS**
   - **Network Analytics (`📈`)**: Graph density, average degree, and bottleneck link detection.
   - **Configuration (`⚙`)**: Probe timeout tuning and custom graph simulation builder.
   - **About & Viva Guide (`ℹ`)**: Project metadata and built-in academic viva defense cheat sheet.

---

## 3. Operations Walkthrough

### 3.1 Overview Dashboard
- Review total router count, link connection count, and active calculation statistics.
- Use the quick Route Planner directly on the dashboard to calculate the optimal path between any two routers.
- The interactive topology canvas dynamically illuminates the active route with a cyan glow.

### 3.2 Network Topology Explorer
- **Pan:** Click and drag anywhere on the canvas to move your viewpoint.
- **Zoom:** Use the mouse scroll wheel or click the `Zoom In` / `Zoom Out` buttons in the toolbar.
- **Reset:** Click `Reset View` to return the camera to the default centered view.
- **Inspect Node:** Click any router node (e.g. `R1`) to display its identifier, display name, degree, and list of incident connections.
- **Inspect Link:** Click any edge to view the source, destination, and estimated link weight.
- **Search:** Enter a router ID in the search box and click `Find` to inspect that node immediately.

### 3.3 Route Planner (Dijkstra)
1. Select an **Origin Router** from the dropdown.
2. Select a **Destination Router** from the dropdown.
3. Click **Execute Dijkstra Pathfinding**.
4. The system calculates the shortest path and displays:
   - Total route cost and hop count.
   - Sequential step-by-step link cards (e.g. `Hop 1: R1 ➔ R2 (Cost: 10.0)`).
   - Real-time visualization on the adjacent canvas.

### 3.4 Alternative Routes Comparison (Yen's Algorithm)
1. Choose an origin and destination node.
2. Select $K$ (number of alternative paths to discover, from 2 to 5).
3. Click **Compare Alternative Routes**.
4. View ranked cards:
   - **Best Route (Optimal):** Lowest-cost path.
   - **Alternative Routes:** Backup loopless paths ranked by total cost with a relative percentage increase indicator (`+XX.X%`).
5. Click **Highlight on Canvas** on any candidate card to visualize that backup path immediately.

### 3.5 Live Network Monitoring
1. Enter a destination IPv4 address or hostname (e.g. `1.1.1.1` or `cloudflare.com`), or select a preset from the dropdown.
2. Adjust `Max Hops` (default 15) and `Timeout` (default 1000 ms) if desired.
3. Click **Run Traceroute ⚡**.
4. **Real-Time Stream:** As each hop responds, it appears instantly in the hop data table and updates the dynamic topology canvas.
5. **Cancellation:** Click **Cancel ⏹** at any time to immediately abort a running probe.
6. **Adopt Topology:** Click **Adopt as Active Topology ⇄** to transfer the live discovered router topology directly into the Route Planner for Dijkstra optimization!
7. **Export:** Click **Export Hops (CSV)** to save the hop data to a spreadsheet.

### 3.6 Route History & Export
- Type in the search box to filter records dynamically by source, destination, algorithm, or timestamp.
- Select a record and click **Restore Selected Route ↩** to bring that route back onto the planner and canvas. The stored path is revalidated against the *currently active* topology and its cost is recomputed from the current link weights — if the routers or links no longer exist (for example the record came from a different topology), the restore is refused and the page tells you why.
- Click **Export to CSV 💾** to save your route calculation log to an RFC 4180-compliant CSV file.
- Click **Clear History 🗑** to purge local records.

### 3.7 Custom Network Simulator (Viva Mode)
Designed for live university project examinations and viva demonstrations:
1. Navigate to **Configuration (`⚙`)**.
2. **Add Routers:** Enter an ID (e.g. `R6`) and click `Add Router`.
3. **Connect Links:** Enter Source, Destination, and Weight (e.g. `12.5`), then click `Connect Link`.
4. Return to **Route Planner** or **Network Topology** to demonstrate Dijkstra and Yen's algorithm on your custom topology!
5. Click `Restore 5-Router Sample Network` at any time to revert to default data.
