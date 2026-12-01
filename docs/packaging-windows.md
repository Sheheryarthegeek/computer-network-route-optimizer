# Windows Packaging — CNRO-Setup.exe

How to build the standalone Windows installer for the Computer Network
Route Optimizer, what it contains, and how to test it.

**End users (teammates) need nothing installed** — no JDK, no Maven, no
JavaFX, no IDE. They run `CNRO-Setup.exe`, follow the wizard, and launch
"Computer Network Route Optimizer" from the desktop shortcut or Start
Menu like any other Windows app. The installer bundles a private
Java 21 runtime and the JavaFX 21 modules inside the application.

> **Why the installer must be built on Windows:** `jpackage` uses the
> host OS's native packaging tools. A Windows `.exe` installer can only
> be produced on Windows (it needs the WiX Toolset); a Linux machine can
> only produce Linux packages. The build script in this repo is
> therefore a Windows script, and the packaging *configuration* (staging
> layout, module path, jpackage options) was validated on Linux by
> building the equivalent app-image with the identical options.

---

## 1. Build-machine prerequisites

Only the person **building** the installer needs these:

| Prerequisite | Version | Notes |
|---|---|---|
| Windows | 10 or 11 (64-bit) | The build machine should match the target platform |
| JDK | **21** (full JDK, e.g. Temurin 21) | Must include `jpackage` and `jlink` — a JRE is not enough. `java` and `jpackage` must be on `PATH` |
| WiX Toolset | **3.x** (3.14 recommended) | Download from <https://wixtoolset.org/releases/>. Provides `candle.exe`/`light.exe`, which jpackage `--type exe` requires. **WiX 4/5 are not supported by jpackage in JDK 21** |
| Internet | First build only | Maven downloads dependencies into `%USERPROFILE%\.m2`; later builds reuse the cache |

Maven itself does **not** need to be installed — the project ships the
Maven Wrapper (`mvnw.cmd`).

## 2. Build the installer (one command)

From the project root:

```bat
packaging\package-windows.bat
```

The script performs, in order:

1. **Prerequisite checks** — verifies Java 21, `jpackage`, and WiX
   (`candle.exe`) and stops with a clear message if anything is missing.
2. **Clean build** — `mvnw.cmd -B clean package`, which also runs the
   full JUnit suite (75 tests). A failing build never gets packaged.
3. **Staging**
   - `target\input\` — the application jar only
     (`computer-network-route-optimizer-2.0.0.jar`, version from
     `pom.xml`).
   - `target\libs\` — all runtime dependencies via
     `maven-dependency-plugin:copy-dependencies`. This contains both the
     plain JavaFX jars and the `javafx-*-win.jar` platform jars.
   - `target\javafx\` — **only** the `javafx-*-win.jar` files. This
     filtering matters: putting both variants on the jlink module path
     fails with `duplicate module javafx.controls`. The win jars carry
     the JavaFX native libraries (glass, prism, media natives).
4. **jpackage** — builds a custom runtime image (JRE + `javafx.controls`
   module and its transitive `javafx.graphics`/`javafx.base`) and the
   WiX-based `.exe` installer.
5. **Rename** — jpackage names the output
   `Computer Network Route Optimizer-2.0.0.exe`; the script renames it
   to **`dist\CNRO-Setup.exe`**.

Key jpackage options used (see the script for the full command):

```text
--type exe
--name "Computer Network Route Optimizer"
--app-version 2.0.0
--input target\input --main-jar computer-network-route-optimizer-2.0.0.jar
--main-class com.cnro.App
--module-path target\javafx --add-modules javafx.controls
--icon packaging\cnro.ico
--win-dir-chooser        (user may choose the install folder)
--win-menu --win-menu-group "CNRO"   (Start Menu entry)
--win-shortcut           (desktop shortcut)
--win-per-user-install   (installs per-user, no admin rights needed)
```

### Why the module path instead of the classpath?

CNRO is a **non-modular** application (no `module-info.java`) whose main
class extends `javafx.application.Application`. If JavaFX jars sit on
the plain classpath, the JavaFX launcher aborts with *"JavaFX runtime
components are missing"*. The recipe used here — app jar on the
classpath via `--input`, JavaFX as **named modules inside the runtime
image** via `--module-path` + `--add-modules` — is the standard
jpackage approach for non-modular JavaFX apps and launches cleanly.
No application source code was changed for packaging.

## 3. What the installer does on a teammate's PC

- Installs to a per-user location (default under
  `%LOCALAPPDATA%\Programs\...`, changeable via the directory chooser);
  **no administrator rights required**.
- Creates a **desktop shortcut** and a **Start Menu** entry in the
  `CNRO` group, both named *Computer Network Route Optimizer*, with the
  CNRO icon (`packaging\cnro.ico`).
- The installed folder contains the app jar, the bundled runtime image,
  and the native launcher `.exe`. Nothing is added to the system `PATH`
  and no shared Java installation is touched.
- Uninstall works through Windows **Settings → Apps** like a normal
  application.
- App data (settings + route history) is stored per user in
  `%USERPROFILE%\.cnro\` (`settings.properties`, `route_history.csv`) —
  it survives reinstalls and is not removed by uninstalling.

## 4. Testing checklist (on a real Windows machine)

Run through this after installing from `CNRO-Setup.exe` — ideally on a
PC (or VM) with **no Java installed**, which is the exact teammate
scenario:

- [ ] Installer runs to completion; no JDK/Maven prompts appear.
- [ ] Desktop shortcut and Start Menu entry exist and launch the app.
- [ ] **Launch & styles:** the dashboard opens; dark theme renders
      correctly (stylesheets `dashboard.css`, `theme-dark.css` load from
      inside the jar). Toggle the theme — the whole window switches to
      light and back.
- [ ] **Navigation:** open all 9 pages from the sidebar (Overview,
      Topology, Route Planner, Live Network,
      Simulator, Analytics, History, Configuration, About) — no blank
      pages or freezes.
- [ ] **Simulation Mode → BFS/DFS:** open *Network Simulator*, pick a
      start router, run **BFS** and **DFS**; the visit order prints and
      numbered step badges appear on the canvas.
- [ ] **Simulation Mode → Dijkstra:** *Solve Shortest Path* shows
      the optimal path and total cost; use **Remove Link** to cut a
      connection and confirm "No path found" for a disconnected pair.
- [ ] **Configuration & history:** change a setting on the
      *Configuration* page (e.g. default probe target), restart the app,
      and confirm it persisted; run a route calculation and confirm it
      appears on the *Route History* page and survives a restart.
- [ ] **Live Network Mode (Windows):** run a traceroute to `1.1.1.1`.
      It uses the built-in Windows `tracert.exe`; hops stream into the
      table, timed-out hops show as timed out, and downstream hops still
      appear. Also run a ping measurement. (Requires an internet
      connection; some corporate/school networks block ICMP — try a
      phone hotspot if every hop times out.)
- [ ] **Uninstall:** remove via Settings → Apps; shortcuts disappear.

## 5. Windows-specific notes & troubleshooting

- **SmartScreen warning:** the installer is unsigned, so Windows may
  show *"Windows protected your PC"*. Click **More info → Run anyway**.
  This is expected for a self-built university project; a code-signing
  certificate would remove it but is not required.
- **`candle.exe` not found:** WiX 3.x is missing or its `bin` folder is
  not on `PATH`. Install WiX 3.14 and reopen the terminal. (WiX 4/5 do
  not work with JDK 21's jpackage.)
- **`duplicate module javafx.*`:** the module path contains both plain
  and `-win` JavaFX jars. The script already filters into
  `target\javafx\`; if you run jpackage manually, keep that filter.
- **App doesn't start on a teammate's PC:** have them launch the
  installed `.exe` from a terminal once and note any error; also check
  `%USERPROFILE%\.cnro\` can be created (heavily locked-down school PCs
  sometimes restrict the profile folder).
- **Every traceroute hop times out:** the network is blocking ICMP/UDP
  probes (common on campus networks). The app is fine — test on a home
  network or hotspot. Simulation Mode works fully offline regardless.
- **Version bumps:** if `pom.xml` `<version>` changes, update
  `APP_VERSION` at the top of `package-windows.bat` to match (the jar
  file name depends on it).
- **Installer size:** expect roughly 60–90 MB (bundled runtime + JavaFX
  natives). That is normal for a self-contained JavaFX distribution.

## 6. What was validated without a Windows machine

Validated in the Linux sandbox (JDK 21.0.13, jpackage 21) using the
**identical staging layout and jpackage options**, with `--type
app-image` and the Linux platform jars:

- `mvn clean package` → 75 tests pass, application jar builds; the jar
  contains all three CSS stylesheets and the full class tree.
- `copy-dependencies` staging works, and the plain-vs-platform jar
  duplication described in §2 was reproduced and is handled by the
  script's filter step.
- `jpackage` produced a working app-image: bundled runtime with the
  `javafx.controls` module resolved, correct launcher configuration
  (`app.mainclass=com.cnro.App`), app icon applied.
- The packaged launcher was executed under a virtual display (Xvfb)
  and **visually verified**: the app window opens on the Overview page
  with the dark theme fully rendered (all stylesheets loaded from
  inside the packaged jar), the sidebar shows all 9 pages, the sample
  network loads (5 routers / 7 links), and the topology canvas draws
  the weighted graph. The packaged app is therefore launch-verified
  end to end — window, styles, and initial page — in its Linux
  app-image form. Interactive clicking through every page was not
  performed in the sandbox; that remains part of the §4 checklist on
  the installed Windows build.

**Not validated anywhere except a future Windows run:** the WiX
`.exe` installer generation itself, SmartScreen behaviour, and the
installed-app experience. Those are Windows-only by construction.
