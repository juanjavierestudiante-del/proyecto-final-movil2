package com.atajo.app.data;

import android.content.Context;

import com.atajo.app.models.Place;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * Repositorio local de plazas y puntos de referencia para "Llegar rápido".
 *
 * Se mantiene separado de {@link PlaceRepository} para que las plazas no
 * alteren las categorías ni los filtros del módulo Turismo.
 */
public final class PlazaRepository {

    public static final String DEFAULT_ORIGIN_ID = "umsa-informatica";

    private static final String ASSETS_FILE = "plazas.json";
    private static PlazaRepository instance;

    private final List<Place> places;

    private PlazaRepository(Context context) {
        this.places = load(context.getApplicationContext());
    }

    public static synchronized PlazaRepository getInstance(Context context) {
        if (instance == null) {
            instance = new PlazaRepository(context);
        }
        return instance;
    }

    public List<Place> getAll() {
        return Collections.unmodifiableList(places);
    }

    public List<Place> getPlazas() {
        return PlazaParser.byCategory(places, PlazaParser.CATEGORY_PLAZA);
    }

    public Place findById(String id) {
        return PlazaParser.findById(places, id);
    }

    public Place findByName(String name) {
        return PlazaParser.findByName(places, name);
    }

    /**
     * Origen por defecto de la demo: Carrera de Informática UMSA.
     * Si el asset no estuviera disponible, devuelve null y la pantalla
     * mantiene el origen editable sin coordenadas.
     */
    public Place getDefaultOrigin() {
        return findById(DEFAULT_ORIGIN_ID);
    }

    private List<Place> load(Context context) {
        try (InputStream stream = context.getAssets().open(ASSETS_FILE);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(stream, StandardCharsets.UTF_8))) {

            StringBuilder json = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }
            return PlazaParser.parse(json.toString());
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("No se pudo leer " + ASSETS_FILE, e);
        }
    }
}
