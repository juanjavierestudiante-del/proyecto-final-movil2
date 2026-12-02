package com.atajo.app.routing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.ml.EstimationConditions;
import com.atajo.app.ml.FeatureEncoder;
import com.atajo.app.ml.LinearTravelTimeEstimator;
import com.atajo.app.ml.LinearTravelTimeModel;
import com.atajo.app.routing.fare.FarePolicies;
import com.atajo.app.routing.fare.FareType;
import com.atajo.app.routing.time.ConstantTimeEstimator;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumSet;
import java.util.Set;

public class ModelRoutingIntegrationTest {

    private static final Set<TransportType> ALL = EnumSet.of(
            TransportType.WALK, TransportType.TELEFERICO,
            TransportType.MINIBUS, TransportType.MICRO);

    private static Node node(String id, double lat, double lng) {
        return new Node(id, id, lat, lng);
    }

    private static LinearTravelTimeEstimator walkEstimator() {
        double[] weights = new double[FeatureEncoder.FEATURE_COUNT];
        weights[0] = 13.9;
        return new LinearTravelTimeEstimator(new LinearTravelTimeModel(weights),
                EstimationConditions.of(false, false));
    }

    private static Edge walk(String id, String from, String to, double meters, int minutes) {
        return new Edge(id, from, to, TransportType.WALK, "Caminata",
                meters, minutes, 0, null, null);
    }

    @Test
    public void caminataDivididaNoInflaTiempo() {
        TransitGraph split = new TransitGraph.Builder()
                .addNode(node("A", 0, 0)).addNode(node("B", 0, 0.0025))
                .addNode(node("C", 0, 0.005)).addNode(node("D", 0, 0.0075))
                .addNode(node("E", 0, 0.01))
                .addEdge(walk("ab", "A", "B", 250, 4))
                .addEdge(walk("bc", "B", "C", 250, 4))
                .addEdge(walk("cd", "C", "D", 250, 4))
                .addEdge(walk("de", "D", "E", 250, 4))
                .build();
        TransitGraph single = new TransitGraph.Builder()
                .addNode(node("A", 0, 0)).addNode(node("E", 0, 0.01))
                .addEdge(walk("ae", "A", "E", 1000, 16))
                .build();

        RouteResult splitRoute = new MultimodalRouter(split,
                FarePolicies.forType(FareType.STUDENT), walkEstimator())
                .findRoute("A", "E", OptimizationCriterion.FASTEST, ALL);
        RouteResult singleRoute = new MultimodalRouter(single,
                FarePolicies.forType(FareType.STUDENT), walkEstimator())
                .findRoute("A", "E", OptimizationCriterion.FASTEST, ALL);

        assertNotNull(splitRoute);
        assertNotNull(singleRoute);
        assertEquals(4, splitRoute.getSegments().size());
        assertEquals(14, splitRoute.getTotalDurationMinutes());
        assertEquals(singleRoute.getTotalDurationMinutes(),
                splitRoute.getTotalDurationMinutes());
    }

    @Test
    public void caminataCortaNoPagaMinimoFijo() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A", 0, 0)).addNode(node("B", 0, 0.0001))
                .addEdge(walk("ab", "A", "B", 10, 1))
                .build();
        double[] weights = new double[FeatureEncoder.FEATURE_COUNT];
        weights[0] = 13.9;
        LinearTravelTimeEstimator estimator = new LinearTravelTimeEstimator(
                new LinearTravelTimeModel(weights), EstimationConditions.of(false, false));

        assertEquals(13.9 * 0.01, estimator.estimateMinutes(
                walk("ab", "A", "B", 10, 1),
                com.atajo.app.routing.time.BoardingContext.continuation()), 1e-9);
    }

    @Test
    public void enlacesVirtualesUsanVelocidadAprendida() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A", 0, 0)).addNode(node("B", 0, 0.018))
                .addEdge(walk("ab", "A", "B", 2000, 27))
                .build();

        RoutePlanner.RoutePlan plan = new RoutePlanner(graph, walkEstimator())
                .calculateAlternatives(0, 0.001, "Origen",
                        0, 0.018, "Destino", ALL);
        assertTrue(plan.hasAnyRoute());
        RouteSegment first = plan.getFastest().getSegments().get(0);
        assertEquals("__user_origin__", first.getFromNodeId());
        assertEquals("A", first.getToNodeId());
        assertEquals("El enlace usa la velocidad aprendida", 2,
                first.getDurationMinutes());
    }

    @Test
    public void fastestPuedeElegirRutaMasRapidaConEstimador() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A", 0, 0)).addNode(node("B", 0, 0.01))
                .addEdge(new Edge("slow", "A", "B", TransportType.MINIBUS,
                        "Lenta", 1000, 20, 0, "m1", null))
                .addEdge(new Edge("fast", "A", "B", TransportType.TELEFERICO,
                        "Rápida", 1000, 5, 0, "t1", null))
                .build();

        double[] weights = new double[FeatureEncoder.FEATURE_COUNT];
        weights[1] = 1.0;
        weights[2] = 10.0;
        LinearTravelTimeEstimator estimator = new LinearTravelTimeEstimator(
                new LinearTravelTimeModel(weights), EstimationConditions.of(false, false));

        RouteResult fastest = new MultimodalRouter(graph,
                FarePolicies.forType(FareType.STUDENT), estimator)
                .findRoute("A", "B", OptimizationCriterion.FASTEST, ALL);
        assertNotNull(fastest);
        assertEquals(TransportType.TELEFERICO,
                fastest.getSegments().get(0).getTransportType());
        assertEquals(1, fastest.getTotalDurationMinutes());
    }

    @Test
    public void fewestTransfersUsaTransbordosReales() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A", 0, 0)).addNode(node("B", 0, 0.01))
                .addNode(node("X", 0, 0.005))
                .addEdge(new Edge("direct", "A", "B", TransportType.MINIBUS,
                        "Directa", 1000, 10, 0, "m1", null))
                .addEdge(new Edge("ax", "A", "X", TransportType.MINIBUS,
                        "Primera", 500, 2, 0, "m1", null))
                .addEdge(new Edge("xb", "X", "B", TransportType.MICRO,
                        "Segunda", 500, 2, 0, "u1", null))
                .build();

        RouteResult fewest = new MultimodalRouter(graph,
                FarePolicies.forType(FareType.STUDENT), new ConstantTimeEstimator())
                .findRoute("A", "B", OptimizationCriterion.FEWEST_TRANSFERS, ALL);
        assertNotNull(fewest);
        assertEquals(0, fewest.getTransfers());
        assertEquals(10, fewest.getTotalDurationMinutes());
    }

    @Test
    public void tarifasIgualesConEstimadorQueSoloCambiaTiempos() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A", 0, 0)).addNode(node("B", 0, 0.01))
                .addNode(node("C", 0, 0.02))
                .addEdge(new Edge("ab", "A", "B", TransportType.MINIBUS,
                        "MB", 1000, 8, 0, "m1", null))
                .addEdge(new Edge("bc", "B", "C", TransportType.MICRO,
                        "Micro", 1000, 7, 0, "u1", null))
                .build();

        RouteResult legacy = new MultimodalRouter(graph,
                FarePolicies.forType(FareType.STUDENT), new ConstantTimeEstimator())
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL);
        RouteResult estimated = new MultimodalRouter(graph,
                FarePolicies.forType(FareType.STUDENT), walkEstimator())
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL);

        assertNotNull(legacy);
        assertNotNull(estimated);
        assertEquals(legacy.getTotalCost(), estimated.getTotalCost());
        assertEquals(legacy.getSegments().size(), estimated.getSegments().size());
        for (int i = 0; i < legacy.getSegments().size(); i++) {
            assertEquals(legacy.getSegments().get(i).getCost(),
                    estimated.getSegments().get(i).getCost());
        }
    }

    @Test
    public void gpsMantieneRechazoFueraDeCoberturaConEstimador() throws Exception {
        TransitGraph graph = TransitGraphParser.parse(readAsset(
                "src/main/assets/transit_graph.json"));
        RoutePlanner.RoutePlan plan = new RoutePlanner(graph, walkEstimator())
                .calculateGpsAlternatives(-16.5833, -68.0667, "Valle de la Luna",
                        -16.495706, -68.133557, "Plaza Murillo",
                        ALL, FarePolicies.forType(FareType.STUDENT));
        assertNull(plan.getFastest());
        assertNotNull(plan.getNoRouteReason());
        assertEquals(RoutePlanner.REASON_NO_PEDESTRIAN_CONNECTION,
                plan.getNoRouteReason());
    }

    private static String readAsset(String path) throws Exception {
        File file = new File(path);
        if (!file.exists()) {
            file = new File("app/" + path);
        }
        assertTrue("No se encontro " + path, file.exists());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
