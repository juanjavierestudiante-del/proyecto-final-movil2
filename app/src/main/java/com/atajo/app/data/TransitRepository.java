package com.atajo.app.data;

import android.content.Context;

import com.atajo.app.routing.TransitGraph;
import com.atajo.app.routing.TransitGraphParser;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class TransitRepository {

    private static final String ASSET_FILE = "transit_graph.json";
    private static TransitRepository instance;

    private final TransitGraph graph;

    private TransitRepository(Context context) {
        this.graph = loadGraph(context.getApplicationContext());
    }

    public static synchronized TransitRepository getInstance(Context context) {
        if (instance == null) {
            instance = new TransitRepository(context);
        }
        return instance;
    }

    public TransitGraph getGraph() {
        return graph;
    }

    private TransitGraph loadGraph(Context context) {
        try (InputStream stream = context.getAssets().open(ASSET_FILE);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(stream, StandardCharsets.UTF_8))) {

            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return TransitGraphParser.parse(sb.toString());
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("Error al cargar la red de transporte: " + ASSET_FILE, e);
        }
    }
}
