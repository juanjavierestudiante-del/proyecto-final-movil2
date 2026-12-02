package com.atajo.app.routing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.routing.fare.FarePolicy;
import com.atajo.app.routing.fare.FareQuote;
import com.atajo.app.routing.fare.FareType;
import com.atajo.app.routing.fare.RideContext;
import com.atajo.app.routing.fare.RideTransition;
import com.atajo.app.ml.FeatureEncoder;
import com.atajo.app.routing.time.ConstantTimeEstimator;
import com.atajo.app.routing.time.SegmentTimeEstimator;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumSet;
import java.util.Set;

/**
 * Pruebas de la Fase 07.3 para la identidad completa del estado, la cota
 * estructural y los criterios de Dijkstra.
 */
public class AtajoRoutingStateTest {

    private static final Set<TransportType> ALL = EnumSet.of(
            TransportType.WALK, TransportType.TELEFERICO,
            TransportType.MINIBUS, TransportType.MICRO);

    private static Edge edge(String id, String from, String to, TransportType type,
                             double meters, int minutes, String routeId) {
        return new Edge(id, from, to, type, routeId != null ? routeId : "linea",
                meters, minutes, 0.0, routeId, null);
    }

    private static Node node(String id) {
        return new Node(id, id, -16.5, -68.13);
    }

    /** Estima la duracion base y suma 2.5 min por transbordo acumulado. */
    private static final SegmentTimeEstimator TRANSFER_PENALTY = (edge, context) -> {
        double base = edge.getDurationMinutes();
        if (context.isBoarding()) {
            return base + 2.5 * context.getTransfersAtBoarding();
        }
        return base;
    };

    @Test
    public void claveIncluyeTransbordosYContextoDeLinea() {
        // Dos caminos llegan a B caminando, con el mismo lastRouteId nulo:
        // uno con 0 transbordos (A->B directo) y otro con 1 (micro + teleferico).
        // El segundo parece mejor hasta B, pero el siguiente abordaje lo penaliza.
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("B")).addNode(node("C"))
                .addNode(node("X")).addNode(node("Y")).addNode(node("Z"))
                .addEdge(edge("ab", "A", "B", TransportType.WALK, 600, 10, null))
                .addEdge(edge("ax", "A", "X", TransportType.MICRO, 400, 2, "m1"))
                .addEdge(edge("xy", "X", "Y", TransportType.WALK, 100, 1, null))
                .addEdge(edge("yz", "Y", "Z", TransportType.TELEFERICO, 500, 1, "t1"))
                .addEdge(edge("zb", "Z", "B", TransportType.WALK, 100, 1, null))
                .addEdge(edge("bc", "B", "C", TransportType.MINIBUS, 500, 2, "m2"))
                .build();

        RouteResult result = new MultimodalRouter(graph,
                com.atajo.app.routing.fare.FarePolicies.forType(FareType.STUDENT),
                TRANSFER_PENALTY)
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL);

        assertNotNull(result);
        assertEquals("Gana el camino con menos espera futura", 12,
                result.getTotalDurationMinutes());
        assertEquals(0, result.getTransfers());
        assertEquals(TransportType.WALK, result.getSegments().get(0).getTransportType());
        assertEquals("A", result.getSegments().get(0).getFromNodeId());
        assertEquals("B", result.getSegments().get(0).getToNodeId());
    }

    @Test
    public void contextoDelUltimoVehiculoEvitaTransbordosIncorrectos() {
        // Ambos caminos llegan a B caminando y con 0 transbordos, pero desde
        // lineas distintas. El camino por teleferico continua la misma linea
        // hacia C; el camino por minibus tendria que transbordar.
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("S")).addNode(node("B"))
                .addNode(node("C"))
                .addEdge(edge("as-tel", "A", "S", TransportType.TELEFERICO,
                        800, 6, "t1"))
                .addEdge(edge("sb", "S", "B", TransportType.WALK, 100, 1, null))
                .addEdge(edge("as-min", "A", "S", TransportType.MINIBUS,
                        800, 3, "m1"))
                .addEdge(edge("bc", "B", "C", TransportType.TELEFERICO,
                        500, 2, "t1"))
                .build();

        // El grafo tiene dos aristas A->S; el builder las conserva.
        RouteResult result = new MultimodalRouter(graph)
                .findRoute("A", "C", OptimizationCriterion.FEWEST_TRANSFERS, ALL);

        assertNotNull(result);
        assertEquals(0, result.getTransfers());
        assertEquals(9, result.getTotalDurationMinutes());
        assertEquals(TransportType.TELEFERICO,
                result.getSegments().get(0).getTransportType());
    }

    @Test
    public void cMaxCoincideConLaEnumeracionDeContextos() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("B")).addNode(node("C"))
                .addEdge(edge("t", "A", "B", TransportType.TELEFERICO, 100, 1, "t1"))
                .addEdge(edge("m1", "B", "C", TransportType.MINIBUS, 100, 1, "m1"))
                .addEdge(edge("m2", "A", "C", TransportType.MINIBUS, 100, 1, "m2"))
                .addEdge(edge("u", "C", "A", TransportType.MICRO, 100, 1, "u1"))
                .build();

        int n = graph.getAllNodes().size();
        int v = TransportType.values().length - 1;
        int typedRoutes = 4; // t1 (1) + m1, m2 (2) + u1 (1)
        int expected = 1 + n * (1 + 2 * v + 2 * typedRoutes);

        assertEquals(expected, MultimodalRouter.structuralTransferCap(graph));
        // La cota es superior al numero de contextos que un camino corto usa.
        assertTrue(expected > 10);
    }

    @Test
    public void cMaxSeCalculaSobreElGrafoAumentado() throws Exception {
        TransitGraph base = TransitGraphParser.parse(readAsset(
                "src/main/assets/transit_graph.json"));
        assertEquals(419, MultimodalRouter.structuralTransferCap(base));

        TransitGraph.Builder builder = new TransitGraph.Builder();
        for (int i = 0; i < 24; i++) {
            builder.addNode(node("n" + i));
        }
        builder.addEdge(edge("t", "n0", "n1", TransportType.TELEFERICO, 100, 1, "t1"));
        builder.addEdge(edge("m1", "n1", "n2", TransportType.MINIBUS, 100, 1, "m1"));
        builder.addEdge(edge("m2", "n2", "n3", TransportType.MINIBUS, 100, 1, "m2"));
        builder.addEdge(edge("m3", "n3", "n4", TransportType.MINIBUS, 100, 1, "m3"));
        builder.addEdge(edge("m4", "n4", "n5", TransportType.MINIBUS, 100, 1, "m4"));
        builder.addEdge(edge("u", "n5", "n6", TransportType.MICRO, 100, 1, "u1"));
        TransitGraph graph = builder.build();
        assertEquals(457, MultimodalRouter.structuralTransferCap(graph));
    }

    @Test
    public void boardingSumaEsperaUnaSolaVez() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("B")).addNode(node("C"))
                .addEdge(edge("ab", "A", "B", TransportType.MINIBUS, 1000, 6, "m1"))
                .addEdge(edge("bc", "B", "C", TransportType.MINIBUS, 1000, 6, "m1"))
                .build();
        double[] weights = new double[FeatureEncoder.FEATURE_COUNT];
        weights[2] = 5.7;
        weights[5] = 2.5;
        RouteResult result = new MultimodalRouter(graph,
                com.atajo.app.routing.fare.FarePolicies.forType(FareType.STUDENT),
                new com.atajo.app.ml.LinearTravelTimeEstimator(
                        new com.atajo.app.ml.LinearTravelTimeModel(weights),
                        com.atajo.app.ml.EstimationConditions.of(false, false)))
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL);

        assertNotNull(result);
        assertEquals(2, result.getSegments().size());
        // 5.7 min/km + 2.5 de abordaje + 5.7 min/km de continuacion.
        assertEquals(14, result.getTotalDurationMinutes());
    }

    @Test
    public void reconstruccionConservaTarifasPorSegmento() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("B")).addNode(node("C"))
                .addEdge(edge("ab", "A", "B", TransportType.TELEFERICO, 1000, 5, "t1"))
                .addEdge(edge("bc", "B", "C", TransportType.TELEFERICO, 1000, 5, "t2"))
                .build();

        RouteResult result = new MultimodalRouter(graph,
                com.atajo.app.routing.fare.FarePolicies.forType(FareType.STUDENT))
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL);

        assertNotNull(result);
        assertEquals(2, result.getSegments().size());
        assertEquals(1, result.getTransfers());
        assertEquals(1.50, result.getSegments().get(0).getCost(), 1e-9);
        assertEquals(1.00, result.getSegments().get(1).getCost(), 1e-9);
        assertEquals(2.50, result.getTotalCost(), 1e-9);
    }

    @Test
    public void cMaxNoExcluyeRutaConOchoTransbordos() {
        TransitGraph.Builder builder = new TransitGraph.Builder();
        int tramos = 9;
        for (int i = 0; i <= tramos; i++) {
            builder.addNode(node("n" + i));
        }
        for (int i = 0; i < tramos; i++) {
            builder.addEdge(edge("e" + i, "n" + i, "n" + (i + 1),
                    TransportType.MINIBUS, 500, 1, "r" + i));
        }
        TransitGraph graph = builder.build();
        assertTrue(MultimodalRouter.structuralTransferCap(graph) > 6);

        RouteResult result = new MultimodalRouter(graph)
                .findRoute("n0", "n" + tramos, OptimizationCriterion.FASTEST, ALL);
        assertNotNull(result);
        assertEquals(8, result.getTransfers());
        assertEquals(tramos, result.getSegments().size());
    }

    @Test(timeout = 3000)
    public void cicloSinDestinoTermina() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("B")).addNode(node("C"))
                .addEdge(edge("ab", "A", "B", TransportType.MINIBUS, 100, 1, "r1"))
                .addEdge(edge("ba", "B", "A", TransportType.MINIBUS, 100, 1, "r2"))
                .build();

        assertNull(new MultimodalRouter(graph)
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL));
    }

    @Test
    public void cicloConCambiosDeLineaNoProduceFalsoResultado() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("B")).addNode(node("C"))
                .addEdge(edge("ab", "A", "B", TransportType.MINIBUS, 100, 1, "r1"))
                .addEdge(edge("ba", "B", "A", TransportType.MINIBUS, 100, 1, "r2"))
                .addEdge(edge("ac", "A", "C", TransportType.MINIBUS, 100, 1, "r1"))
                .build();

        RouteResult result = new MultimodalRouter(graph)
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL);
        assertNotNull(result);
        assertEquals(1, result.getTotalDurationMinutes());
        assertEquals(0, result.getTransfers());
        assertEquals("C", result.getSegments().get(0).getToNodeId());
    }

    @Test
    public void cicloConCaminataNoProduceFalsoResultado() {
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("B")).addNode(node("C"))
                .addEdge(edge("ab", "A", "B", TransportType.WALK, 100, 2, null))
                .addEdge(edge("ba", "B", "A", TransportType.WALK, 100, 2, null))
                .addEdge(edge("ac", "A", "C", TransportType.WALK, 100, 3, null))
                .build();

        RouteResult result = new MultimodalRouter(graph)
                .findRoute("A", "C", OptimizationCriterion.FASTEST, ALL);
        assertNotNull(result);
        assertEquals(3, result.getTotalDurationMinutes());
        assertEquals(1, result.getSegments().size());
    }

    @Test
    public void cheapestNoDescartaNoComparableQueLuegoCompite() {
        // En S, el camino A es comparable (coste 10, 10 min) y el camino B
        // no comparable (2 min). La arista S->T no tiene tarifa. Sin rutas
        // comparables, CHEAPEST debe elegir B (3 min), no A (11 min).
        TransitGraph graph = new TransitGraph.Builder()
                .addNode(node("A")).addNode(node("W")).addNode(node("X"))
                .addNode(node("Y")).addNode(node("S")).addNode(node("T"))
                .addEdge(edge("aw", "A", "W", TransportType.MINIBUS, 100, 2, "known-1"))
                .addEdge(edge("wx", "W", "X", TransportType.MINIBUS, 100, 2, "known-2"))
                .addEdge(edge("xs", "X", "S", TransportType.MINIBUS, 100, 6, "known-2"))
                .addEdge(edge("ay", "A", "Y", TransportType.MINIBUS, 100, 1, "unknown-line"))
                .addEdge(edge("ys", "Y", "S", TransportType.MINIBUS, 100, 1, "known-2"))
                .addEdge(edge("st", "S", "T", TransportType.MINIBUS, 100, 1, "unknown-line"))
                .build();

        RouteResult result = new MultimodalRouter(graph, new TestFarePolicy())
                .findRoute("A", "T", OptimizationCriterion.CHEAPEST, ALL);

        assertNotNull(result);
        assertFalse(result.isComparable());
        assertEquals("Sin rutas comparables decide la duracion", 3,
                result.getTotalDurationMinutes());
        assertEquals("El camino B debe ganar", "unknown-line",
                result.getSegments().get(0).getRouteId());
        assertEquals("Y", result.getSegments().get(0).getToNodeId());
        assertNull(result.getTotalCost());
    }

    @Test
    public void sinEstimadorConservaLaLineaBase() throws Exception {
        TransitGraph graph = TransitGraphParser.parse(readAsset(
                "src/main/assets/transit_graph.json"));
        RoutePlanner.RoutePlan plan = new RoutePlanner(graph).calculateAlternatives(
                -16.503833, -68.129468, "Informatica UMSA",
                -16.495706, -68.133557, "Plaza Murillo", ALL);

        assertTrue(plan.hasAnyRoute());
        RouteResult fastest = plan.getFastest();
        assertNotNull(fastest);
        assertEquals(23, fastest.getTotalDurationMinutes());
        assertEquals(0, fastest.getTransfers());
        assertEquals(1.8, fastest.getTotalCost(), 0.001);
    }

    @Test
    public void tarifasIgualesConEstimadorConstante() throws Exception {
        TransitGraph graph = TransitGraphParser.parse(readAsset(
                "src/main/assets/transit_graph.json"));
        RoutePlanner.RoutePlan legacy = new RoutePlanner(graph).calculateAlternatives(
                -16.503833, -68.129468, "Informatica UMSA",
                -16.495706, -68.133557, "Plaza Murillo", ALL);
        RoutePlanner.RoutePlan constant = new RoutePlanner(graph,
                new ConstantTimeEstimator()).calculateAlternatives(
                -16.503833, -68.129468, "Informatica UMSA",
                -16.495706, -68.133557, "Plaza Murillo", ALL);

        assertNotNull(legacy.getFastest());
        assertNotNull(constant.getFastest());
        assertEquals(legacy.getFastest().getTotalDurationMinutes(),
                constant.getFastest().getTotalDurationMinutes());
        assertEquals(legacy.getFastest().getTotalCost(),
                constant.getFastest().getTotalCost());
        for (int i = 0; i < legacy.getFastest().getSegments().size(); i++) {
            assertEquals(legacy.getFastest().getSegments().get(i).getCost(),
                    constant.getFastest().getSegments().get(i).getCost());
        }
    }

    private static String readAsset(String path) throws Exception {
        File file = new File(path);
        if (!file.exists()) {
            file = new File("app/" + path);
        }
        assertTrue("No se encontro " + path, file.exists());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    /** Política de prueba: unknown-line no tiene importe comparable. */
    private static final class TestFarePolicy implements FarePolicy {
        @Override
        public FareType getFareType() {
            return FareType.STUDENT;
        }

        @Override
        public FareQuote boardingFare(TransportType transportType, String routeId,
                                      RideContext context, RideTransition transition) {
            if (transportType == TransportType.WALK) {
                return FareQuote.free();
            }
            if (transition == RideTransition.CONTINUATION) {
                return FareQuote.continuation();
            }
            if ("unknown-line".equals(routeId)) {
                return FareQuote.unavailable("sin referencia de tarifa");
            }
            return FareQuote.referential(5.00, "tarifa de prueba");
        }

        @Override
        public FareQuote pumaKatariFare(RideContext.PumaPayment payment) {
            return FareQuote.unavailable("no aplica");
        }

        @Override
        public FareQuote pumaKatariTransferFare() {
            return FareQuote.unavailable("no aplica");
        }
    }
}
