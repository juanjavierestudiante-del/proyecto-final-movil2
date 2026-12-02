package com.atajo.app.routing;

import com.atajo.app.routing.fare.FarePolicies;
import com.atajo.app.routing.fare.FarePolicy;
import com.atajo.app.routing.fare.FareQuote;
import com.atajo.app.routing.fare.FareType;
import com.atajo.app.routing.fare.RideContext;
import com.atajo.app.routing.fare.RideTransition;
import com.atajo.app.routing.time.BoardingContext;
import com.atajo.app.routing.time.SegmentTimeEstimator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Motor multimodal basado en Dijkstra.
 *
 * <p>El estado de busqueda incluye el nodo, el ultimo transporte y linea, el
 * contexto del ultimo vehiculo (necesario para tarifas y transbordos tras una
 * caminata) y el numero real de transbordos. Sin ese contexto, dos prefijos
 * distintos podrian fusionarse y producir una ruta suboptima.</p>
 *
 * <p>El estimador de tiempos es opcional. Sin el, se conserva exactamente el
 * comportamiento historico basado en la duracion del grafo.</p>
 */
public final class MultimodalRouter {

    private enum SearchMode {
        FASTEST,
        CHEAPEST_COMPARABLE,
        CHEAPEST_FALLBACK,
        FEWEST_TRANSFERS
    }

    private final TransitGraph graph;
    private final FarePolicy farePolicy;
    private final SegmentTimeEstimator estimator;
    private final int transferCap;

    public MultimodalRouter(TransitGraph graph) {
        this(graph, FarePolicies.forType(FareType.STUDENT), null);
    }

    public MultimodalRouter(TransitGraph graph, FarePolicy farePolicy) {
        this(graph, farePolicy, null);
    }

    public MultimodalRouter(TransitGraph graph, FarePolicy farePolicy,
                            SegmentTimeEstimator estimator) {
        this.graph = Objects.requireNonNull(graph, "graph no puede ser null");
        this.farePolicy = farePolicy != null
                ? farePolicy : FarePolicies.forType(FareType.STUDENT);
        this.estimator = estimator;
        this.transferCap = structuralTransferCap(graph);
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
            return new RouteResult(OptimizationCriterion.FASTEST, 0, 0.0, 0.0, 0.0, true, 0,
                    Collections.emptyList(),
                    Collections.singletonList("Ya estás en el destino: " + startNode.getName()),
                    Collections.emptySet());
        }

        Set<TransportType> allowed = allowedTransports != null
                ? allowedTransports
                : Collections.emptySet();

        // Un destino inalcanzable no necesita explorar capas de transbordos.
        if (!isReachable(startNodeId, endNodeId, allowed)) {
            return null;
        }

        if (criterion == OptimizationCriterion.CHEAPEST) {
            // Fase 1: solo rutas con tarifas comparables.
            RouteResult comparable = search(startNodeId, endNodeId,
                    allowed, SearchMode.CHEAPEST_COMPARABLE);
            if (comparable != null) {
                return comparable;
            }
            // Fase 2: sin rutas comparables, se decide por duracion y
            // transbordos reales. Nunca se interpreta una tarifa null como 0.
            return search(startNodeId, endNodeId,
                    allowed, SearchMode.CHEAPEST_FALLBACK);
        }

        SearchMode mode = criterion == OptimizationCriterion.FEWEST_TRANSFERS
                ? SearchMode.FEWEST_TRANSFERS : SearchMode.FASTEST;
        return search(startNodeId, endNodeId, allowed, mode);
    }

    /**
     * Cota estructural de transbordos para un grafo normalizado.
     *
     * <p>Se cuentan los contextos posibles sin transfers: estado inicial,
     * caminata sin vehiculo previo, caminata tras cada tipo de vehiculo y
     * estado de vehiculo con o sin routeId. Un camino optimo puede elegirse
     * sin repetir un contexto con transbordos iguales o mayores, por lo que
     * no necesita mas transbordos que contextos posibles.</p>
     */
    public static int structuralTransferCap(TransitGraph graph) {
        int nodes = graph.getAllNodes().size();
        int vehicleTypes = TransportType.values().length - 1;
        Map<TransportType, Set<String>> routesByType = new EnumMap<>(TransportType.class);
        for (TransportType type : TransportType.values()) {
            if (type != TransportType.WALK) {
                routesByType.put(type, new HashSet<>());
            }
        }
        for (Node node : graph.getAllNodes().values()) {
            for (Edge edge : graph.getOutgoingEdges(node.getId())) {
                if (edge.getTransportType() == TransportType.WALK) {
                    continue;
                }
                Set<String> routes = routesByType.get(edge.getTransportType());
                if (routes != null && edge.getRouteId() != null) {
                    routes.add(edge.getRouteId());
                }
            }
        }
        int typedRoutes = 0;
        for (Set<String> routes : routesByType.values()) {
            typedRoutes += routes.size();
        }
        return 1 + nodes * (1 + 2 * vehicleTypes + 2 * typedRoutes);
    }

    private boolean isReachable(String startNodeId, String endNodeId,
                                Set<TransportType> allowed) {
        if (startNodeId.equals(endNodeId)) {
            return true;
        }
        Set<String> visited = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        visited.add(startNodeId);
        queue.add(startNodeId);
        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (Edge edge : graph.getOutgoingEdges(current)) {
                if (!allowed.contains(edge.getTransportType())) {
                    continue;
                }
                String next = edge.getToNodeId();
                if (next.equals(endNodeId)) {
                    return true;
                }
                if (visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return false;
    }

    private RouteResult search(String startNodeId, String endNodeId,
                               Set<TransportType> allowed, SearchMode mode) {
        PriorityQueue<SearchState> pq = new PriorityQueue<>(new StateComparator(mode));
        Map<StateKey, SearchState> bestStates = new HashMap<>();

        SearchState initialState = new SearchState(startNodeId,
                null, null, null, null, 0,
                0.0, 0.0, 0.0, 0.0, true,
                null, 0.0, null);
        pq.add(initialState);
        bestStates.put(initialState.key(), initialState);

        SearchState targetBestState = null;

        while (!pq.isEmpty()) {
            SearchState current = pq.poll();

            StateKey currentKey = current.key();
            SearchState recorded = bestStates.get(currentKey);
            if (recorded != null && isWorseThan(current, recorded, mode)) {
                continue;
            }

            if (current.nodeId.equals(endNodeId)) {
                targetBestState = current;
                break;
            }

            for (Edge edge : graph.getOutgoingEdges(current.nodeId)) {
                if (!allowed.contains(edge.getTransportType())) {
                    continue;
                }

                boolean isTransfer = isTransfer(current, edge);
                int newTransfers = current.transfers + (isTransfer ? 1 : 0);
                if (newTransfers > transferCap) {
                    continue;
                }

                FareQuote fare = fareFor(current, edge);
                if (mode == SearchMode.CHEAPEST_COMPARABLE && !fare.isComparable()) {
                    // Una ruta comparable en el destino tiene todos sus
                    // prefijos comparables. Esta arista queda para la fase 2.
                    continue;
                }

                boolean boarding = isBoarding(current, edge);
                double edgeMinutes = edgeMinutes(edge,
                        boarding, boarding ? newTransfers : 0);
                double newDuration = current.durationMinutes + edgeMinutes;
                double newDistance = current.distanceMeters + edge.getDistanceMeters();

                Double newDisplayCost = addNullable(current.displayCost, fare.getAmount());
                boolean newComparable = current.comparable && fare.isComparable();
                Double newComparisonCost = null;
                if (newComparable) {
                    newComparisonCost = current.comparisonCost != null
                            ? current.comparisonCost + fare.getRankingAmount()
                            : fare.getRankingAmount();
                }

                TransportType nextLastTransitType = edge.getTransportType() != TransportType.WALK
                        ? edge.getTransportType() : current.lastTransitType;
                String nextLastTransitRouteId = edge.getTransportType() != TransportType.WALK
                        ? edge.getRouteId() : current.lastTransitRouteId;

                String nextLastRouteId = edge.getTransportType() == TransportType.WALK
                        ? null : edge.getRouteId();
                SearchState nextState = new SearchState(
                        edge.getToNodeId(),
                        edge.getTransportType(),
                        nextLastRouteId,
                        nextLastTransitType,
                        nextLastTransitRouteId,
                        newTransfers,
                        newDuration,
                        newDistance,
                        newDisplayCost,
                        newComparisonCost,
                        newComparable,
                        edge,
                        edgeMinutes,
                        current
                );

                StateKey nextKey = nextState.key();
                SearchState existing = bestStates.get(nextKey);
                if (existing == null || isBetterThan(nextState, existing, mode)) {
                    bestStates.put(nextKey, nextState);
                    pq.add(nextState);
                }
            }
        }

        if (targetBestState == null) {
            return null;
        }

        OptimizationCriterion criterion = mode == SearchMode.FEWEST_TRANSFERS
                ? OptimizationCriterion.FEWEST_TRANSFERS
                : (mode == SearchMode.CHEAPEST_COMPARABLE
                || mode == SearchMode.CHEAPEST_FALLBACK)
                ? OptimizationCriterion.CHEAPEST
                : OptimizationCriterion.FASTEST;
        return buildResult(targetBestState, criterion);
    }

    /**
     * Una arista inicia abordaje cuando no es caminata y no es continuacion
     * de la misma linea. La continuacion se define igual que RideTransition:
     * mismo transporte y mismo routeId.
     */
    private boolean isBoarding(SearchState current, Edge edge) {
        if (edge.getTransportType() == TransportType.WALK) {
            return false;
        }
        if (current.lastTransport == null || current.lastTransport == TransportType.WALK) {
            return true;
        }
        return !(current.lastTransport == edge.getTransportType()
                && Objects.equals(current.lastRouteId, edge.getRouteId()));
    }

    private double edgeMinutes(Edge edge, boolean boarding, int transfersAtBoarding) {
        if (edge.getDistanceMeters() <= 0.0) {
            return 0.0;
        }
        if (estimator == null) {
            return Math.max(0, edge.getDurationMinutes());
        }
        double minutes = estimator.estimateMinutes(edge,
                new BoardingContext(boarding, transfersAtBoarding));
        if (!Double.isFinite(minutes) || minutes < 0.0) {
            return Math.max(0, edge.getDurationMinutes());
        }
        return minutes;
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
        if (current.lastTransitType != null) {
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

    private boolean isBetterThan(SearchState a, SearchState b, SearchMode mode) {
        return compareStates(a, b, mode) < 0;
    }

    private boolean isWorseThan(SearchState a, SearchState b, SearchMode mode) {
        return compareStates(a, b, mode) > 0;
    }

    private static int compareStates(SearchState a, SearchState b, SearchMode mode) {
        switch (mode) {
            case FASTEST:
                return compareDouble(a.durationMinutes, b.durationMinutes) != 0
                        ? compareDouble(a.durationMinutes, b.durationMinutes)
                        : (a.transfers != b.transfers
                        ? Integer.compare(a.transfers, b.transfers)
                        : compareCostOrCertainty(a, b));

            case FEWEST_TRANSFERS:
                return a.transfers != b.transfers
                        ? Integer.compare(a.transfers, b.transfers)
                        : (compareDouble(a.durationMinutes, b.durationMinutes) != 0
                        ? compareDouble(a.durationMinutes, b.durationMinutes)
                        : compareCostOrCertainty(a, b));

            case CHEAPEST_COMPARABLE: {
                double ca = a.comparisonCost != null
                        ? a.comparisonCost : Double.POSITIVE_INFINITY;
                double cb = b.comparisonCost != null
                        ? b.comparisonCost : Double.POSITIVE_INFINITY;
                if (compareDouble(ca, cb) != 0) {
                    return compareDouble(ca, cb);
                }
                if (compareDouble(a.durationMinutes, b.durationMinutes) != 0) {
                    return compareDouble(a.durationMinutes, b.durationMinutes);
                }
                return Integer.compare(a.transfers, b.transfers);
            }

            case CHEAPEST_FALLBACK:
            default:
                return compareDouble(a.durationMinutes, b.durationMinutes) != 0
                        ? compareDouble(a.durationMinutes, b.durationMinutes)
                        : Integer.compare(a.transfers, b.transfers);
        }
    }

    private static int compareDouble(double a, double b) {
        return Double.compare(a, b);
    }

    /**
     * Compara costos solo si ambas rutas son comparables. Si solo una lo es,
     * se prefiere la comparable como desempate de certeza (no de precio).
     */
    private static int compareCostOrCertainty(SearchState a, SearchState b) {
        if (a.comparable && b.comparable) {
            double ca = a.comparisonCost != null
                    ? a.comparisonCost : Double.POSITIVE_INFINITY;
            double cb = b.comparisonCost != null
                    ? b.comparisonCost : Double.POSITIVE_INFINITY;
            return Double.compare(ca, cb);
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
        List<Double> minutes = new ArrayList<>();
        SearchState curr = target;
        while (curr != null && curr.incomingEdge != null) {
            Edge edge = curr.incomingEdge;
            double edgeMinutes = curr.incomingMinutes;
            curr = curr.previousState;

            // Los enlaces de longitud cero solo conectan el punto con su propio
            // nodo: no aportan un paso al recorrido.
            if (edge.getDistanceMeters() <= 0.0 && edge.getDurationMinutes() <= 0) {
                continue;
            }
            edges.add(edge);
            minutes.add(edgeMinutes);
        }
        Collections.reverse(edges);
        Collections.reverse(minutes);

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

        for (int i = 0; i < edges.size(); i++) {
            Edge edge = edges.get(i);
            int segmentMinutes = (int) Math.round(minutes.get(i));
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

            String inst = formatInstruction(edge, fromName, toName, segmentMinutes);
            RouteSegment seg = new RouteSegment(
                    edge.getFromNodeId(), fromName,
                    edge.getToNodeId(), toName,
                    edge.getTransportType(), edge.getLineName(),
                    edge.getDistanceMeters(), segmentMinutes, fare.getAmount(),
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
                (int) Math.round(target.durationMinutes),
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

    private String formatInstruction(Edge edge, String fromName, String toName,
                                     int durationMinutes) {
        switch (edge.getTransportType()) {
            case WALK:
                String base = "Camina desde " + fromName + " hasta " + toName
                        + " (" + durationMinutes + " min)";
                if (edge.getPath() == null || edge.getPath().isEmpty()) {
                    return base + " - tramo estimado";
                }
                return base;
            case TELEFERICO:
                return "Toma el teleférico " + edge.getLineName() + " en "
                        + fromName + " hacia " + toName;
            case MINIBUS:
                return "Aborda el minibús (" + edge.getLineName() + ") en "
                        + fromName + " hacia " + toName;
            case MICRO:
                return "Aborda el micro (" + edge.getLineName() + ") en "
                        + fromName + " hacia " + toName;
            default:
                return "Ve desde " + fromName + " hasta " + toName;
        }
    }

    private static final class SearchState {
        final String nodeId;
        final TransportType lastTransport;
        final String lastRouteId;
        final TransportType lastTransitType;
        final String lastTransitRouteId;
        final int transfers;
        final double durationMinutes;
        final double distanceMeters;
        final Double displayCost;
        final Double comparisonCost;
        final boolean comparable;
        final Edge incomingEdge;
        final double incomingMinutes;
        final SearchState previousState;

        SearchState(String nodeId, TransportType lastTransport, String lastRouteId,
                    TransportType lastTransitType, String lastTransitRouteId,
                    int transfers, double durationMinutes, double distanceMeters,
                    Double displayCost, Double comparisonCost, boolean comparable,
                    Edge incomingEdge, double incomingMinutes,
                    SearchState previousState) {
            this.nodeId = nodeId;
            this.lastTransport = lastTransport;
            this.lastRouteId = lastRouteId;
            this.lastTransitType = lastTransitType;
            this.lastTransitRouteId = lastTransitRouteId;
            this.transfers = transfers;
            this.durationMinutes = durationMinutes;
            this.distanceMeters = distanceMeters;
            this.displayCost = displayCost;
            this.comparisonCost = comparisonCost;
            this.comparable = comparable;
            this.incomingEdge = incomingEdge;
            this.incomingMinutes = incomingMinutes;
            this.previousState = previousState;
        }

        StateKey key() {
            return new StateKey(nodeId, lastTransport, lastRouteId,
                    lastTransitType, lastTransitRouteId, transfers);
        }
    }

    private static final class StateKey {
        final String nodeId;
        final TransportType lastTransport;
        final String lastRouteId;
        final TransportType lastTransitType;
        final String lastTransitRouteId;
        final int transfers;

        StateKey(String nodeId, TransportType lastTransport, String lastRouteId,
                 TransportType lastTransitType, String lastTransitRouteId,
                 int transfers) {
            this.nodeId = nodeId;
            this.lastTransport = lastTransport;
            this.lastRouteId = lastRouteId;
            this.lastTransitType = lastTransitType;
            this.lastTransitRouteId = lastTransitRouteId;
            this.transfers = transfers;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            StateKey stateKey = (StateKey) o;
            return transfers == stateKey.transfers
                    && Objects.equals(nodeId, stateKey.nodeId)
                    && lastTransport == stateKey.lastTransport
                    && Objects.equals(lastRouteId, stateKey.lastRouteId)
                    && lastTransitType == stateKey.lastTransitType
                    && Objects.equals(lastTransitRouteId, stateKey.lastTransitRouteId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(nodeId, lastTransport, lastRouteId,
                    lastTransitType, lastTransitRouteId, transfers);
        }
    }

    private static final class StateComparator implements Comparator<SearchState> {
        private final SearchMode mode;

        StateComparator(SearchMode mode) {
            this.mode = mode;
        }

        @Override
        public int compare(SearchState a, SearchState b) {
            return compareStates(a, b, mode);
        }
    }
}
