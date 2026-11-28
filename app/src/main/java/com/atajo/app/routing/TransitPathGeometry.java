package com.atajo.app.routing;

import java.util.Collections;
import java.util.List;

public final class TransitPathGeometry {

    private final String fromNodeId;
    private final String toNodeId;
    private final List<Edge.GeoPoint> waypoints;

    public TransitPathGeometry(String fromNodeId, String toNodeId, List<Edge.GeoPoint> waypoints) {
        this.fromNodeId = fromNodeId;
        this.toNodeId = toNodeId;
        this.waypoints = waypoints != null ? Collections.unmodifiableList(waypoints) : Collections.emptyList();
    }

    public String getFromNodeId() {
        return fromNodeId;
    }

    public String getToNodeId() {
        return toNodeId;
    }

    public List<Edge.GeoPoint> getWaypoints() {
        return waypoints;
    }
}
