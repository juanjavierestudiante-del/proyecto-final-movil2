package com.atajo.app.routing;

import java.util.Objects;

public final class Node {
    private final String id;
    private final String name;
    private final double latitude;
    private final double longitude;

    public Node(String id, String name, double latitude, double longitude) {
        this.id = Objects.requireNonNull(id, "id no puede ser null");
        this.name = Objects.requireNonNull(name, "name no puede ser null");
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Node node = (Node) o;
        return Objects.equals(id, node.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Node{" + id + ", " + name + "}";
    }
}
