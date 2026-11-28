package com.atajo.app.routing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TransitGraph {
    private final Map<String, Node> nodes;
    private final Map<String, List<Edge>> outgoingEdges;

    private TransitGraph(Map<String, Node> nodes, Map<String, List<Edge>> outgoingEdges) {
        this.nodes = Collections.unmodifiableMap(nodes);
        this.outgoingEdges = Collections.unmodifiableMap(outgoingEdges);
    }

    public Node getNode(String id) {
        return nodes.get(id);
    }

    public Map<String, Node> getAllNodes() {
        return nodes;
    }

    public List<Edge> getOutgoingEdges(String nodeId) {
        List<Edge> edges = outgoingEdges.get(nodeId);
        return edges != null ? edges : Collections.emptyList();
    }

    public static final class Builder {
        private final Map<String, Node> nodes = new HashMap<>();
        private final Map<String, List<Edge>> outgoing = new HashMap<>();

        public Builder addNode(Node node) {
            nodes.put(node.getId(), node);
            return this;
        }

        public Builder addEdge(Edge edge) {
            outgoing.computeIfAbsent(edge.getFromNodeId(), k -> new ArrayList<>()).add(edge);
            return this;
        }

        public Builder addBidirectionalEdge(Edge edge, String reverseId) {
            addEdge(edge);
            List<Edge.GeoPoint> revPath = null;
            if (edge.getPath() != null && !edge.getPath().isEmpty()) {
                revPath = new ArrayList<>(edge.getPath());
                Collections.reverse(revPath);
            }
            Edge rev = new Edge(reverseId, edge.getToNodeId(), edge.getFromNodeId(),
                    edge.getTransportType(), edge.getLineName(),
                    edge.getDistanceMeters(), edge.getDurationMinutes(), edge.getCost(),
                    edge.getRouteId(), revPath);
            addEdge(rev);
            return this;
        }

        public TransitGraph build() {
            return new TransitGraph(new HashMap<>(nodes), new HashMap<>(outgoing));
        }
    }
}
