package com.atajo.app.routing;

import com.atajo.app.routing.fare.FarePolicies;
import com.atajo.app.routing.fare.FarePolicy;
import com.atajo.app.routing.fare.FareQuote;
import com.atajo.app.routing.fare.FareType;
import com.atajo.app.routing.fare.RideContext;
import com.atajo.app.routing.fare.RideTransition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

public final class MultimodalRouter {

    private final TransitGraph graph;
    private final FarePolicy farePolicy;

    public MultimodalRouter(TransitGraph graph) {
        this(graph, FarePolicies.forType(FareType.STUDENT));
    }

    public MultimodalRouter(TransitGraph graph, FarePolicy farePolicy) {
        this.graph = Objects.requireNonNull(graph, "graph no puede ser null");
        this.farePolicy = farePolicy != null
                ? farePolicy : FarePolicies.forType(FareType.STUDENT);
    }

    public RouteResult findRoute(String startNodeId, String endNodeId,
                                 OptimizationCriterion criterion,
                                 Set<TransportType> allowedTransports) {
        if (startNodeId == null || endNodeId == null) {
            return null;
        }

        Node startNode = graph.getNode(startNodeId);
        Node endNode = graph.getNode(endNodeId);
        if (startNode == null || endNode == null) {
            return null;
        }

        if (startNodeId.equals(endNodeId)) {
            return new RouteResult(criterion, 0, 0.0, 0.0, 0.0, true, 0,
                    Collections.emptyList(),
                    Collections.singletonList("Ya estás en el destino: " + startNode.getName()),
                    Collections.emptySet());
        }

        Set<TransportType> allowed = allowedTransports != null
                ? allowedTransports
                : Collections.emptySet();

        PriorityQueue<SearchState> pq = new PriorityQueue<>(new StateComparator(criterion));
        Map<StateKey, SearchState> bestStates = new HashMap<>();

        SearchState initialState = new SearchState(startNodeId, null, null,
                0, 0.0, 0.0, 0.0, true, 0, null, null);
        pq.add(initialState);
        bestStates.put(new StateKey(startNodeId, null, null), initialState);

        SearchState targetBestState = null;

        while (!pq.isEmpty()) {
            SearchState current = pq.poll();

            StateKey currentKey = new StateKey(current.nodeId, current.lastTransport, current.lastRouteId);
            SearchState recorded = bestStates.get(currentKey);
            if (recorded != null && isWorseThan(current, recorded, criterion)) {
                continue;
            }

            if (current.nodeId.equals(endNodeId)) {
                if (targetBestState == null || isBetterThan(current, targetBestState, criterion)) {
                    targetBestState = current;
                }
                break;
            }

            for (Edge edge : graph.getOutgoingEdges(current.nodeId)) {
                if (!allowed.contains(edge.getTransportType())) {
                    continue;
                }

                boolean isTransfer = isTransfer(current, edge);
                int newTransfers = current.transfers + (isTransfer ? 1 : 0);
                int newDuration = current.durationMinutes + edge.getDurationMinutes();
                double newDistance = current.distanceMeters + edge.getDistanceMeters();

                FareQuote fare = fareFor(current, edge);
                Double newDisplayCost = addNullable(current.displayCost, fare.getAmount());
                boolean newComparable = current.comparable && fare.isComparable();
                Double newComparisonCost = null;
                if (newComparable) {
                    newComparisonCost = current.comparisonCost + fare.getRankingAmount();
                }

                TransportType nextLastTransitType = edge.getTransportType() != TransportType.WALK
                        ? edge.getTransportType() : current.lastTransitType;
                String nextLastTransitRouteId = edge.getTransportType() != TransportType.WALK
                        ? edge.getRouteId() : current.lastTransitRouteId;
                boolean nextHadTransitBefore = current.hadTransitBefore
                        || (edge.getTransportType() != TransportType.WALK);

                SearchState nextState = new SearchState(
                        edge.getToNodeId(),
                        edge.getTransportType(),
                        edge.getRouteId(),
                        newDuration,
                        newDistance,
                        newDisplayCost,
                        newComparisonCost,
                        newComparable,
                        newTransfers,
                        edge,
                        current
                );
                nextState.lastTransitType = nextLastTransitType;
                nextState.lastTransitRouteId = nextLastTransitRouteId;
                nextState.hadTransitBefore = nextHadTransitBefore;

                StateKey nextKey = new StateKey(edge.getToNodeId(), edge.getTransportType(), edge.getRouteId());
                SearchState existing = bestStates.get(nextKey);
                if (existing == null || isBetterThan(nextState, existing, criterion)) {
                    bestStates.put(nextKey, nextState);
                    pq.add(nextState);
                }
            }
        }

        if (targetBestState == null) {
            return null;
        }

        return buildResult(targetBestState, criterion);
    }

    private boolean isTransfer(SearchState current, Edge edge) {
        if (current.lastTransport == null) {
            return false;
        }
        if (edge.getTransportType() == TransportType.WALK) {
            // Caminar entre vehiculos no cuenta como transbordo hasta subir al siguiente.
            return false;
        }
        if (current.lastTransport != TransportType.WALK) {
            return current.lastTransport != edge.getTransportType()
                    || (current.lastRouteId != null
                    && !current.lastRouteId.equals(edge.getRouteId()));
        }
        // Venia de caminata: si antes hubo vehiculo, al subir hubo transbordo.
        if (current.hadTransitBefore) {
            return current.lastTransitType != edge.getTransportType()
                    || (current.lastTransitRouteId != null
                    && !current.lastTransitRouteId.equals(edge.getRouteId()));
        }
        return false;
    }

    private FareQuote fareFor(SearchState current, Edge edge) {
        if (edge.getTransportType() == TransportType.WALK) {
            return FareQuote.free();
        }
        RideTransition transition = transitionFor(
                current.lastTransport, current.lastRouteId,
                current.lastTransitType, edge.getTransportType(), edge.getRouteId());
        return farePolicy.boardingFare(edge.getTransportType(), edge.getRouteId(),
                RideContext.unknown(), transition);
    }

    private static RideTransition transitionFor(TransportType previousTransport,
                                                String previousRouteId,
                                                TransportType lastTransitType,
                                                TransportType nextTransport,
                                                String nextRouteId) {
        if (previousTransport == null) {
            return RideTransition.FIRST_BOARDING;
        }
        if (previousTransport != TransportType.WALK
                && previousTransport == nextTransport
                && Objects.equals(previousRouteId, nextRouteId)) {
            return RideTransition.CONTINUATION;
        }
        if (previousTransport == TransportType.WALK
                && lastTransitType == TransportType.TELEFERICO
                && nextTransport == TransportType.TELEFERICO) {
            return RideTransition.TRANSFER_INDETERMINATE;
        }
        if (previousTransport == TransportType.TELEFERICO
                && nextTransport == TransportType.TELEFERICO
                && !Objects.equals(previousRouteId, nextRouteId)) {
            return RideTransition.TRANSFER_DIRECT;
        }
        return RideTransition.FIRST_BOARDING;
    }

    private static Double addNullable(Double base, Double value) {
        if (base == null || value == null) {
            return null;
        }
        return base + value;
    }

    private boolean isBetterThan(SearchState a, SearchState b, OptimizationCriterion criterion) {
        return compareStates(a, b, criterion) < 0;
    }

    private boolean isWorseThan(SearchState a, SearchState b, OptimizationCriterion criterion) {
        return compareStates(a, b, criterion) > 0;
    }

    private static int compareStates(SearchState a, SearchState b, OptimizationCriterion criterion) {
        switch (criterion) {
            case FASTEST:
                if (a.durationMinutes != b.durationMinutes) {
                    return Integer.compare(a.durationMinutes, b.durationMinutes);
                }
                if (a.transfers != b.transfers) {
                    return Integer.compare(a.transfers, b.transfers);
                }
                return compareCostOrCertainty(a, b);

            case CHEAPEST:
                if (a.comparable != b.comparable) {
                    return a.comparable ? -1 : 1;
                }
                if (a.comparable) {
                    int costCompare = Double.compare(a.comparisonCost, b.comparisonCost);
                    if (costCompare != 0) {
                        return costCompare;
                    }
                }
                if (a.durationMinutes != b.durationMinutes) {
                    return Integer.compare(a.durationMinutes, b.durationMinutes);
                }
                return Integer.compare(a.transfers, b.transfers);

            case FEWEST_TRANSFERS:
                if (a.transfers != b.transfers) {
                    return Integer.compare(a.transfers, b.transfers);
                }
                if (a.durationMinutes != b.durationMinutes) {
                    return Integer.compare(a.durationMinutes, b.durationMinutes);
                }
                return compareCostOrCertainty(a, b);

            default:
                return Integer.compare(a.durationMinutes, b.durationMinutes);
        }
    }

    /**
     * Compara costos solo si ambas rutas son comparables. Si solo una lo es,
     * se prefiere la comparable como desempate de certeza (no de precio).
     */
    private static int compareCostOrCertainty(SearchState a, SearchState b) {
        if (a.comparable && b.comparable) {
            return Double.compare(a.comparisonCost, b.comparisonCost);
        }
        if (a.comparable) {
            return -1;
        }
        if (b.comparable) {
            return 1;
        }
        return 0;
    }

    private RouteResult buildResult(SearchState target, OptimizationCriterion criterion) {
        List<Edge> edges = new ArrayList<>();
        SearchState curr = target;
        while (curr != null && curr.incomingEdge != null) {
            Edge edge = curr.incomingEdge;
            curr = curr.previousState;

            // Los enlaces de longitud cero solo conectan el punto con su propio
            // nodo: no aportan un paso al recorrido.
            if (edge.getDistanceMeters() <= 0.0 && edge.getDurationMinutes() <= 0) {
                continue;
            }
            edges.add(edge);
        }
        Collections.reverse(edges);

        List<RouteSegment> segments = new ArrayList<>();
        List<String> instructions = new ArrayList<>();
        Set<TransportType> used = new HashSet<>();

        TransportType previousTransport = null;
        String previousRouteId = null;
        TransportType lastTransitType = null;

        boolean displayKnown = true;
        double displayTotal = 0.0;
        boolean comparable = true;
        double comparisonTotal = 0.0;

        for (Edge edge : edges) {
            FareQuote fare;
            if (edge.getTransportType() == TransportType.WALK) {
                fare = FareQuote.free();
            } else {
                RideTransition transition = transitionFor(
                        previousTransport, previousRouteId,
                        lastTransitType, edge.getTransportType(), edge.getRouteId());
                fare = farePolicy.boardingFare(edge.getTransportType(), edge.getRouteId(),
                        RideContext.unknown(), transition);
            }

            if (displayKnown) {
                if (fare.getAmount() == null) {
                    displayKnown = false;
                } else {
                    displayTotal += fare.getAmount();
                }
            }
            if (comparable) {
                if (fare.isComparable()) {
                    comparisonTotal += fare.getRankingAmount();
                } else {
                    comparable = false;
                }
            }

            Node from = graph.getNode(edge.getFromNodeId());
            Node to = graph.getNode(edge.getToNodeId());
            String fromName = from != null ? from.getName() : edge.getFromNodeId();
            String toName = to != null ? to.getName() : edge.getToNodeId();

            String inst = formatInstruction(edge, fromName, toName);
            RouteSegment seg = new RouteSegment(
                    edge.getFromNodeId(), fromName,
                    edge.getToNodeId(), toName,
                    edge.getTransportType(), edge.getLineName(),
                    edge.getDistanceMeters(), edge.getDurationMinutes(), fare.getAmount(),
                    edge.getRouteId(), edge.getPath(), inst,
                    fare.getStatus(), fare.getCondition()
            );
            segments.add(seg);
            instructions.add(inst);
            used.add(edge.getTransportType());

            if (edge.getTransportType() != TransportType.WALK) {
                lastTransitType = edge.getTransportType();
            }
            previousTransport = edge.getTransportType();
            previousRouteId = edge.getRouteId();
        }

        return new RouteResult(
                criterion,
                target.durationMinutes,
                target.distanceMeters,
                displayKnown ? displayTotal : null,
                comparable ? comparisonTotal : null,
                comparable,
                target.transfers,
                segments,
                instructions,
                used
        );
    }

    private String formatInstruction(Edge edge, String fromName, String toName) {
        switch (edge.getTransportType()) {
            case WALK:
                String base = "Camina desde " + fromName + " hasta " + toName
                        + " (" + edge.getDurationMinutes() + " min)";
                if (edge.getPath() == null || edge.getPath().isEmpty()) {
                    return base + " - tramo estimado";
                }
                return base;
            case TELEFERICO:
                return "Toma el " + edge.getLineName() + " en " + fromName + " hacia " + toName;
            case MINIBUS:
                return "Aborda el minibús (" + edge.getLineName() + ") en " + fromName + " hacia " + toName;
            case MICRO:
                return "Aborda el micro (" + edge.getLineName() + ") en " + fromName + " hacia " + toName;
            default:
                return "Ve desde " + fromName + " hasta " + toName;
        }
    }

    private static final class SearchState {
        final String nodeId;
        final TransportType lastTransport;
        final String lastRouteId;
        final int durationMinutes;
        final double distanceMeters;
        final Double displayCost;
        final Double comparisonCost;
        final boolean comparable;
        final int transfers;
        final Edge incomingEdge;
        final SearchState previousState;

        TransportType lastTransitType;
        String lastTransitRouteId;
        boolean hadTransitBefore;

        SearchState(String nodeId, TransportType lastTransport, String lastRouteId,
                    int durationMinutes, double distanceMeters,
                    Double displayCost, Double comparisonCost, boolean comparable,
                    int transfers, Edge incomingEdge, SearchState previousState) {
            this.nodeId = nodeId;
            this.lastTransport = lastTransport;
            this.lastRouteId = lastRouteId;
            this.durationMinutes = durationMinutes;
            this.distanceMeters = distanceMeters;
            this.displayCost = displayCost;
            this.comparisonCost = comparisonCost;
            this.comparable = comparable;
            this.transfers = transfers;
            this.incomingEdge = incomingEdge;
            this.previousState = previousState;
        }
    }

    private static final class StateKey {
        final String nodeId;
        final TransportType transportType;
        final String routeId;

        StateKey(String nodeId, TransportType transportType, String routeId) {
            this.nodeId = nodeId;
            this.transportType = transportType;
            this.routeId = routeId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            StateKey stateKey = (StateKey) o;
            return Objects.equals(nodeId, stateKey.nodeId)
                    && transportType == stateKey.transportType
                    && Objects.equals(routeId, stateKey.routeId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(nodeId, transportType, routeId);
        }
    }

    private static final class StateComparator implements Comparator<SearchState> {
        private final OptimizationCriterion criterion;

        StateComparator(OptimizationCriterion criterion) {
            this.criterion = criterion;
        }

        @Override
        public int compare(SearchState a, SearchState b) {
            return compareStates(a, b, criterion);
        }
    }
}
