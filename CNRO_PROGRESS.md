# CNRO Completion — Progress Log

Branch: `muse/cnro-completion` (from `main` @ `c0053fe`)
Started: 2026-11-28 by Muse (Sheheryar's assistant), continuing the redesign
work previously done in Cursor/Antigravity (commit `c0053fe`).

This file is the continuity record: architecture, what already worked, what
was broken, what this branch changes, build/test evidence, known limitations,
and the exact next actions if execution is interrupted.

---

## 1. Current architecture

- **Stack:** Java 21, JavaFX 21.0.5, Maven (wrapper, Maven 3.10.2), JUnit 5.11.4.
- **Entry point:** `com.cnro.App` — JavaFX dashboard, sidebar navigation,
  pages cached in a map, topbar with mode pill (SIMULATION vs LIVE PROBE),
  environment pill, theme toggle.
- **Packages:**
  - `model` — `Router`, `Connection` (undirected weighted edge), `RouteRecord`.
  - `graph` — `NetworkGraph` (adjacency-list undirected weighted graph),
    `DynamicGraphBuilder` (builds a graph from traceroute hops; only strictly
    consecutive *responding* hops are linked; edge weight = RTT delta with a
    0.5 ms floor — an **estimate**, labelled as such).
  - `algorithms` — `Dijkstra` (PQ-based SSSP), `AlternativeRoutes`
    (Yen's K-shortest loopless paths), `RouteResult`.
  - `network` — `TracerouteMonitor` (OS `tracert`/`traceroute` subprocess,
    streaming line parser), `PingMonitor`, `NetworkMeasurement` (+ `Hop`),
    `IpClassifier`/`IpClassification` (RFC 1918/6598/1122/3927 + public/IPv6),
    `IpIntelligence`/`IpIntelligenceService` (async reverse-DNS PTR + small
    built-in ASN prefix table; lookups suppressed for private/internal IPs),
    `NetworkInfo` (local interfaces).
  - `service` — `RouteService` (active graph + mode, route calculation,
    history persistence, change listeners), `SimulationTopologyService`
    (presets: Sample 5-node, Campus Backbone, Enterprise WAN, Mesh K4;
    topology import/export in a sectioned text format),
    `ExportService` (routes CSV, hops CSV, text audit report).
  - `storage` — `LocalStorage` (CSV route history + settings under `~/.cnro`).
  - `config` — `AppConfig` (default target, max hops, timeout, ping count,
    cost model, theme; persisted via `LocalStorage`).
  - `ui` — `ThemeManager` (dark/light stylesheets), `ui.components.TopologyCanvas`
    (pan/zoom canvas visualizer), `ui.pages.*` (Overview, Topology,
    RoutePlanner, AlternativeRoutes, LiveNetwork, NetworkSimulator,
    NetworkAnalytics, RouteHistory, Configuration, About).
- **Modes stay distinct:** `RouteService.NetworkMode` = SIMULATION vs
  LIVE_PROBE; the live graph is only adopted into the planner when the user
  clicks "Adopt as Active Topology". A linear traceroute path has no
  alternative routes and the app never claims to change ISP routing.

## 2. Existing completed features (verified by code inspection, pre-existing)

- Dijkstra + Yen implementations with unit tests (incl. loopless property,
  k=1, k > available paths, unreachable, invalid args).
- Traceroute parsing incl. `<1 ms`, multi-probe averaging, timeout lines;
  timeouts are kept as hops (responded=false) — downstream hops preserved.
- DynamicGraphBuilder never invents edges across a timeout gap.
- IP classification + PTR resolution with private-IP suppression.
- Route history persistence (CSV) with round-trip tests; topology
  import/export; CSV exports; audit report generation.
- Preset topologies, editable simulation sandbox, canvas visualizer with
  pan/zoom/selection, dark/light themes, configuration page.

## 3. Defects found in audit (fixed on this branch — see §4)

1. **Theme toggle broken:** `ThemeManager.toggleTheme()` / `setTheme(Theme)`
   never re-apply stylesheets to the live `Scene` (only the button label
   changed). Affects topbar toggle and Configuration page.
2. **PingMonitor Windows-only:** used `ping -n 4 -w 1500` and Windows
   output patterns ("Received =", "Average ="); on Linux/macOS the flags
   and output format differ, so measurements silently failed there.
3. **IpIntelligenceService PTR stalls:** reverse-DNS tasks submit a nested
   task to the *same* fixed 4-thread pool and block on it — under load all
   workers can wait on queued inner tasks, so PTR lookups time out
   spuriously (1.5 s) and hostnames stay unresolved.
4. **Live page canvas edges missing for private hops:** `findHopIndex`
   matched connections by router *name*, but friendly labels for private
   hops ("Default Gateway (Hop 1)", "Internal Router (Hop N)", CGNAT)
   contain no IP, so edges touching them never rendered.
5. **Configuration not wired to Live page:** Live page defaults were
   hardcoded (`1.1.1.1`, 15 hops, 1000 ms); `AppConfig` values were saved
   but never applied there. ConfigurationPage also used its own AppConfig
   instance instead of the shared one.
6. **Alternative Routes "K" selector ignored:** the page offers a K combo
   but `RouteService.calculateRoute` always computed k=3.
7. **Route History "restore" was cosmetic:** selecting a row only changed
   a label; the hint text promised restore/visualize that never happened.
8. **Simulator export mislabeled "JSON":** buttons/file filter say JSON,
   the actual format is the sectioned text format (`.txt`-style content).
9. **Hardcoded dark colors** in RoutePlanner step rows and
   AlternativeRoutes cards render wrongly in the light theme.
10. `RouteService.addModeChangeListener` was an empty stub (App registers
    a listener that could never fire). Mode changes do fire graph-change
    notifications; the stub is now implemented properly.

## 4. Changes made on this branch

- `2053dbc` — `CNRO_PROGRESS.md` created (this file).
- `79679d7` — **Batch 1:** ThemeManager now remembers the last themed Scene
  and re-applies stylesheets on theme toggle (§3.1). PingMonitor rewritten
  cross-platform: Windows `-n/-w`, Linux `-c/-W` seconds, macOS `-c/-W` ms;
  static `parsePingOutput` handles both output dialects; targets starting
  with `-` are rejected (§3.2). IpIntelligenceService PTR lookups moved to
  a dedicated cached executor so the fixed worker pool can no longer stall
  waiting on its own sub-tasks (§3.3).
- `7288a08` + `1a30dfc` — **Batch 2:** Live page canvas resolves hops by
  router ID (`H<hopNumber>`) with IP fallback, so edges touching
  private/CGNAT hops draw again (§3.4). AppConfig is now shared: the Live
  page's probe defaults (target, max hops, timeout) come from the saved
  configuration, and ConfigurationPage edits the same instance (§3.5).
- `0012234` — **Batch 3:** RouteService `calculateRoute(src, dst, k)` —
  the Alternative Routes K selector (2–5) is honoured, clamped to 1–10
  (§3.6). Mode-change listeners are real (fired from `setGraph` only on an
  actual mode change) (§3.10). Route History "Restore Selected Route"
  genuinely restores: the stored path is revalidated against the current
  graph and its cost recomputed from current edge weights; foreign or
  broken paths are refused with feedback (§3.7).
- `e4c5b3d` — **Batch 4:** Hardcoded dark-theme colors in Route Planner
  step rows/metrics, Alternative Routes cards, Overview route cards,
  About Q&A panes, and the Analytics report area replaced by theme-aware
  CSS classes defined in both `theme-dark.css` and `theme-light.css`
  (§3.9). Simulator Export/Import relabelled from "JSON" to the honest
  "CNRO Topology" text format (`.txt`) (§3.8).
- `5a82582` — **Tests + parser fix:** 32 new tests (see §5). Writing them
  exposed a real PingMonitor bug — the per-reply fallback was gated on
  `received > 0`, making its `received == 0` recovery branch unreachable,
  so truncated ping output with visible replies reported "unreachable".
  Fixed.
- Environment only (not in repo): Temurin JDK 21 installed in the sandbox;
  local Maven repository pre-populated from Maven Central via curl.

## 5. Build & test results

Environment note: this sandbox blocks direct TCP from Java processes
(Muse permission `other_tcp` = Deny), so Maven runs fully offline
(`./mvnw -o -Dmaven.repo.local=...`) against a local repository populated
with the exact artifacts from Maven Central. On Sheheryar's Windows
machine a normal online `./mvnw clean test` works unchanged.

- **Baseline (unmodified `c0053fe`), 2026-11-28:** `clean test` →
  BUILD SUCCESS. **43 tests run, 0 failures, 0 errors, 0 skipped**
  (AlternativeRoutes 6, Dijkstra 5, DynamicGraphBuilder 4, NetworkGraph 11,
  IpClassifier 6, TracerouteMonitor 6, SimulationTopologyService 3,
  LocalStorage 2). All 40 main source files compile cleanly.
- **Final (this branch, after `5a82582`), 2026-11-28:** `clean test` →
  BUILD SUCCESS. **75 tests run, 0 failures, 0 errors, 0 skipped** —
  the 43 baseline tests plus 32 new: PingMonitorTest 7,
  TracerouteDownstreamTest 4, YenLinearTopologyTest 3, RouteServiceTest 8,
  AppConfigTest 4, ExportServiceTest 6. `package -DskipTests` →
  BUILD SUCCESS, producing
  `target/computer-network-route-optimizer-2.0.0.jar`.

## 6. Known limitations

- JavaFX UI cannot be visually verified in this headless Linux sandbox;
  final visual check is on the user's Windows machine (screenshots).
- Live traceroute depends on the OS `tracert`/`traceroute` binary.
- Edge weights in live mode are RTT-delta **estimates**, not measured
  per-link latencies; the UI labels them Δ (delta) accordingly.
- The built-in ASN table covers a few well-known anycast prefixes only;
  everything else relies on PTR hostname inference and is labelled as such.

## 7. Exact next actions if interrupted

Implementation, tests, and docs are complete on this branch.

1. ~~Push `muse/cnro-completion` to GitHub~~ — **DONE 2026-11-28.**
   The branch was created from `main` @ `c0053fe` and the completed tree
   pushed via the GitHub connector as snapshot commit
   `8d1d4a7d93d18f07112f27256066887b03b00668` (the connector's
   `push_files` creates one snapshot commit; the granular 8-commit
   history — `2053dbc`, `79679d7`, `7288a08`, `1a30dfc`, `0012234`,
   `e4c5b3d`, `5a82582`, `6e2e49b` — is preserved in the local clone at
   `~/workspace/cnro`). `main` was never touched. Remaining:
2. On Sheheryar's Windows machine: `mvnw.cmd clean javafx:run` (or run the
   packaged jar), exercise the theme toggle, a live traceroute, K=2 vs
   K=5 alternatives, and History restore; send screenshots back for any
   final visual adjustments.
3. To re-verify the build in this sandbox:
   `source ~/workspace/tools/java-env.sh && ./mvnw -o clean test`
   from `~/workspace/cnro`; expect 75 tests, BUILD SUCCESS (§5).

## 8. Proposal compliance audit (2026-11-28, second session)

Sheheryar supplied the original university proposal (14 requirements)
and asked for a source-level audit, then immediate implementation of
anything missing. Full table: `docs/proposal-compliance.md`.

**Audit findings (verified against source, not docs):**
- Requirements 1–5, 8–11, 13: COMPLETE with class/method/UI/test
  evidence.
- Requirements 6 & 7 (BFS / DFS): **MISSING entirely** — a full-text
  search of `src/` found zero BFS/DFS code, UI, or tests. Dijkstra and
  Yen existing had masked the gap.
- Requirement 12: PARTIALLY COMPLETE — unreachable handling existed,
  but `removeRouter`/`removeConnection` had no UI caller, so a user
  could not disconnect a node.
- Requirement 14: PARTIALLY COMPLETE — complexity docs covered graph,
  Dijkstra, and Yen only.

**Implemented (`e1c9bc4`):**
- `algorithms/GraphTraversal.java`: BFS (FIFO queue) and DFS (recursive
  preorder), adjacency-order deterministic; `TraversalResult` carries
  visit order, parent tree, unreached router list, connectivity flag.
  O(V+E) time / O(V) space each; weights deliberately ignored.
- `TopologyCanvas`: `setTraversalHighlight` — sky-blue tree edges and
  numbered visit-step badges on visited routers.
- `NetworkSimulatorPage`: new "Graph Traversals (BFS / DFS)" card
  (start combo, Run BFS / Run DFS, printed order + unreached list),
  plus **Remove Router** and **Remove Link** controls. Traversals are
  wired ONLY in Simulation Mode; Live Mode untouched.
- Tests: `GraphTraversalTest` — 11 tests, all passing (exact orders
  BFS R1→R2→R4→R5→R3 and DFS R1→R2→R3→R5→R4 on the sample network,
  BFS level property, tree-edge validity, disconnected reporting,
  weight-independence). Suite total: **86 tests**.
- Docs: `docs/proposal-compliance.md` (this audit),
  `docs/algorithms.md` §4 (BFS/DFS + complexity), user-guide §3.7
  rewritten to the real Simulator page (it previously described a
  stale Configuration-page flow), viva Q23–Q25, testing.md §2.12,
  README feature §3 + test count 86.

## 9. Windows distribution packaging (2026-11-28, third session)

Goal: `CNRO-Setup.exe` — a standalone installer so teammates need no
JDK/Maven/JavaFX. **jpackage can only build a Windows installer on
Windows** (it drives the WiX Toolset), so this session delivered the
complete, validated packaging setup plus docs; the .exe itself is
generated by running one script on Sheheryar's Windows laptop.

**Inspection findings:** non-modular app (no module-info.java),
`com.cnro.App extends Application`, version 2.0.0 (pom.xml), JavaFX
21.0.5, CSS in src/main/resources/css (bundled into the jar), no icon
existed anywhere in the repo.

**Delivered:**
- `packaging/package-windows.bat` — one-command build: prerequisite
  checks (JDK 21, jpackage, WiX candle.exe), `mvnw clean package`
  (tests included), staging, jpackage `--type exe`, rename of the
  output to `dist\CNRO-Setup.exe`. Installer options: product name
  "Computer Network Route Optimizer", version 2.0.0, desktop shortcut
  (--win-shortcut), Start Menu group CNRO, directory chooser,
  per-user install (no admin).
- Packaging recipe for a non-modular JavaFX app: app jar alone in
  --input (classpath); JavaFX as named modules in the runtime image
  via --module-path + --add-modules javafx.controls. **Trap found by
  testing:** copy-dependencies stages BOTH plain and platform JavaFX
  jars; both on the module path crash jlink with duplicate-module
  errors, so the script filters only `javafx-*-win.jar` into
  target\javafx.
- `packaging/cnro.ico` (+ .png): new icon drawn to match the app
  theme (navy rounded square, cyan router nodes, emerald route).
  GitHub snapshot pushes are text-only, so the repo also carries
  `packaging/cnro.ico.base64` (round-trip hash-verified) and the .bat
  rebuilds cnro.ico via Windows' built-in certutil when the .ico is
  absent. The binary .ico/.png exist in the local clone.
- `docs/packaging-windows.md` — prerequisites (JDK 21 + **WiX 3.x**;
  WiX 4/5 unsupported by JDK 21 jpackage), exact build steps, what the
  installer does, a full Windows testing checklist (launch, themes,
  all 10 pages, BFS/DFS, Dijkstra/Yen, config/history persistence,
  live tracert on Windows, uninstall), and troubleshooting
  (SmartScreen unsigned warning, ICMP blocking, version bumps).

**Validation performed in this Linux sandbox** (identical staging and
jpackage options, --type app-image with Linux jars): clean package
build (86 tests pass, jar contains all CSS), staging + duplicate-jar
filter reproduced and handled, jpackage app-image produced with the
JavaFX modules resolved and correct launcher config, and the packaged
launcher executed under Xvfb — JVM starts and the JavaFX toolkit
begins initialising (native glass library loads). The full GUI could
not open here: the sandbox lacks X11 system libraries (libXtst) — a
sandbox gap, not a packaging defect. The WiX .exe generation and the
installed-app experience can only be verified on Windows, per the
checklist in docs/packaging-windows.md §4. No application source code
was changed for packaging.

**Validation addendum (same day, 15:52 PKT):** after the sandbox's
X11 libraries finished installing, the packaged Linux app-image was
relaunched under Xvfb and **visually verified via screenshot**: the
Overview page renders fully in the dark theme (CSS loaded from the
packaged jar), sidebar lists all 10 pages, sample network shows
5 routers / 7 links, topology canvas draws the weighted graph.
Screenshot kept outside the repo at
~/workspace/cnro-packaging-check/packaged-app-overview.png. This
upgrades the earlier "toolkit begins initialising" result; the WiX
.exe generation and installed-app checks remain Windows-only (§4
checklist in docs/packaging-windows.md).

## 10. Yen's algorithm removal (2026-12-02)

At Sheheryar's request ("Sirf Yen remove karo, baqi sab rehne do"),
Yen's K-shortest paths and everything exclusively tied to it were
removed; all other features (Live Network Mode, Analytics, History,
Exports, Configuration) were kept unchanged.

**Removed:**
- `algorithms/AlternativeRoutes.java` (Yen implementation) and the
  stray `com.cnro.AlternativeRoutesTest` main-class demo.
- `ui/pages/AlternativeRoutesPage.java`; sidebar entry and page
  registration in `App.java` (sidebar now has 9 pages).
- Overview page's "Alternative Routes (Yen's Algorithm)" panel.
- `RouteService`: `AlternativeRoutes` field, `currentAlternatives`,
  `DEFAULT_ALTERNATIVES_K` / `MAX_ALTERNATIVES_K`, the
  `calculateRoute(src, dst, k)` overload, and
  `getCurrentAlternatives()`. `calculateRoute(src, dst)` now runs
  Dijkstra only.
- About page Yen Q&A pane (remaining panes renumbered).
- Tests: `AlternativeRoutesTest` (6), `YenLinearTopologyTest` (3),
  and the two K-plumbing tests in `RouteServiceTest`;
  `SimulationTopologyServiceTest` now asserts Dijkstra routability
  instead of Yen path counts.
- Docs: README, algorithms.md, architecture.md, user-guide.md,
  viva-qa.md (Yen questions removed, rest renumbered to Q1–Q22),
  testing.md, packaging-windows.md, and proposal-compliance.md
  cleaned of Yen as a current feature (proposal-compliance keeps a
  dated note, since its audit table is a historical record).

**Verification:** `mvnw -o clean test` → **75 tests, 0 failures**
(86 − 11 Yen-related tests). A full-text search of `src/` for
"Yen" / "AlternativeRoutes" returns no matches.

## 11. Branch rename (2026-12-02)

At Sheheryar's request, the working branch was renamed from
`muse/cnro-completion` to `feature/cnro-final` (locally and on
GitHub) so the branch name reads as a normal project branch.
All commits and content are unchanged by the rename; `main`
remains untouched.

## 12. Proposal-scope reduction: Live / Analytics / Configuration removed (2026-12-02)

Sheheryar supplied the approved DSA project proposal
(`DSA_project_proposal.docx`, team: Sheheryar F25CSC043, Hamna
F25CSC040, Arham F25CSC042). The proposal covers only Graphs, BFS,
DFS and Dijkstra on a user-defined simulated network, and explicitly
excludes real devices, live internet routing and production
monitoring. At his instruction, everything outside that scope that
the team could not be expected to explain in the viva was removed,
so the project can be finalized as proposed:

- **Live Network mode removed entirely:** `LiveNetworkPage`, the
  whole `network/` package (TracerouteMonitor, PingMonitor,
  IpClassifier/IpClassification, IpIntelligence/IpIntelligenceService,
  NetworkInfo, NetworkMeasurement), `DynamicGraphBuilder`, the stray
  live demo mains, and their 27 tests. `Router` no longer carries
  IpIntelligence; the Topology inspector now shows simulation fields
  only.
- **Network Analytics page removed** (density/bottleneck reporting
  was never in the proposal).
- **Configuration page removed.** `AppConfig` now persists only the
  UI theme; the `NetworkMode` enum and mode listeners were removed
  from `RouteService` (single simulation mode; `setGraph` is 2-arg).
- **Kept at Sheheryar's explicit instruction:** Route History and
  CSV export / audit report. `ExportService` keeps routes-CSV and
  the audit report (graph metrics + links + route analysis); the
  traceroute-hops CSV and the live-probe report section were removed
  with the Live feature.
- About page now has 3 viva panes (graph, adjacency list, Dijkstra);
  docs and README rewritten to the 6-page simulation-only project
  (viva-qa renumbered to Q1–Q14).

**Verification:** `mvnw -o clean test` → **44 tests, 0 failures**
(75 − 27 live tests − 1 AppConfig clamping − 2 export live tests
− 1 mode-listener test). Full-text search of `src/` for the removed
features returns no matches outside two historical comments.
