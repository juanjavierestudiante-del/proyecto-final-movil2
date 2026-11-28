package com.atajo.app.routing;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Edge {
    private final String id;
    private final String fromNodeId;
    private final String toNodeId;
    private final TransportType transportType;
    private final String lineName;
    private final double distanceMeters;
    private final int durationMinutes;
    private final double cost;
    private final String routeId;
    private final List<GeoPoint> path;

    public Edge(String id, String fromNodeId, String toNodeId,
                TransportType transportType, String lineName,
                double distanceMeters, int durationMinutes, double cost,
                String routeId, List<GeoPoint> path) {
        this.id = Objects.requireNonNull(id, "id no puede ser null");
        this.fromNodeId = Objects.requireNonNull(fromNodeId, "fromNodeId no puede ser null");
        this.toNodeId = Objects.requireNonNull(toNodeId, "toNodeId no puede ser null");
        this.transportType = Objects.requireNonNull(transportType, "transportType no puede ser null");
        this.lineName = lineName != null ? lineName : "";
        this.distanceMeters = distanceMeters;
        this.durationMinutes = durationMinutes;
        this.cost = cost;
        this.routeId = routeId;
        this.path = path != null ? Collections.unmodifiableList(path) : Collections.emptyList();
    }

    public String getId() {
        return id;
    }

    public String getFromNodeId() {
        return fromNodeId;
    }

    public String getToNodeId() {
        return toNodeId;
    }

    public TransportType getTransportType() {
        return transportType;
    }

    public String getLineName() {
        return lineName;
    }

    public double getDistanceMeters() {
        return distanceMeters;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public double getCost() {
        return cost;
    }

    public String getRouteId() {
        return routeId;
    }

    public List<GeoPoint> getPath() {
        return path;
    }

    public static final class GeoPoint {
        private final double latitude;
        private final double longitude;

        public GeoPoint(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }
    }
}
