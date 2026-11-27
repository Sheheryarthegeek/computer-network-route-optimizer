package com.cnro.graph;

import com.cnro.network.NetworkMeasurement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DynamicGraphBuilder Tests")
public class DynamicGraphBuilderTest {

    private DynamicGraphBuilder builder;

    @BeforeEach
    public void setUp() {
        builder = new DynamicGraphBuilder();
    }

    @Test
    @DisplayName("Empty hop list produces an empty NetworkGraph")
    public void testEmptyHops() {
        NetworkGraph g = builder.build(List.of());
        assertEquals(0, g.getRouterCount());
        assertEquals(0, g.getConnectionCount());
    }

    @Test
    @DisplayName("Responding hops create router nodes and consecutive responding hops create links")
    public void testConsecutiveRespondingHops() {
        List<NetworkMeasurement.Hop> hops = List.of(
                new NetworkMeasurement.Hop(1, "192.168.1.1", 1.2, true),
                new NetworkMeasurement.Hop(2, "10.0.0.1", 4.5, true),
                new NetworkMeasurement.Hop(3, "172.16.0.1", 12.0, true)
        );

        NetworkGraph g = builder.build(hops);

        assertEquals(3, g.getRouterCount());
        assertEquals(2, g.getConnectionCount()); // Hop 1 <-> Hop 2 and Hop 2 <-> Hop 3
    }

    @Test
    @DisplayName("Timed-out hops are excluded from graph vertices and do not connect across gaps")
    public void testTimedOutHopsDoNotConnectAcrossGap() {
        List<NetworkMeasurement.Hop> hops = List.of(
                new NetworkMeasurement.Hop(1, "192.168.1.1", 1.5, true),
                new NetworkMeasurement.Hop(2, "No response", -1.0, false), // TIMEOUT at hop 2
                new NetworkMeasurement.Hop(3, "10.0.0.1", 15.0, true)
        );

        NetworkGraph g = builder.build(hops);

        // Only 2 responding hops should be nodes
        assertEquals(2, g.getRouterCount());

        // Since Hop 2 timed out, Hop 1 and Hop 3 are NOT consecutive; NO edge should be invented!
        assertEquals(0, g.getConnectionCount());
    }

    @Test
    @DisplayName("Estimated link cost reflects incremental latency delta or floor")
    public void testEstimatedLinkCost() {
        List<NetworkMeasurement.Hop> hops = List.of(
                new NetworkMeasurement.Hop(1, "192.168.1.1", 10.0, true),
                new NetworkMeasurement.Hop(2, "10.0.0.1", 15.5, true)
        );

        NetworkGraph g = builder.build(hops);
        assertEquals(1, g.getConnectionCount());

        double weight = g.getAllConnections().get(0).getWeight();
        // Delta = 15.5 - 10.0 = 5.5
        assertEquals(5.5, weight, 0.01);
    }
}
