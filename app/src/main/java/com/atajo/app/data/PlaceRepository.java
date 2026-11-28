package com.atajo.app.data;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;

import com.atajo.app.models.Place;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Repositorio local de lugares turísticos. Lee assets/places.json una sola vez
 * y resuelve las ilustraciones por nombre.
 */
public final class PlaceRepository {

    private static final String ASSETS_FILE = "places.json";
    private static PlaceRepository instance;

    private final List<Place> places;

    private PlaceRepository(Context context) {
        this.places = loadPlaces(context.getApplicationContext());
    }

    public static synchronized PlaceRepository getInstance(Context context) {
        if (instance == null) {
            instance = new PlaceRepository(context);
        }
        return instance;
    }

    public List<Place> getAll() {
        return Collections.unmodifiableList(places);
    }

    public List<Place> getByCategory(String category) {
        if (category == null || category.isEmpty() || "all".equals(category)) {
            return getAll();
        }
        List<Place> filtered = new ArrayList<>();
        for (Place place : places) {
            if (category.equals(place.getCategory())) {
                filtered.add(place);
            }
        }
        return filtered;
    }

    public List<Place> getFeatured() {
        List<Place> featured = new ArrayList<>();
        for (Place place : places) {
            if (place.isFeatured()) {
                featured.add(place);
            }
        }
        return featured;
    }

    public Place findById(String id) {
        for (Place place : places) {
            if (place.getId().equals(id)) {
                return place;
            }
        }
        return null;
    }

    public Place findByName(String name) {
        if (name == null) {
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

    private List<Place> loadPlaces(Context context) {
        List<Place> result = new ArrayList<>();
        try (InputStream stream = context.getAssets().open(ASSETS_FILE);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(stream, StandardCharsets.UTF_8))) {

            StringBuilder json = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }

            JSONObject root = new JSONObject(json.toString());
            JSONArray items = root.getJSONArray("places");
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                JSONArray highlightsJson = item.optJSONArray("highlights");
                List<String> highlights = new ArrayList<>();
                if (highlightsJson != null) {
                    for (int j = 0; j < highlightsJson.length(); j++) {
                        highlights.add(highlightsJson.getString(j));
                    }
                }

                result.add(new Place(
                        item.getString("id"),
                        item.getString("name"),
                        item.getString("category"),
                        item.optString("zone"),
                        item.optDouble("latitude", 0d),
                        item.optDouble("longitude", 0d),
                        item.optString("idealFor"),
                        item.optString("shortDescription"),
                        item.optString("description"),
                        resolveDrawable(context, item.optString("image")),
                        highlights,
                        item.optBoolean("featured")
                ));
            }
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("No se pudo leer " + ASSETS_FILE, e);
        }
        return result;
    }

    @SuppressLint("DiscouragedApi")
    private int resolveDrawable(Context context, String name) {
        if (name == null || name.isEmpty()) {
            return 0;
        }
        Resources resources = context.getResources();
        return resources.getIdentifier(name, "drawable", context.getPackageName());
    }
}
