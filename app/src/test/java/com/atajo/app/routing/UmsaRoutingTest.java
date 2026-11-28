package com.atajo.app.routing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.data.PlazaParser;
import com.atajo.app.models.Place;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pruebas de la red multimodal de la Fase 05: nodos de plazas, geometrías
 * peatonales reales y rutas desde la Carrera de Informática UMSA.
 */
public class UmsaRoutingTest {

    private static final Set<TransportType> TODOS = EnumSet.of(
            TransportType.WALK, TransportType.MINIBUS,
            TransportType.MICRO, TransportType.TELEFERICO);

    /** Rutas que se preparan para la presentación. */
    private static final List<String> DESTINOS_DEMO = Arrays.asList(
            "plaza-murillo",
            "plaza-san-francisco",
            "plaza-estudiante",
            "plaza-espana",
            "plaza-riosinho");

    private static TransitGraph graph;
    private static List<Place> plazas;

    @BeforeClass
    public static void loadAssets() throws Exception {
        graph = TransitGraphParser.parse(readAsset("src/main/assets/transit_graph.json"));
        plazas = PlazaParser.parse(readAsset("src/main/assets/plazas.json"));
    }

    static String readAsset(String path) throws Exception {
        File file = new File(path);
        if (!file.exists()) {
            file = new File("app/" + path);
        }
        assertTrue("No se encontró el asset " + path, file.exists());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    private static Place plaza(String id) {
        Place place = PlazaParser.findById(plazas, id);
        assertNotNull("Falta la plaza " + id, place);
        return place;
    }

    private static RoutePlanner.RoutePlan planDesdeUmsa(String destinoId) {
        Place origen = plaza("umsa-informatica");
        Place destino = plaza(destinoId);
        return new RoutePlanner(graph).calculateAlternatives(
                origen.getLatitude(), origen.getLongitude(), origen.getName(),
                destino.getLatitude(), destino.getLongitude(), destino.getName(),
                TODOS);
    }

    @Test
    public void elGrafoContieneUmsaYTodasLasPlazas() {
        assertNotNull(graph.getNode("umsa-informatica"));
        for (Place plaza : PlazaParser.byCategory(plazas, PlazaParser.CATEGORY_PLAZA)) {
            Node nodo = graph.getNode(plaza.getId());
            if (nodo == null) {
                // Algunas plazas reutilizan un nodo existente (p. ej. san-francisco):
                // se comprueba que exista un nodo en sus coordenadas verificadas.
                nodo = nodoEnCoordenadas(plaza.getLatitude(), plaza.getLongitude());
            }
            assertNotNull("Falta el nodo de " + plaza.getId(), nodo);
        }
        assertNotNull(graph.getNode("plaza-murillo"));
        assertNotNull(graph.getNode("san-francisco"));
    }

    private static Node nodoEnCoordenadas(double lat, double lng) {
        for (Node node : graph.getAllNodes().values()) {
            if (RoutePlanner.distanceMeters(lat, lng,
                    node.getLatitude(), node.getLongitude()) <= 5.0) {
                return node;
            }
        }
        return null;
    }

    @Test
    public void todasLasCaminatasTienenGeometriaDeCalles() {
        int revisadas = 0;
        for (Node node : graph.getAllNodes().values()) {
            for (Edge edge : graph.getOutgoingEdges(node.getId())) {
                if (edge.getTransportType() != TransportType.WALK) {
                    continue;
                }
                revisadas++;
                assertNotNull("Caminata sin geometría: " + edge.getId(), edge.getPath());
                assertTrue("Caminata sin puntos: " + edge.getId(),
                        edge.getPath().size() >= 2);

                Node from = graph.getNode(edge.getFromNodeId());
                Node to = graph.getNode(edge.getToNodeId());
                Edge.GeoPoint first = edge.getPath().get(0);
                Edge.GeoPoint last = edge.getPath().get(edge.getPath().size() - 1);
                assertEquals(edge.getId() + " no empieza en el nodo",
                        from.getLatitude(), first.getLatitude(), 1e-6);
                assertEquals(edge.getId() + " no empieza en el nodo",
                        from.getLongitude(), first.getLongitude(), 1e-6);
                assertEquals(edge.getId() + " no termina en el nodo",
                        to.getLatitude(), last.getLatitude(), 1e-6);
                assertEquals(edge.getId() + " no termina en el nodo",
                        to.getLongitude(), last.getLongitude(), 1e-6);
            }
        }
        assertTrue("No se revisaron caminatas", revisadas > 0);
    }

    @Test
    public void calculaRutasDesdeUmsaHaciaLasPlazasDeLaDemo() {
        for (String destinoId : DESTINOS_DEMO) {
            RoutePlanner.RoutePlan plan = planDesdeUmsa(destinoId);
            assertTrue("Sin ruta desde UMSA hacia " + destinoId, plan.hasAnyRoute());

            RouteResult ruta = plan.getFastest();
            assertNotNull("Sin alternativa más rápida hacia " + destinoId, ruta);
            assertFalse("Ruta vacía hacia " + destinoId, ruta.getSegments().isEmpty());
            assertTrue("Duración inválida hacia " + destinoId,
                    ruta.getTotalDurationMinutes() > 0);
            assertTrue("Distancia inválida hacia " + destinoId,
                    ruta.getTotalDistanceMeters() > 0);

            for (RouteSegment segmento : ruta.getSegments()) {
                if (segmento.getTransportType() == TransportType.WALK) {
                    assertFalse("Caminata estimada (sin geometría) en la ruta a "
                                    + destinoId + ": " + segmento.getInstruction(),
                            segmento.getPath().isEmpty());
                }
            }

            System.out.println("UMSA -> " + destinoId
                    + " | " + ruta.getTotalDurationMinutes() + " min"
                    + " | " + Math.round(ruta.getTotalDistanceMeters()) + " m"
                    + " | Bs " + ruta.getTotalCost()
                    + " | " + ruta.getTransfers() + " transbordos");
            for (RouteSegment segmento : ruta.getSegments()) {
                System.out.println("   - " + segmento.getTransportType()
                        + " " + segmento.getInstruction()
                        + " [" + segmento.getPath().size() + " pts]");
            }
            RouteResult economica = plan.getCheapest();
            RouteResult menos = plan.getFewestTransfers();
            System.out.println("   economica: " + economica.getTotalDurationMinutes()
                    + " min / Bs " + economica.getTotalCost()
                    + " | menos transbordos: " + menos.getTotalDurationMinutes()
                    + " min / Bs " + menos.getTotalCost()
                    + " / " + menos.getTransfers() + " tr.");
        }
    }

    @Test
    public void conservaElOrigenUmsaAlElegirUnaPlazaComoDestino() {
        RoutePlanner.RoutePlan plan = planDesdeUmsa("plaza-murillo");
        assertTrue(plan.hasAnyRoute());
        RouteSegment primero = plan.getFastest().getSegments().get(0);
        assertEquals("La ruta debe partir del nodo de Informática UMSA",
                "umsa-informatica", primero.getFromNodeId());
        assertTrue("El origen debe ser Informática UMSA",
                primero.getFromNodeName().contains("Informática UMSA"));
        assertTrue("El destino debe ser Plaza Murillo",
                plan.getFastest().getSegments()
                        .get(plan.getFastest().getSegments().size() - 1)
                        .getToNodeName().contains("Plaza Murillo"));
    }

    @Test
    public void mantieneLosTresCriteriosDeOptimizacion() {
        RoutePlanner.RoutePlan plan = planDesdeUmsa("plaza-espana");
        RouteResult rapida = plan.getFastest();
        RouteResult economica = plan.getCheapest();
        RouteResult menosTransbordos = plan.getFewestTransfers();

        assertNotNull(rapida);
        assertNotNull(economica);
        assertNotNull(menosTransbordos);
        assertEquals(OptimizationCriterion.FASTEST, rapida.getCriterion());
        assertEquals(OptimizationCriterion.CHEAPEST, economica.getCriterion());
        assertEquals(OptimizationCriterion.FEWEST_TRANSFERS,
                menosTransbordos.getCriterion());

        assertTrue("La más económica no puede costar más que la más rápida",
                economica.getTotalCost() <= rapida.getTotalCost() + 1e-6);
        assertTrue("La de menos transbordos no puede tener más que la más rápida",
                menosTransbordos.getTransfers() <= rapida.getTransfers());
    }

    @Test
    public void noInventaConexionesDeTransporte() {
        Set<String> rutasDocumentadas = new HashSet<>(Arrays.asList(
                "tel-roja", "mb-42", "mb-353", "micro-ch", "mb-131", "mb-202"));
        for (Node node : graph.getAllNodes().values()) {
            for (Edge edge : graph.getOutgoingEdges(node.getId())) {
                if (edge.getTransportType() == TransportType.WALK) {
                    assertEquals("Una caminata no debe tener costo", 0.0,
                            edge.getCost(), 1e-9);
                    continue;
                }
                assertNotNull("Transporte sin línea: " + edge.getId(), edge.getRouteId());
                assertTrue("Línea de transporte no documentada: " + edge.getRouteId(),
                        rutasDocumentadas.contains(edge.getRouteId()));
            }
        }
    }

    @Test
    public void noDuplicaSegmentosNiRepiteNodos() {
        for (String destinoId : DESTINOS_DEMO) {
            List<RouteSegment> segmentos = planDesdeUmsa(destinoId).getFastest().getSegments();
            Set<String> visitados = new HashSet<>();
            Set<String> tramos = new HashSet<>();
            visitados.add("__user_origin__");
            for (RouteSegment segmento : segmentos) {
                String tramo = segmento.getFromNodeId() + ">" + segmento.getToNodeId()
                        + ":" + segmento.getTransportType();
                assertTrue("Segmento repetido en " + destinoId + ": " + tramo,
                        tramos.add(tramo));
                assertTrue("La ruta a " + destinoId + " repite el nodo "
                                + segmento.getToNodeId(),
                        visitados.add(segmento.getToNodeId()));
            }
            for (int i = 1; i < segmentos.size(); i++) {
                assertEquals("Segmentos desconectados en " + destinoId,
                        segmentos.get(i - 1).getToNodeId(),
                        segmentos.get(i).getFromNodeId());
            }
        }
    }

    @Test
    public void informaCuandoElDestinoNoTieneConexion() {
        Place origen = plaza("umsa-informatica");
        // Valle de la Luna: fuera del radio peatonal de la red demostrativa.
        RoutePlanner.RoutePlan plan = new RoutePlanner(graph).calculateAlternatives(
                origen.getLatitude(), origen.getLongitude(), origen.getName(),
                -16.5667, -68.0833, "Valle de la Luna", TODOS);
        assertFalse("No debe inventar una ruta hasta un destino sin conexión",
                plan.hasAnyRoute());
    }

    @Test
    public void lasPlazasNoSeConectanEntreSiDeFormaArbitraria() {
        // Solo deben existir caminatas entre plazas si hay un tramo urbano real:
        // se exige geometría de calles y una distancia coherente con el trazado.
        List<String> idsPlazas = new ArrayList<>();
        for (Place plaza : PlazaParser.byCategory(plazas, PlazaParser.CATEGORY_PLAZA)) {
            idsPlazas.add(plaza.getId());
        }
        for (Node node : graph.getAllNodes().values()) {
            if (!idsPlazas.contains(node.getId())) {
                continue;
            }
            for (Edge edge : graph.getOutgoingEdges(node.getId())) {
                if (!idsPlazas.contains(edge.getToNodeId())) {
                    continue;
                }
                assertNotNull("Plaza conectada sin geometría: " + edge.getId(),
                        edge.getPath());
                double tramo = 0.0;
                List<Edge.GeoPoint> puntos = edge.getPath();
                for (int i = 1; i < puntos.size(); i++) {
                    tramo += RoutePlanner.distanceMeters(
                            puntos.get(i - 1).getLatitude(), puntos.get(i - 1).getLongitude(),
                            puntos.get(i).getLatitude(), puntos.get(i).getLongitude());
                }
                assertEquals("Distancia incoherente con la geometría en " + edge.getId(),
                        edge.getDistanceMeters(), tramo, edge.getDistanceMeters() * 0.5);
            }
        }
    }
}
