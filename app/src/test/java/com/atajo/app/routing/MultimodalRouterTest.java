package com.atajo.app.routing;

import org.junit.Test;
import static org.junit.Assert.*;

import com.atajo.app.routing.fare.FarePolicy;
import com.atajo.app.routing.fare.FareQuote;
import com.atajo.app.routing.fare.FareType;
import com.atajo.app.routing.fare.RideContext;
import com.atajo.app.routing.fare.RideTransition;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MultimodalRouterTest {

    @Test
    public void testDirectRoute() {
        // Red simple: A -> B caminando
        Node a = new Node("A", "Origen A", -16.495, -68.133);
        Node b = new Node("B", "Destino B", -16.496, -68.134);

        Edge e = new Edge("e1", "A", "B", TransportType.WALK, "Caminata",
                200.0, 3, 0.0, null, null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a)
                .addNode(b)
                .addEdge(e)
                .build();

        MultimodalRouter router = new MultimodalRouter(graph);
        RouteResult result = router.findRoute("A", "B", OptimizationCriterion.FASTEST, Collections.singleton(TransportType.WALK));

        assertNotNull("Debe encontrar ruta directa", result);
        assertEquals(1, result.getSegments().size());
        assertEquals(3, result.getTotalDurationMinutes());
        assertEquals(0.0, result.getTotalCost(), 0.001);
        assertEquals(0, result.getTransfers());
        assertEquals(200.0, result.getTotalDistanceMeters(), 0.1);
        assertEquals("A", result.getSegments().get(0).getFromNodeId());
        assertEquals("B", result.getSegments().get(0).getToNodeId());
    }

    @Test
    public void testRouteWithTransfer() {
        // A -(Teleférico Roja, 5 min, Bs 3)-> B -(Teleférico Plateada, 6 min, Bs 3)-> C
        Node a = new Node("A", "Estación A", -16.49, -68.14);
        Node b = new Node("B", "Estación B", -16.50, -68.14);
        Node c = new Node("C", "Estación C", -16.51, -68.14);

        Edge e1 = new Edge("e1", "A", "B", TransportType.TELEFERICO, "Línea Roja",
                1200.0, 5, 3.0, "teleferico-roja", null);
        Edge e2 = new Edge("e2", "B", "C", TransportType.TELEFERICO, "Línea Plateada",
                1400.0, 6, 3.0, "teleferico-plateada", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c)
                .addEdge(e1).addEdge(e2)
                .build();

        MultimodalRouter router = new MultimodalRouter(graph);
        RouteResult result = router.findRoute("A", "C", OptimizationCriterion.FASTEST,
                Collections.singleton(TransportType.TELEFERICO));

        assertNotNull(result);
        assertEquals(2, result.getSegments().size());
        assertEquals(11, result.getTotalDurationMinutes());
        assertEquals(2.50, result.getTotalCost(), 0.001);
        assertEquals(1, result.getTransfers()); // Un transbordo entre líneas
    }

    @Test
    public void testDifferentOptimizationCriteria() {
        // A -> C tiene 3 alternativas:
        // Alt 1: Directa en Minibús (18 min, tarifa estudiantil de referencia, 0 transbordos)
        // Alt 2: Teleférico expreso (8 min, 2 líneas, 1 transbordo)
        // Alt 3: Caminata (35 min, Bs 0.00, 0 transbordos)
        Node a = new Node("A", "Nodo A", -16.49, -68.13);
        Node b = new Node("B", "Intermedio B", -16.50, -68.13);
        Node c = new Node("C", "Nodo C", -16.51, -68.13);

        // Minibús directo
        Edge eMinibus = new Edge("e_mb", "A", "C", TransportType.MINIBUS, "Minibús 42",
                3000.0, 18, 2.0, "minibus-42", null);

        // Teleférico rápido con transbordo en B
        Edge eTel1 = new Edge("e_t1", "A", "B", TransportType.TELEFERICO, "Línea 1",
                1500.0, 4, 3.0, "tel-1", null);
        Edge eTel2 = new Edge("e_t2", "B", "C", TransportType.TELEFERICO, "Línea 2",
                1500.0, 4, 3.0, "tel-2", null);

        // Caminata directa
        Edge eWalk = new Edge("e_w", "A", "C", TransportType.WALK, "Caminata",
                2500.0, 35, 0.0, null, null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c)
                .addEdge(eMinibus)
                .addEdge(eTel1).addEdge(eTel2)
                .addEdge(eWalk)
                .build();

        MultimodalRouter router = new MultimodalRouter(graph);
        Set<TransportType> all = new java.util.HashSet<>(Arrays.asList(
                TransportType.WALK, TransportType.TELEFERICO, TransportType.MINIBUS));

        // 1. FASTEST -> Debe elegir Teleférico (8 min)
        RouteResult fastest = router.findRoute("A", "C", OptimizationCriterion.FASTEST, all);
        assertNotNull(fastest);
        assertEquals(8, fastest.getTotalDurationMinutes());
        assertEquals(2.50, fastest.getTotalCost(), 0.001);

        // 2. CHEAPEST -> Debe elegir Caminata (Bs 0.0)
        RouteResult cheapest = router.findRoute("A", "C", OptimizationCriterion.CHEAPEST, all);
        assertNotNull(cheapest);
        assertEquals(0.0, cheapest.getTotalCost(), 0.001);
        assertEquals(35, cheapest.getTotalDurationMinutes());

        // 3. FEWEST_TRANSFERS -> Minibús o Caminata (0 transbordos).
        // Entre Minibús (18 min) y Caminata (35 min), Minibús es más rápido a igual transbordo.
        RouteResult fewestTransfers = router.findRoute("A", "C", OptimizationCriterion.FEWEST_TRANSFERS, all);
        assertNotNull(fewestTransfers);
        assertEquals(0, fewestTransfers.getTransfers());
        assertEquals(18, fewestTransfers.getTotalDurationMinutes());
        assertEquals("minibus-42", fewestTransfers.getSegments().get(0).getRouteId());
    }

    @Test
    public void testDestinationUnreachable() {
        Node a = new Node("A", "Aislado A", -16.49, -68.13);
        Node b = new Node("B", "Aislado B", -16.50, -68.13);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b)
                .build(); // Sin aristas

        MultimodalRouter router = new MultimodalRouter(graph);
        RouteResult result = router.findRoute("A", "B", OptimizationCriterion.FASTEST,
                Collections.singleton(TransportType.WALK));

        assertNull("Si no hay conexión debe retornar null", result);
    }

    @Test
    public void testOriginEqualsDestination() {
        Node a = new Node("A", "Mismo Lugar", -16.49, -68.13);
        TransitGraph graph = new TransitGraph.Builder().addNode(a).build();

        MultimodalRouter router = new MultimodalRouter(graph);
        RouteResult result = router.findRoute("A", "A", OptimizationCriterion.FASTEST,
                Collections.singleton(TransportType.WALK));

        assertNotNull(result);
        assertEquals(0, result.getTotalDurationMinutes());
        assertEquals(0.0, result.getTotalCost(), 0.001);
        assertEquals(0, result.getSegments().size());
    }

    @Test
    public void testGraphWithCyclesDoesNotLoopInfinitely() {
        // Ciclo: A -> B -> C -> A, y de C -> D
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);
        Node c = new Node("C", "C", -16.51, -68.13);
        Node d = new Node("D", "D", -16.52, -68.13);

        Edge e1 = new Edge("e1", "A", "B", TransportType.MINIBUS, "MB 1", 500, 3, 2.0, "m1", null);
        Edge e2 = new Edge("e2", "B", "C", TransportType.MINIBUS, "MB 1", 500, 3, 2.0, "m1", null);
        Edge e3 = new Edge("e3", "C", "A", TransportType.MINIBUS, "MB 1", 500, 3, 2.0, "m1", null); // Ciclo
        Edge e4 = new Edge("e4", "C", "D", TransportType.MINIBUS, "MB 1", 500, 3, 2.0, "m1", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c).addNode(d)
                .addEdge(e1).addEdge(e2).addEdge(e3).addEdge(e4)
                .build();

        MultimodalRouter router = new MultimodalRouter(graph);
        RouteResult result = router.findRoute("A", "D", OptimizationCriterion.FASTEST,
                Collections.singleton(TransportType.MINIBUS));

        assertNotNull(result);
        assertEquals(9, result.getTotalDurationMinutes()); // 3 + 3 + 3
        assertEquals(3, result.getSegments().size());
        assertEquals("D", result.getSegments().get(2).getToNodeId());
    }

    @Test
    public void testInvalidConnectionsIgnored() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);

        // Arista cuyo tipo de transporte es MICRO, pero el usuario solo permite WALK
        Edge eMicro = new Edge("e_micro", "A", "B", TransportType.MICRO, "Micro 2", 1000, 5, 2.0, "m2", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b)
                .addEdge(eMicro)
                .build();

        MultimodalRouter router = new MultimodalRouter(graph);
        RouteResult result = router.findRoute("A", "B", OptimizationCriterion.FASTEST,
                Collections.singleton(TransportType.WALK));

        assertNull("Debe ignorar conexiones de medios no permitidos", result);
    }

    @Test
    public void testInitialAndFinalWalkConnection() {
        // Un origen libre X y un destino libre Y
        // X -(caminata inicial 150m)-> Estación San Francisco
        // Estación San Francisco -(Minibús)-> Estación Sopocachi
        // Estación Sopocachi -(caminata final 120m)-> Y
        Node x = new Node("user-origin", "Punto Origen", -16.4960, -68.1368);
        Node sf = new Node("san-francisco", "San Francisco", -16.4965, -68.1371);
        Node sop = new Node("sopocachi", "Plaza Abaroa", -16.5120, -68.1280);
        Node y = new Node("user-dest", "Punto Destino", -16.5130, -68.1285);

        // Conexiones de caminata inicial y final
        Edge walkInit = new Edge("w_init", "user-origin", "san-francisco",
                TransportType.WALK, "Caminata inicial", 120.0, 2, 0.0, null, null);
        Edge transit = new Edge("mb_1", "san-francisco", "sopocachi",
                TransportType.MINIBUS, "Minibús San Pedro - Sopocachi", 2500.0, 14, 2.0, "mb-sop", null);
        Edge walkFinal = new Edge("w_fin", "sopocachi", "user-dest",
                TransportType.WALK, "Caminata final", 150.0, 3, 0.0, null, null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(x).addNode(sf).addNode(sop).addNode(y)
                .addEdge(walkInit).addEdge(transit).addEdge(walkFinal)
                .build();

        MultimodalRouter router = new MultimodalRouter(graph);
        Set<TransportType> allowed = new java.util.HashSet<>(Arrays.asList(
                TransportType.WALK, TransportType.MINIBUS));

        RouteResult result = router.findRoute("user-origin", "user-dest",
                OptimizationCriterion.FASTEST, allowed);

        assertNotNull("Debe encontrar ruta con caminatas en extremos", result);
        assertEquals(3, result.getSegments().size());
        assertEquals(19, result.getTotalDurationMinutes()); // 2 + 14 + 3
        assertEquals(2.50, result.getTotalCost(), 0.001);
        assertEquals(0, result.getTransfers()); // Solo un vehículo
        assertEquals(TransportType.WALK, result.getSegments().get(0).getTransportType());
        assertEquals(TransportType.MINIBUS, result.getSegments().get(1).getTransportType());
        assertEquals(TransportType.WALK, result.getSegments().get(2).getTransportType());
    }

    @Test
    public void testProductionTransitGraphRouting() throws Exception {
        java.io.File file = new java.io.File("src/main/assets/transit_graph.json");
        if (!file.exists()) {
            file = new java.io.File("app/src/main/assets/transit_graph.json");
        }
        assertTrue("El archivo transit_graph.json debe existir", file.exists());

        byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
        String json = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);

        TransitGraph graph = TransitGraphParser.parse(json);
        MultimodalRouter router = new MultimodalRouter(graph);

        Set<TransportType> all = new java.util.HashSet<>(Arrays.asList(
                TransportType.WALK, TransportType.TELEFERICO, TransportType.MINIBUS, TransportType.MICRO));

        // Ruta Plaza Murillo -> Sopocachi
        RouteResult fastest = router.findRoute("plaza-murillo", "sopocachi-plaza-abaroa",
                OptimizationCriterion.FASTEST, all);
        assertNotNull("Debe calcular ruta Murillo -> Sopocachi", fastest);
        assertTrue(fastest.getTotalDurationMinutes() > 0);
        assertTrue(fastest.getSegments().size() >= 2);

        // Ruta Estación Central Teleférico -> Cementerio usando caminata y teleférico.
        // (Con la red actual un minibús puede ser más rápido; aquí se verifica
        // que el teleférico siga siendo una conexión válida de la red).
        Set<TransportType> caminataYTeleferico = new java.util.HashSet<>(Arrays.asList(
                TransportType.WALK, TransportType.TELEFERICO));
        RouteResult telRoute = router.findRoute("tel-estacion-central", "cementerio-general",
                OptimizationCriterion.FASTEST, caminataYTeleferico);
        assertNotNull("Debe calcular ruta Estación Central -> Cementerio", telRoute);
        assertTrue(telRoute.getUsedTransportTypes().contains(TransportType.TELEFERICO));
    }
    @Test
    public void testTransitGraphParser() throws Exception {
        String json = "{\n" +
                "  \"nodes\": [\n" +
                "    {\"id\": \"n1\", \"name\": \"Nodo 1\", \"latitude\": -16.49, \"longitude\": -68.13},\n" +
                "    {\"id\": \"n2\", \"name\": \"Nodo 2\", \"latitude\": -16.50, \"longitude\": -68.14}\n" +
                "  ],\n" +
                "  \"edges\": [\n" +
                "    {\"id\": \"e1\", \"from\": \"n1\", \"to\": \"n2\", \"type\": \"MINIBUS\", \"line\": \"Línea A\", \"distance\": 1500, \"duration\": 8, \"cost\": 2.0, \"routeId\": \"r1\", \"bidirectional\": true}\n" +
                "  ]\n" +
                "}";

        TransitGraph graph = TransitGraphParser.parse(json);
        assertNotNull(graph);
        assertNotNull(graph.getNode("n1"));
        assertNotNull(graph.getNode("n2"));
        assertEquals(1, graph.getOutgoingEdges("n1").size());
        assertEquals(1, graph.getOutgoingEdges("n2").size()); // Bidireccional
        assertEquals(TransportType.MINIBUS, graph.getOutgoingEdges("n1").get(0).getTransportType());
    }

    @Test
    public void testRoutePlannerWithRealCoordinates() throws Exception {
        java.io.File file = new java.io.File("src/main/assets/transit_graph.json");
        if (!file.exists()) {
            file = new java.io.File("app/src/main/assets/transit_graph.json");
        }
        byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
        String json = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);

        TransitGraph graph = TransitGraphParser.parse(json);
        RoutePlanner planner = new RoutePlanner(graph);

        Set<TransportType> all = new java.util.HashSet<>(Arrays.asList(
                TransportType.WALK, TransportType.TELEFERICO, TransportType.MINIBUS, TransportType.MICRO));

        // Origen: punto arbitrario cerca de Plaza Murillo (-16.4952, -68.1332)
        // Destino: punto arbitrario cerca de Sopocachi (-16.5120, -68.1275)
        RoutePlanner.RoutePlan plan = planner.calculateAlternatives(
                -16.4952, -68.1332, "Cerca de Murillo",
                -16.5120, -68.1275, "Cerca de Sopocachi",
                all
        );

        assertTrue("Debe encontrar alternativas", plan.hasAnyRoute());
        assertNotNull(plan.getFastest());
        assertNotNull(plan.getCheapest());
        assertNotNull(plan.getFewestTransfers());

        assertTrue(plan.getFastest().getTotalDurationMinutes() > 0);
        if (plan.getCheapest().getTotalCost() != null && plan.getFastest().getTotalCost() != null) {
            assertTrue(plan.getCheapest().getTotalCost() <= plan.getFastest().getTotalCost());
        }
    }

    @Test
    public void testSameLineConsecutiveSegmentsChargeOnce() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);
        Node c = new Node("C", "C", -16.51, -68.13);

        Edge e1 = new Edge("e1", "A", "B", TransportType.MINIBUS, "MB 1",
                500, 3, 0.0, "m1", null);
        Edge e2 = new Edge("e2", "B", "C", TransportType.MINIBUS, "MB 1",
                500, 3, 0.0, "m1", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c)
                .addEdge(e1).addEdge(e2)
                .build();

        RouteResult result = new MultimodalRouter(graph).findRoute("A", "C",
                OptimizationCriterion.FASTEST,
                Collections.singleton(TransportType.MINIBUS));

        assertNotNull(result);
        assertEquals(2, result.getSegments().size());
        // Un solo abordaje: el segundo tramo de la misma línea no vuelve a cobrar.
        assertEquals(2.50, result.getTotalCost(), 0.001);
        assertEquals(2.50, result.getSegments().get(0).getCost(), 0.001);
        assertEquals(0.0, result.getSegments().get(1).getCost(), 0.001);
    }

    @Test
    public void testWalkBetweenSameLineIsNewBoarding() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);
        Node c = new Node("C", "C", -16.51, -68.13);
        Node d = new Node("D", "D", -16.52, -68.13);

        Edge e1 = new Edge("e1", "A", "B", TransportType.MINIBUS, "MB 1",
                400, 4, 0.0, "m1", null);
        Edge walk = new Edge("w1", "B", "C", TransportType.WALK, "Caminata",
                150, 2, 0.0, null, null);
        Edge e2 = new Edge("e2", "C", "D", TransportType.MINIBUS, "MB 1",
                400, 4, 0.0, "m1", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c).addNode(d)
                .addEdge(e1).addEdge(walk).addEdge(e2)
                .build();

        RouteResult result = new MultimodalRouter(graph).findRoute("A", "D",
                OptimizationCriterion.FASTEST,
                new HashSet<>(Arrays.asList(TransportType.WALK, TransportType.MINIBUS)));

        assertNotNull(result);
        // La caminata rompe el abordaje: son dos boletos de minibús.
        assertEquals(5.00, result.getTotalCost(), 0.001);
    }

    @Test
    public void testTelefericoWalkBetweenStationsIsEstimated() {
        Node a = new Node("A", "Estación 1", -16.49, -68.13);
        Node b = new Node("B", "Estación 2", -16.50, -68.13);
        Node c = new Node("C", "Estación 3", -16.51, -68.13);
        Node d = new Node("D", "Estación 4", -16.52, -68.13);

        Edge line1 = new Edge("t1", "A", "B", TransportType.TELEFERICO, "Línea Roja",
                1000, 4, 0.0, "tel-roja", null);
        Edge walk = new Edge("w1", "B", "C", TransportType.WALK, "Caminata entre estaciones",
                200, 3, 0.0, null, null);
        Edge line2 = new Edge("t2", "C", "D", TransportType.TELEFERICO, "Línea Celeste",
                1000, 4, 0.0, "tel-celeste", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c).addNode(d)
                .addEdge(line1).addEdge(walk).addEdge(line2)
                .build();

        RouteResult result = new MultimodalRouter(graph).findRoute("A", "D",
                OptimizationCriterion.FASTEST,
                new HashSet<>(Arrays.asList(TransportType.WALK, TransportType.TELEFERICO)));

        assertNotNull(result);
        assertEquals(3, result.getSegments().size());
        // No se asume ni transbordo ni nueva primera línea: importe estimado.
        assertEquals(2.50, result.getTotalCost(), 0.001);
        assertEquals(3.00, result.getComparisonCost(), 0.001);
        assertEquals(com.atajo.app.routing.fare.FareStatus.ESTIMADO,
                result.getSegments().get(2).getFareStatus());
        assertTrue(result.getSegments().get(2).getFareCondition()
                .toLowerCase().contains("integraci"));
    }

    @Test
    public void testWalkIsFreeAndComparable() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);
        Edge walk = new Edge("w", "A", "B", TransportType.WALK, "Caminata",
                300, 4, 0.0, null, null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addEdge(walk).build();

        RouteResult result = new MultimodalRouter(graph).findRoute("A", "B",
                OptimizationCriterion.FASTEST,
                Collections.singleton(TransportType.WALK));

        assertNotNull(result);
        assertEquals(0.0, result.getTotalCost(), 0.001);
        assertEquals(0.0, result.getComparisonCost(), 0.001);
        assertTrue(result.isComparable());
        assertEquals(com.atajo.app.routing.fare.FareStatus.FREE,
                result.getSegments().get(0).getFareStatus());
    }

    @Test
    public void testCheapestPrefersComparableRoute() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);
        Node c = new Node("C", "C", -16.51, -68.13);

        // Ruta conocida: 12 min y Bs 5. Ruta sin referencia: 8 min y sin importe.
        Edge known = new Edge("known", "A", "C", TransportType.MINIBUS, "Conocida",
                1000, 12, 0.0, "known-line", null);
        Edge unknown1 = new Edge("u1", "A", "B", TransportType.MINIBUS, "Sin referencia",
                500, 4, 0.0, "unknown-line", null);
        Edge unknown2 = new Edge("u2", "B", "C", TransportType.MINIBUS, "Sin referencia",
                500, 4, 0.0, "unknown-line", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c)
                .addEdge(known).addEdge(unknown1).addEdge(unknown2)
                .build();

        RouteResult cheapest = new MultimodalRouter(graph, new TestFarePolicy())
                .findRoute("A", "C", OptimizationCriterion.CHEAPEST,
                        Collections.singleton(TransportType.MINIBUS));

        assertNotNull(cheapest);
        assertTrue("La ruta comparable debe tener prioridad", cheapest.isComparable());
        assertEquals("known-line", cheapest.getSegments().get(0).getRouteId());
    }

    @Test
    public void testCheapestWithTwoNonComparableRoutesUsesDuration() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);
        Node c = new Node("C", "C", -16.51, -68.13);

        Edge direct = new Edge("d", "A", "C", TransportType.MINIBUS, "Sin referencia",
                1000, 6, 0.0, "unknown-line", null);
        Edge part1 = new Edge("p1", "A", "B", TransportType.MINIBUS, "Sin referencia",
                500, 5, 0.0, "unknown-line", null);
        Edge part2 = new Edge("p2", "B", "C", TransportType.MINIBUS, "Sin referencia",
                500, 5, 0.0, "unknown-line", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c)
                .addEdge(direct).addEdge(part1).addEdge(part2)
                .build();

        RouteResult cheapest = new MultimodalRouter(graph, new TestFarePolicy())
                .findRoute("A", "C", OptimizationCriterion.CHEAPEST,
                        Collections.singleton(TransportType.MINIBUS));

        assertNotNull(cheapest);
        assertFalse(cheapest.isComparable());
        // Sin costos comparables decide la duración, no un importe inventado.
        assertEquals(6, cheapest.getTotalDurationMinutes());
        assertNull(cheapest.getTotalCost());
    }

    @Test
    public void testCheapestDoesNotUseNullAmountAsZero() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);
        Node c = new Node("C", "C", -16.51, -68.13);

        Edge known = new Edge("k", "A", "C", TransportType.MINIBUS, "Conocida",
                1000, 20, 0.0, "known-line", null);
        Edge unknown = new Edge("u", "A", "B", TransportType.MINIBUS, "Sin referencia",
                500, 5, 0.0, "unknown-line", null);
        Edge walk = new Edge("w", "B", "C", TransportType.WALK, "Caminata",
                100, 2, 0.0, null, null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addNode(c)
                .addEdge(known).addEdge(unknown).addEdge(walk)
                .build();

        RouteResult cheapest = new MultimodalRouter(graph, new TestFarePolicy())
                .findRoute("A", "C", OptimizationCriterion.CHEAPEST,
                        new HashSet<>(Arrays.asList(TransportType.WALK, TransportType.MINIBUS)));

        assertNotNull(cheapest);
        // La ruta sin importe no puede "ganar" como si costara 0.
        assertTrue(cheapest.isComparable());
        assertEquals("known-line", cheapest.getSegments().get(0).getRouteId());
    }

    @Test
    public void testFareTypeChangesCost() {
        Node a = new Node("A", "A", -16.49, -68.13);
        Node b = new Node("B", "B", -16.50, -68.13);

        Edge teleferico = new Edge("t", "A", "B", TransportType.TELEFERICO,
                "Línea Roja", 1000, 4, 0.0, "tel-roja", null);

        TransitGraph graph = new TransitGraph.Builder()
                .addNode(a).addNode(b).addEdge(teleferico).build();

        Set<TransportType> allowed = Collections.singleton(TransportType.TELEFERICO);

        RouteResult studentRoute = new MultimodalRouter(graph,
                com.atajo.app.routing.fare.FarePolicies.forType(FareType.STUDENT))
                .findRoute("A", "B", OptimizationCriterion.FASTEST, allowed);
        RouteResult generalRoute = new MultimodalRouter(graph,
                com.atajo.app.routing.fare.FarePolicies.forType(FareType.GENERAL))
                .findRoute("A", "B", OptimizationCriterion.FASTEST, allowed);

        assertNotNull(studentRoute);
        assertNotNull(generalRoute);
        assertEquals(1.50, studentRoute.getTotalCost(), 0.001);
        assertEquals(3.00, generalRoute.getTotalCost(), 0.001);
        assertEquals(com.atajo.app.routing.fare.FareStatus.PREFERENCIAL,
                studentRoute.getSegments().get(0).getFareStatus());
        assertEquals(com.atajo.app.routing.fare.FareStatus.REFERENCIAL,
                generalRoute.getSegments().get(0).getFareStatus());
    }

    /** Política de prueba: "unknown-line" no tiene importe comparable. */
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
