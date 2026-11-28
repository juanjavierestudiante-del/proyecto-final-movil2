package com.atajo.app.routing;

import com.atajo.app.routing.fare.FareStatus;

import java.util.Collections;
import java.util.List;

public final class RouteSegment {
    private final String fromNodeId;
    private final String fromNodeName;
    private final String toNodeId;
    private final String toNodeName;
    private final TransportType transportType;
    private final String lineName;
    private final double distanceMeters;
    private final int durationMinutes;
    private final Double cost;
    private final String routeId;
    private final List<Edge.GeoPoint> path;
    private final String instruction;
    private final FareStatus fareStatus;
    private final String fareCondition;

    public RouteSegment(String fromNodeId, String fromNodeName,
                        String toNodeId, String toNodeName,
                        TransportType transportType, String lineName,
                        double distanceMeters, int durationMinutes, Double cost,
                        String routeId, List<Edge.GeoPoint> path, String instruction,
                        FareStatus fareStatus, String fareCondition) {
        this.fromNodeId = fromNodeId;
        this.fromNodeName = fromNodeName;
        this.toNodeId = toNodeId;
        this.toNodeName = toNodeName;
        this.transportType = transportType;
        this.lineName = lineName != null ? lineName : "";
        this.distanceMeters = distanceMeters;
        this.durationMinutes = durationMinutes;
        this.cost = cost;
        this.routeId = routeId;
        this.path = path != null ? Collections.unmodifiableList(path) : Collections.emptyList();
        this.instruction = instruction != null ? instruction : "";
        this.fareStatus = fareStatus;
        this.fareCondition = fareCondition != null ? fareCondition : "";
    }

    public String getFromNodeId() {
        return fromNodeId;
    }

    public String getFromNodeName() {
        return fromNodeName;
    }

    public String getToNodeId() {
        return toNodeId;
    }

    public String getToNodeName() {
        return toNodeName;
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

    /** Importe visible del segmento; null si no hay tarifa disponible. */
    public Double getCost() {
        return cost;
    }

    public String getRouteId() {
        return routeId;
    }

    public List<Edge.GeoPoint> getPath() {
        return path;
    }

    public String getInstruction() {
        return instruction;
    }

    public FareStatus getFareStatus() {
        return fareStatus;
    }

    public String getFareCondition() {
        return fareCondition;
    }
}
