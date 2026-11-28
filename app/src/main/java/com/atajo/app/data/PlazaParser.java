package com.atajo.app.data;

import com.atajo.app.models.Place;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parser del catálogo de plazas y puntos de referencia (assets/plazas.json).
 *
 * Es estático y no depende de Android para poder verificarlo con pruebas
 * unitarias. Las plazas viven en su propio archivo para no alterar las
 * categorías del módulo Turismo.
 */
public final class PlazaParser {

    public static final String CATEGORY_PLAZA = "plaza";
    public static final String CATEGORY_REFERENCE = "referencia";

    private PlazaParser() {
    }

    public static List<Place> parse(String jsonString) throws JSONException {
        List<Place> result = new ArrayList<>();
        if (jsonString == null || jsonString.trim().isEmpty()) {
            return result;
        }

        JSONObject root = new JSONObject(jsonString);
        JSONArray items = root.optJSONArray("places");
        if (items == null) {
            return result;
        }

        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            List<String> highlights = new ArrayList<>();
            JSONArray highlightsJson = item.optJSONArray("highlights");
            if (highlightsJson != null) {
                for (int j = 0; j < highlightsJson.length(); j++) {
                    highlights.add(highlightsJson.getString(j));
                }
            }

            result.add(new Place(
                    item.getString("id"),
                    item.getString("name"),
                    item.optString("category", CATEGORY_PLAZA),
                    item.optString("zone"),
                    item.optDouble("latitude", 0d),
                    item.optDouble("longitude", 0d),
                    item.optString("idealFor"),
                    item.optString("shortDescription"),
                    item.optString("description"),
                    0,
                    highlights,
                    item.optBoolean("featured")
            ));
        }
        return result;
    }

    public static List<Place> byCategory(List<Place> places, String category) {
        List<Place> filtered = new ArrayList<>();
        if (places == null || category == null) {
            return filtered;
        }
        for (Place place : places) {
            if (category.equals(place.getCategory())) {
                filtered.add(place);
            }
        }
        return filtered;
    }

    public static Place findById(List<Place> places, String id) {
        if (places == null || id == null) {
            return null;
        }
        for (Place place : places) {
            if (id.equals(place.getId())) {
                return place;
            }
        }
        return null;
    }

    /**
     * Búsqueda por nombre: primero coincidencia exacta (sin distinguir mayúsculas)
     * y luego coincidencia parcial, igual que el repositorio de Turismo.
     */
    public static Place findByName(List<Place> places, String name) {
        if (places == null || name == null) {
            return null;
        }
        String query = name.trim();
        if (query.isEmpty()) {
            return null;
        }
        for (Place place : places) {
            if (place.getName().equalsIgnoreCase(query)) {
                return place;
            }
        }
        String lower = query.toLowerCase(Locale.ROOT);
        for (Place place : places) {
            if (place.getName().toLowerCase(Locale.ROOT).contains(lower)) {
                return place;
            }
        }
        return null;
    }
}
