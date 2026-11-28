package com.atajo.app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.models.Place;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Verifica el catálogo de plazas que alimenta "Llegar rápido".
 * Lee los assets reales del proyecto, sin Android.
 */
public class PlazaCatalogTest {

    private static List<Place> places;

    @BeforeClass
    public static void loadCatalog() throws Exception {
        places = PlazaParser.parse(readAsset("src/main/assets/plazas.json"));
    }

    static String readAsset(String path) throws Exception {
        File file = new File(path);
        if (!file.exists()) {
            file = new File("app/" + path);
        }
        assertTrue("No se encontró el asset " + path, file.exists());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void cargaLasNuevePlazas() {
        List<Place> plazas = PlazaParser.byCategory(places, PlazaParser.CATEGORY_PLAZA);
        assertEquals("Deben existir 9 plazas", 9, plazas.size());

        Set<String> ids = new HashSet<>();
        for (Place plaza : plazas) {
            ids.add(plaza.getId());
        }
        Set<String> esperados = new HashSet<>();
        esperados.add("plaza-murillo");
        esperados.add("plaza-san-francisco");
        esperados.add("plaza-sucre");
        esperados.add("plaza-venezuela");
        esperados.add("plaza-estudiante");
        esperados.add("plaza-riosinho");
        esperados.add("plaza-espana");
        esperados.add("plaza-bolivia");
        esperados.add("plaza-umsa");
        assertEquals("Faltan plazas en el catálogo", esperados, ids);
    }

    @Test
    public void todasLasPlazasTienenCoordenadasVerificadas() {
        for (Place plaza : PlazaParser.byCategory(places, PlazaParser.CATEGORY_PLAZA)) {
            assertTrue(plaza.getId() + " sin ubicación", plaza.hasLocation());
            // Zona urbana de La Paz (centro, Sopocachi, San Pedro, Periférica).
            assertTrue(plaza.getId() + " fuera de La Paz",
                    plaza.getLatitude() < -16.47 && plaza.getLatitude() > -16.56);
            assertTrue(plaza.getId() + " fuera de La Paz",
                    plaza.getLongitude() < -68.05 && plaza.getLongitude() > -68.18);
            assertFalse(plaza.getId() + " sin nombre", plaza.getName().trim().isEmpty());
            assertFalse(plaza.getId() + " sin zona", plaza.getZone().trim().isEmpty());
            assertFalse(plaza.getId() + " sin descripción",
                    plaza.getShortDescription().trim().isEmpty());
        }
    }

    @Test
    public void buscaUnaPlazaPorNombre() {
        assertEquals("plaza-murillo", PlazaParser.findByName(places, "Plaza Murillo").getId());
        assertEquals("plaza-venezuela",
                PlazaParser.findByName(places, "plaza venezuela").getId());
        assertEquals("plaza-espana",
                PlazaParser.findByName(places, "Plaza España").getId());
        assertEquals("plaza-estudiante",
                PlazaParser.findByName(places, "Plaza del Estudiante").getId());
        assertNotNull(PlazaParser.findByName(places, "Franz Tamayo"));
    }

    @Test
    public void elOrigenPorDefectoEsInformaticaUmsa() {
        Place origen = PlazaParser.findById(places, PlazaRepository.DEFAULT_ORIGIN_ID);
        assertNotNull("Debe existir el origen por defecto", origen);
        assertEquals("umsa-informatica", origen.getId());
        assertTrue(origen.getName().contains("Informática"));
        assertTrue(origen.getZone().contains("Villazón"));
        assertTrue(origen.hasLocation());
        assertEquals(-16.503833, origen.getLatitude(), 1e-6);
        assertEquals(-68.129468, origen.getLongitude(), 1e-6);

        // No debe confundirse con el campus de Cota Cota.
        double distanciaCotaCota = RouteDistance.between(
                origen.getLatitude(), origen.getLongitude(), -16.5385, -68.0655);
        assertTrue("El origen no debe ser Cota Cota", distanciaCotaCota > 5000);
    }

    @Test
    public void losIdentificadoresSonUnicos() {
        Set<String> ids = new HashSet<>();
        for (Place place : places) {
            assertTrue("Id repetido: " + place.getId(), ids.add(place.getId()));
        }
    }

    @Test
    public void laCategoriaPlazaNoAlteraLasCategoriasDeTurismo() throws Exception {
        JSONObject root = new JSONObject(readAsset("src/main/assets/places.json"));
        JSONArray items = root.getJSONArray("places");
        Set<String> categorias = new HashSet<>();
        for (int i = 0; i < items.length(); i++) {
            String categoria = items.getJSONObject(i).getString("category");
            assertFalse("Turismo no debe usar la categoría plaza", "plaza".equals(categoria));
            categorias.add(categoria);
        }
        assertTrue(categorias.contains("patrimonio"));
        assertTrue(categorias.contains("mirador"));
        assertTrue(categorias.contains("museo"));
        assertTrue(categorias.contains("naturaleza"));
        assertTrue(categorias.contains("gastronomia"));
    }

    /** Distancia Haversine local para no depender del motor de rutas en este test. */
    private static final class RouteDistance {
        static double between(double lat1, double lon1, double lat2, double lon2) {
            double r = 6371000.0;
            double dLat = Math.toRadians(lat2 - lat1);
            double dLon = Math.toRadians(lon2 - lon1);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                    + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                    * Math.sin(dLon / 2) * Math.sin(dLon / 2);
            return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        }
    }
}
