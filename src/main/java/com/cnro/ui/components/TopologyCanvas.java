package com.cnro.ui.components;

import com.cnro.algorithms.RouteResult;
import com.cnro.graph.NetworkGraph;
import com.cnro.model.Connection;
import com.cnro.model.Router;
import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.Glow;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.*;
import java.util.function.Consumer;

/**
 * High-performance, interactive network topology visualizer.
 * Supports pan, zoom, node selection, edge selection, and path glowing highlights.
 */
public class TopologyCanvas extends Canvas {

    private static final Color BG_INNER = Color.web("#0B1424");
    private static final Color CYAN_PRIMARY = Color.web("#35D7F2");
    private static final Color CYAN_SOFT = Color.web("#1C7185");
    private static final Color MUTED = Color.web("#8192AA");
    private static final Color EDGE_COLOR = Color.web("#26384F");
    private static final Color SELECTED_COLOR = Color.web("#F6AD55");

    private NetworkGraph graph;
    private RouteResult highlightedRoute;

    private Router selectedRouter;
    private Connection selectedConnection;

    private Consumer<Router> nodeSelectedCallback;
    private Consumer<Connection> edgeSelectedCallback;

    // View transform: pan & zoom
    private double zoom = 1.0;
    private double panX = 0.0;
    private double panY = 0.0;
    private double dragStartX;
    private double dragStartY;

    // Node coordinate map: router ID -> normalized (0..1) or screen position
    private final Map<String, double[]> nodePositions = new HashMap<>();

    public TopologyCanvas() {
        this(800, 480);
    }

    public TopologyCanvas(double width, double height) {
        super(width, height);
        setupInteraction();

        widthProperty().addListener(e -> redraw());
        heightProperty().addListener(e -> redraw());
    }

    private void setupInteraction() {
        setOnMousePressed(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                Point2D worldPt = screenToWorld(e.getX(), e.getY());
                Router clickedRouter = findRouterAt(worldPt.getX(), worldPt.getY());
                if (clickedRouter != null) {
                    this.selectedRouter = clickedRouter;
                    this.selectedConnection = null;
                    if (nodeSelectedCallback != null) {
                        nodeSelectedCallback.accept(clickedRouter);
                    }
                    redraw();
                    return;
                }

                Connection clickedConnection = findConnectionAt(worldPt.getX(), worldPt.getY());
                if (clickedConnection != null) {
                    this.selectedConnection = clickedConnection;
                    this.selectedRouter = null;
                    if (edgeSelectedCallback != null) {
                        edgeSelectedCallback.accept(clickedConnection);
                    }
                    redraw();
                    return;
                }

                // Drag start for panning
                dragStartX = e.getX() - panX;
                dragStartY = e.getY() - panY;
            }
        });

        setOnMouseDragged(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                panX = e.getX() - dragStartX;
                panY = e.getY() - dragStartY;
                redraw();
            }
        });

        setOnScroll(e -> {
            double delta = e.getDeltaY();
            double factor = delta > 0 ? 1.1 : 0.9;
            double newZoom = zoom * factor;
            if (newZoom >= 0.3 && newZoom <= 3.5) {
                zoom = newZoom;
                redraw();
            }
        });
    }

    public void setGraph(NetworkGraph graph) {
        this.graph = graph;
        this.selectedRouter = null;
        this.selectedConnection = null;
        recalculateLayout();
        redraw();
    }

    public void setHighlightedRoute(RouteResult route) {
        this.highlightedRoute = route;
        redraw();
    }

    public void setOnNodeSelected(Consumer<Router> callback) {
        this.nodeSelectedCallback = callback;
    }

    public void setOnEdgeSelected(Consumer<Connection> callback) {
        this.edgeSelectedCallback = callback;
    }

    public void zoomIn() {
        if (zoom < 3.0) {
            zoom *= 1.2;
            redraw();
        }
    }

    public void zoomOut() {
        if (zoom > 0.4) {
            zoom *= 0.8;
            redraw();
        }
    }

    public void resetView() {
        zoom = 1.0;
        panX = 0.0;
        panY = 0.0;
        redraw();
    }

    private Point2D screenToWorld(double sx, double sy) {
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        double wx = (sx - cx - panX) / zoom + cx;
        double wy = (sy - cy - panY) / zoom + cy;
        return new Point2D(wx, wy);
    }

    private void recalculateLayout() {
        nodePositions.clear();
        if (graph == null || graph.getRouterCount() == 0) return;

        double width = Math.max(600, getWidth());
        double height = Math.max(400, getHeight());

        // Default predefined anchors for sample network R1..R5
        Map<String, double[]> sampleAnchors = Map.of(
                "R1", new double[]{0.15, 0.45},
                "R2", new double[]{0.40, 0.22},
                "R3", new double[]{0.70, 0.30},
                "R4", new double[]{0.35, 0.75},
                "R5", new double[]{0.80, 0.70}
        );

        List<Router> routers = new ArrayList<>(graph.getRouters());
        int total = routers.size();

        for (int i = 0; i < total; i++) {
            Router r = routers.get(i);
            if (sampleAnchors.containsKey(r.getId())) {
                double[] anchor = sampleAnchors.get(r.getId());
                nodePositions.put(r.getId(), new double[]{
                        50 + anchor[0] * (width - 100),
                        40 + anchor[1] * (height - 80)
                });
            } else {
                // Adaptive circular or chain layout for live network or dynamic topologies
                double angle = (2 * Math.PI * i / Math.max(1, total)) - Math.PI / 2;
                double rx = (width - 140) / 2.5;
                double ry = (height - 120) / 2.5;
                double x = width / 2.0 + rx * Math.cos(angle);
                double y = height / 2.0 + ry * Math.sin(angle);
                nodePositions.put(r.getId(), new double[]{x, y});
            }
        }
    }

    public void redraw() {
        GraphicsContext gc = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) return;

        gc.clearRect(0, 0, w, h);

        // Dark background
        gc.setFill(BG_INNER);
        gc.fillRoundRect(0, 0, w, h, 14, 14);

        if (graph == null || graph.getRouterCount() == 0) {
            gc.setFill(MUTED);
            gc.setFont(Font.font("Segoe UI", 14));
            gc.fillText("No network topology loaded.", 30, h / 2.0);
            return;
        }

        // Apply camera zoom & pan transform
        gc.save();
        double cx = w / 2.0;
        double cy = h / 2.0;
        gc.translate(cx + panX, cy + panY);
        gc.scale(zoom, zoom);
        gc.translate(-cx, -cy);

        // Draw background grid points
        gc.setFill(Color.web("#142338"));
        for (double gx = 20; gx < w; gx += 35) {
            for (double gy = 20; gy < h; gy += 35) {
                gc.fillOval(gx, gy, 1.8, 1.8);
            }
        }

        // Identify highlighted route edges and routers
        Set<String> activeEdges = new HashSet<>();
        Set<String> activeRouters = new HashSet<>();
        if (highlightedRoute != null && highlightedRoute.isRouteFound()) {
            List<Router> path = highlightedRoute.getPath();
            for (Router r : path) activeRouters.add(r.getId());
            for (int i = 0; i < path.size() - 1; i++) {
                String idA = path.get(i).getId();
                String idB = path.get(i + 1).getId();
                activeEdges.add(idA.compareTo(idB) <= 0 ? idA + "::" + idB : idB + "::" + idA);
            }
        }

        // 1. Draw connections
        for (Connection c : graph.getAllConnections()) {
            String a = c.getSource().getId();
            String b = c.getDestination().getId();
            double[] p1 = nodePositions.get(a);
            double[] p2 = nodePositions.get(b);
            if (p1 == null || p2 == null) continue;

            String edgeKey = a.compareTo(b) <= 0 ? a + "::" + b : b + "::" + a;
            boolean isActive = activeEdges.contains(edgeKey);
            boolean isSelected = selectedConnection != null && c.equals(selectedConnection);

            if (isActive) {
                gc.setStroke(CYAN_PRIMARY);
                gc.setLineWidth(4.5);
                gc.setEffect(new Glow(0.7));
            } else if (isSelected) {
                gc.setStroke(SELECTED_COLOR);
                gc.setLineWidth(3.5);
                gc.setEffect(new Glow(0.4));
            } else {
                gc.setStroke(EDGE_COLOR);
                gc.setLineWidth(2.0);
                gc.setEffect(null);
            }

            gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);
            gc.setEffect(null);

            // Draw link weight badge in the middle
            double mx = (p1[0] + p2[0]) / 2.0;
            double my = (p1[1] + p2[1]) / 2.0;
            String weightStr = String.format("%.1f", c.getWeight());
            double badgeW = weightStr.length() * 7.5 + 14;

            gc.setFill(Color.web("#101C2E"));
            gc.fillRoundRect(mx - badgeW / 2.0, my - 11, badgeW, 20, 6, 6);
            gc.setStroke(isActive ? CYAN_PRIMARY : (isSelected ? SELECTED_COLOR : Color.web("#20354C")));
            gc.setLineWidth(1.0);
            gc.strokeRoundRect(mx - badgeW / 2.0, my - 11, badgeW, 20, 6, 6);

            gc.setFill(isActive ? CYAN_PRIMARY : (isSelected ? SELECTED_COLOR : MUTED));
            gc.setFont(Font.font("Segoe UI", 10.5));
            gc.fillText(weightStr, mx - badgeW / 2.0 + 7, my + 3.5);
        }

        // 2. Draw router nodes
        for (Router r : graph.getRouters()) {
            double[] p = nodePositions.get(r.getId());
            if (p == null) continue;

            boolean isActive = activeRouters.contains(r.getId());
            boolean isSelected = selectedRouter != null && r.equals(selectedRouter);
            double radius = isActive ? 24 : (isSelected ? 25 : 21);

            // Outer pulse glow
            if (isActive) {
                gc.setFill(Color.web("#35D7F2", 0.16));
                gc.fillOval(p[0] - 33, p[1] - 33, 66, 66);
            } else if (isSelected) {
                gc.setFill(Color.web("#F6AD55", 0.18));
                gc.fillOval(p[0] - 34, p[1] - 34, 68, 68);
            }

            // Node body
            gc.setFill(isActive ? Color.web("#123D50") : (isSelected ? Color.web("#382D15") : Color.web("#15253A")));
            gc.fillOval(p[0] - radius, p[1] - radius, radius * 2, radius * 2);

            // Node border
            gc.setStroke(isActive ? CYAN_PRIMARY : (isSelected ? SELECTED_COLOR : CYAN_SOFT));
            gc.setLineWidth(isActive || isSelected ? 2.8 : 1.8);
            gc.strokeOval(p[0] - radius, p[1] - radius, radius * 2, radius * 2);

            // Node Label
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Segoe UI", 12));
            String id = r.getId();
            double textW = id.length() * 6.8;
            gc.fillText(id, p[0] - textW / 2.0, p[1] + 4.5);
        }

        gc.restore();
    }

    private Router findRouterAt(double wx, double wy) {
        if (graph == null) return null;
        for (Router r : graph.getRouters()) {
            double[] p = nodePositions.get(r.getId());
            if (p != null) {
                double dist = Math.hypot(wx - p[0], wy - p[1]);
                if (dist <= 26) {
                    return r;
                }
            }
        }
        return null;
    }

    private Connection findConnectionAt(double wx, double wy) {
        if (graph == null) return null;
        for (Connection c : graph.getAllConnections()) {
            double[] p1 = nodePositions.get(c.getSource().getId());
            double[] p2 = nodePositions.get(c.getDestination().getId());
            if (p1 != null && p2 != null) {
                double dist = ptSegDist(wx, wy, p1[0], p1[1], p2[0], p2[1]);
                if (dist <= 10) {
                    return c;
                }
            }
        }
        return null;
    }

    private static double ptSegDist(double x, double y, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        if (dx == 0 && dy == 0) return Math.hypot(x - x1, y - y1);
        double t = ((x - x1) * dx + (y - y1) * dy) / (dx * dx + dy * dy);
        t = Math.max(0, Math.min(1, t));
        return Math.hypot(x - (x1 + t * dx), y - (y1 + t * dy));
    }
}
