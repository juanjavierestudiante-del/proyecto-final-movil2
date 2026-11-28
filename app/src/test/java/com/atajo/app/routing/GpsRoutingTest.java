package com.atajo.app.routing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.routing.fare.FarePolicies;
import com.atajo.app.routing.fare.FarePolicy;
import com.atajo.app.routing.fare.FareType;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumSet;
import java.util.Set;

/**
 * Verifica la conexion GPS -> red: distancia/tiempo contados una vez, enlace
 * estimado sin geometria y limite de cobertura.
 */
public class GpsRoutingTest {

    private static final Set<TransportType> TODOS = EnumSet.of(
            TransportType.WALK, TransportType.MINIBUS,
            TransportType.MICRO, TransportType.TELEFERICO);

    private static final double UMSA_LAT = -16.503833;
    private static final double UMSA_LNG = -68.129468;
    private static final double DEST_LAT = -16.495706;
    private static final double DEST_LNG = -68.133557;
    private static final double GPS_LAT = -16.502933; // ~100 m al norte de UMSA
    private static final double GPS_LNG = -68.129468;

    private static TransitGraph graph;
    private static final FarePolicy POLICY = FarePolicies.forType(FareType.STUDENT);

    @BeforeClass
    public static void loadGraph() throws Exception {
        File file = new File("src/main/assets/transit_graph.json");
        if (!file.exists()) {
            file = new File("app/src/main/assets/transit_graph.json");
        }
        assertTrue("No se encontro transit_graph.json", file.exists());
        String json = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        graph = TransitGraphParser.parse(json);
    }

    @Test
    public void gpsDentroDeCoberturaCuentaElEnlaceUnaVez() {
        RoutePlanner planner = new RoutePlanner(graph);

        RoutePlanner.RoutePlan gpsPlan = planner.calculateGpsAlternatives(
                GPS_LAT, GPS_LNG, "Mi ubicacion",
                DEST_LAT, DEST_LNG, "Plaza Murillo",
                TODOS, POLICY);
        assertTrue("Debe haber ruta desde una ubicacion dentro de cobertura",
                gpsPlan.hasAnyRoute());
        RouteResult gps = gpsPlan.getFastest();
        assertNotNull(gps);
        assertFalse(gps.getSegments().isEmpty());

        RouteSegment first = gps.getSegments().get(0);
        assertEquals(TransportType.WALK, first.getTransportType());
        assertEquals("__user_origin__", first.getFromNodeId());
        double link = first.getDistanceMeters();
        assertTrue("El enlace debe medir cerca de 100 m, fue " + link,
                link > 80.0 && link < 130.0);
        assertTrue("El enlace no tiene geometria real", first.getPath().isEmpty());
        assertTrue("La instruccion debe marcar el tramo estimado",
                first.getInstruction().toLowerCase().contains("estimado"));

        RoutePlanner.RoutePlan nodePlan = planner.calculateAlternatives(
                UMSA_LAT, UMSA_LNG, "Carrera de Informatica UMSA",
                DEST_LAT, DEST_LNG, "Plaza Murillo",
                TODOS, POLICY);
        assertTrue(nodePlan.hasAnyRoute());
        RouteResult node = nodePlan.getFastest();

        assertEquals("La distancia total debe sumar el enlace una sola vez",
                node.getTotalDistanceMeters() + link,
                gps.getTotalDistanceMeters(), 1.0);
        assertEquals("El tiempo total debe sumar el enlace una sola vez",
                node.getTotalDurationMinutes() + first.getDurationMinutes(),
                gps.getTotalDurationMinutes());
    }

    @Test
    public void gpsFueraDeCoberturaNoPresentaRuta() {
        RoutePlanner planner = new RoutePlanner(graph);
        // Valle de la Luna: muy lejos de cualquier nodo de la red demostrativa.
        RoutePlanner.RoutePlan plan = planner.calculateGpsAlternatives(
                -16.5667, -68.0833, "Mi ubicacion",
                DEST_LAT, DEST_LNG, "Plaza Murillo",
                TODOS, POLICY);

        assertFalse(plan.hasAnyRoute());
        assertEquals(RoutePlanner.REASON_NO_PEDESTRIAN_CONNECTION,
                plan.getNoRouteReason());
    }

    @Test
    public void gpsSobreUnNodoNoDuplicaDistancia() {
        RoutePlanner planner = new RoutePlanner(graph);
        RoutePlanner.RoutePlan plan = planner.calculateGpsAlternatives(
                UMSA_LAT, UMSA_LNG, "Mi ubicacion",
                DEST_LAT, DEST_LNG, "Plaza Murillo",
                TODOS, POLICY);

        assertTrue(plan.hasAnyRoute());
        RouteResult gps = plan.getFastest();

        RoutePlanner.RoutePlan nodePlan = planner.calculateAlternatives(
                UMSA_LAT, UMSA_LNG, "Carrera de Informatica UMSA",
                DEST_LAT, DEST_LNG, "Plaza Murillo",
                TODOS, POLICY);
        assertTrue(nodePlan.hasAnyRoute());
        assertEquals("Sobre el nodo no se agrega distancia extra",
                nodePlan.getFastest().getTotalDistanceMeters(),
                gps.getTotalDistanceMeters(), 1.0);
        // El enlace de longitud cero no aparece como paso adicional.
        for (RouteSegment seg : gps.getSegments()) {
            assertFalse("__user_origin__".equals(seg.getFromNodeId())
                    && seg.getDistanceMeters() == 0.0);
        }
    }
}
