package com.atajo.app.routing;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TransitGraphParser {

    private TransitGraphParser() {
    }

    public static TransitGraph parse(String jsonString) throws JSONException {
        JSONObject root = new JSONObject(jsonString);
        TransitGraph.Builder builder = new TransitGraph.Builder();

        JSONArray nodesArray = root.optJSONArray("nodes");
        if (nodesArray != null) {
            for (int i = 0; i < nodesArray.length(); i++) {
                JSONObject n = nodesArray.getJSONObject(i);
                String id = n.getString("id");
                String name = n.getString("name");
                double lat = n.getDouble("latitude");
                double lng = n.getDouble("longitude");
                builder.addNode(new Node(id, name, lat, lng));
            }
        }

        JSONArray edgesArray = root.optJSONArray("edges");
        if (edgesArray != null) {
            for (int i = 0; i < edgesArray.length(); i++) {
                JSONObject e = edgesArray.getJSONObject(i);
                String id = e.getString("id");
                String from = e.getString("from");
                String to = e.getString("to");
                String typeStr = e.getString("type").toUpperCase(Locale.ROOT);
                TransportType type = TransportType.valueOf(typeStr);
                String line = e.optString("line", "");
                double distance = e.optDouble("distance", 0.0);
                int duration = e.optInt("duration", 1);
                // Las tarifas viven en FarePolicy; el grafo no es una fuente de precios.
                double cost = 0.0;
                String routeId = e.optString("routeId", null);
                if (routeId != null && routeId.trim().isEmpty()) {
                    routeId = null;
                }
                boolean bidirectional = e.optBoolean("bidirectional", false);

                List<Edge.GeoPoint> path = null;
                JSONArray pathArray = e.optJSONArray("path");
                if (pathArray != null) {
                    path = new ArrayList<>();
                    for (int p = 0; p < pathArray.length(); p++) {
                        JSONObject pt = pathArray.getJSONObject(p);
                        path.add(new Edge.GeoPoint(pt.getDouble("latitude"), pt.getDouble("longitude")));
                    }
                }

                Edge edge = new Edge(id, from, to, type, line, distance, duration, cost, routeId, path);
                if (bidirectional) {
                    builder.addBidirectionalEdge(edge, id + "_rev");
                } else {
                    builder.addEdge(edge);
                }
            }
        }

        return builder.build();
    }
}
