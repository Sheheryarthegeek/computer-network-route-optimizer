@echo off
REM ============================================================================
REM  CNRO - Windows Installer Builder
REM
REM  Produces:  dist\CNRO-Setup.exe
REM  A self-contained Windows installer for the Computer Network Route
REM  Optimizer. The installed app bundles its own Java 21 runtime and the
REM  JavaFX 21 modules, so the target machine needs NO JDK, NO Maven,
REM  NO JavaFX and NO IDE - it installs and launches like a normal
REM  Windows desktop application.
REM
REM  BUILD-MACHINE PREREQUISITES (teammates receiving the installer need
REM  none of these - only the person BUILDING the installer does):
REM    1. JDK 21 (full JDK, includes jpackage) on PATH or JAVA_HOME set.
REM    2. WiX Toolset 3.x on PATH (provides candle.exe / light.exe).
REM       Download: https://wixtoolset.org/releases/  (v3.14 recommended)
REM       jpackage's --type exe requires WiX 3.x; WiX 4/5 are NOT
REM       supported by jpackage in JDK 21.
REM    3. Internet access for the first Maven build (dependencies are
REM       cached in %USERPROFILE%\.m2 afterwards).
REM
REM  Full documentation: docs\packaging-windows.md
REM ============================================================================
setlocal EnableDelayedExpansion

REM ---- Configuration -------------------------------------------------------
REM APP_VERSION must match <version> in pom.xml (currently 2.0.0).
set "APP_NAME=Computer Network Route Optimizer"
set "APP_VERSION=2.0.0"
set "MAIN_CLASS=com.cnro.App"
set "MAIN_JAR=computer-network-route-optimizer-%APP_VERSION%.jar"
set "VENDOR=Sheheryar Ahmed Khan"
set "APP_DESCRIPTION=Dijkstra shortest paths, Yen's K-shortest alternatives, BFS/DFS traversals and live traceroute analysis"

REM Run from the project root (this script lives in packaging\).
cd /d "%~dp0.."
echo [CNRO] Project directory: %CD%

REM ---- Application icon -----------------------------------------------------
REM The canonical icon is packaging\cnro.ico. Release snapshots of this
REM repository may carry it base64-encoded instead (cnro.ico.base64);
REM rebuild the .ico with the built-in Windows certutil when it is absent.
if not exist packaging\cnro.ico (
    if exist packaging\cnro.ico.base64 (
        echo [CNRO] Rebuilding application icon from cnro.ico.base64 ...
        certutil -f -decode packaging\cnro.ico.base64 packaging\cnro.ico >nul
    )
)
if not exist packaging\cnro.ico (
    echo [ERROR] packaging\cnro.ico is missing and could not be rebuilt.
    exit /b 1
)

REM ---- Step 1: prerequisite checks -----------------------------------------
where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] java was not found on PATH. Install JDK 21 and retry.
    exit /b 1
)
for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VER=%%~v"
echo [CNRO] Detected Java version: %JAVA_VER%
echo %JAVA_VER%| findstr /b "21" >nul
if errorlevel 1 (
    echo [ERROR] JDK 21 is required to build CNRO. Detected: %JAVA_VER%
    exit /b 1
)

where jpackage >nul 2>&1
if errorlevel 1 (
    echo [ERROR] jpackage was not found. It ships with the full JDK 21 -
    echo         make sure the JDK bin folder is on PATH, not a JRE.
    exit /b 1
)

where candle >nul 2>&1
if errorlevel 1 (
    echo [ERROR] WiX Toolset was not found ^(candle.exe not on PATH^).
    echo         jpackage --type exe needs WiX 3.x: https://wixtoolset.org/releases/
    echo         Install WiX 3.14, reopen this terminal, and retry.
    exit /b 1
)
echo [CNRO] Prerequisites OK: JDK 21 + jpackage + WiX Toolset found.

REM ---- Step 2: clean build (runs the full JUnit suite) ----------------------
echo [CNRO] Building the application with Maven (tests included)...
call mvnw.cmd -B clean package
if errorlevel 1 (
    echo [ERROR] Maven build failed. The installer was NOT created.
    exit /b 1
)
if not exist "target\%MAIN_JAR%" (
    echo [ERROR] Expected application jar target\%MAIN_JAR% was not produced.
    exit /b 1
)

REM ---- Step 3: stage the application jar and the JavaFX modules -------------
REM target\input  = only the application jar (jpackage --input / classpath)
REM target\libs   = runtime dependencies resolved by Maven for THIS platform.
REM                 This contains BOTH the plain JavaFX jars and the
REM                 win-classifier jars (which carry the native libraries).
REM target\javafx = ONLY the win-classifier jars. jlink's module path must
REM                 point here: putting both variants on the module path
REM                 fails with "duplicate module javafx.controls" errors.
REM                 The JavaFX modules go on the jlink module path, NOT on
REM                 the classpath - that is what lets a non-modular JavaFX
REM                 app launch cleanly from a jpackage image.
echo [CNRO] Staging application jar and JavaFX runtime modules...
if exist target\input rmdir /s /q target\input
mkdir target\input
copy /y "target\%MAIN_JAR%" "target\input\" >nul
if errorlevel 1 (
    echo [ERROR] Failed to stage the application jar.
    exit /b 1
)
call mvnw.cmd -B org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target\libs
if errorlevel 1 (
    echo [ERROR] Failed to resolve runtime dependencies.
    exit /b 1
)
if exist target\javafx rmdir /s /q target\javafx
mkdir target\javafx
for %%f in (target\libs\javafx-*-win.jar) do copy /y "%%f" target\javafx\ >nul
dir /b target\javafx\javafx-controls-*-win.jar >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Windows JavaFX jars ^(javafx-*-win.jar^) were not found in target\libs.
    echo         The build must run on Windows so Maven resolves the win classifier.
    exit /b 1
)

REM ---- Step 4: build the Windows installer with jpackage --------------------
echo [CNRO] Running jpackage (this creates the runtime image and the installer)...
if exist dist rmdir /s /q dist
mkdir dist
jpackage --type exe ^
  --dest dist ^
  --name "%APP_NAME%" ^
  --app-version %APP_VERSION% ^
  --vendor "%VENDOR%" ^
  --description "%APP_DESCRIPTION%" ^
  --copyright "Copyright (c) 2026 Sheheryar Ahmed Khan" ^
  --icon packaging\cnro.ico ^
  --input target\input ^
  --main-jar %MAIN_JAR% ^
  --main-class %MAIN_CLASS% ^
  --module-path target\javafx ^
  --add-modules javafx.controls ^
  --win-dir-chooser ^
  --win-menu ^
  --win-menu-group "CNRO" ^
  --win-shortcut ^
  --win-per-user-install
if errorlevel 1 (
    echo [ERROR] jpackage failed. See docs\packaging-windows.md - Troubleshooting.
    exit /b 1
)

REM ---- Step 5: rename the installer to CNRO-Setup.exe ------------------------
if exist "dist\%APP_NAME%-%APP_VERSION%.exe" (
    ren "dist\%APP_NAME%-%APP_VERSION%.exe" "CNRO-Setup.exe"
)
if not exist "dist\CNRO-Setup.exe" (
    echo [ERROR] Installer was not produced in dist\.
    exit /b 1
)

echo.
echo ============================================================================
echo  SUCCESS - Installer created:
echo    %CD%\dist\CNRO-Setup.exe
echo.
echo  Share that single file with your teammates. On their Windows 10/11 PC:
echo    1. Double-click CNRO-Setup.exe and follow the wizard.
echo    2. Launch "Computer Network Route Optimizer" from the desktop
echo       shortcut or the Start Menu (CNRO group).
echo  No Java, Maven or IDE is needed on their machine.
echo ============================================================================
endlocal
