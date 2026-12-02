package com.atajo.app.routing;

import com.atajo.app.routing.fare.FarePolicies;
import com.atajo.app.routing.fare.FarePolicy;
import com.atajo.app.routing.fare.FareType;
import com.atajo.app.routing.time.SegmentTimeEstimator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class RoutePlanner {

    private static final double MAX_WALK_RADIUS_METERS = 1200.0; // Radio máximo de caminata para conectar a la red
    private static final double WALKING_SPEED_METERS_PER_MIN = 75.0; // ~4.5 km/h
    private static final double SNAP_TO_NODE_METERS = CoveragePolicy.ON_NODE_METERS;
    private static final double MAX_DIRECT_WALK_METERS = 1500.0; // Tope de la caminata directa de respaldo

    public static final String REASON_NO_PEDESTRIAN_CONNECTION = "no_pedestrian_connection";

    private final TransitGraph baseGraph;
    private final SegmentTimeEstimator estimator;

    public RoutePlanner(TransitGraph baseGraph) {
        this(baseGraph, null);
    }

    public RoutePlanner(TransitGraph baseGraph, SegmentTimeEstimator estimator) {
        this.baseGraph = Objects.requireNonNull(baseGraph, "baseGraph no puede ser null");
        this.estimator = estimator;
    }

    public RoutePlan calculateAlternatives(double originLat, double originLng, String originName,
                                           double destLat, double destLng, String destName,
                                           Set<TransportType> allowedTransports) {
        return calculateAlternatives(originLat, originLng, originName,
                destLat, destLng, destName, allowedTransports,
                FarePolicies.forType(FareType.STUDENT));
    }

    public RoutePlan calculateAlternatives(double originLat, double originLng, String originName,
                                           double destLat, double destLng, String destName,
                                           Set<TransportType> allowedTransports,
                                           FarePolicy farePolicy) {

        // Si origen y destino están en el mismo punto
        double distBetween = distanceMeters(originLat, originLng, destLat, destLng);
        if (distBetween < 20.0) {
            RouteResult samePoint = new RouteResult(OptimizationCriterion.FASTEST,
                    0, 0.0, 0.0, 0.0, true, 0,
                    Collections.emptyList(),
                    Collections.singletonList("El origen y el destino están en la misma ubicación."),
                    Collections.emptySet());
            return new RoutePlan(samePoint, samePoint, samePoint, null);
        }

        // Primero se calcula con la red real (caminatas con geometría de calles).
        RoutePlan plan = solve(originLat, originLng, originName,
                destLat, destLng, destName, allowedTransports, distBetween,
                false, false, farePolicy);
        if (plan.hasAnyRoute()) {
            return plan;
        }

        // Solo si la red no alcanza el destino se ofrece la caminata directa,
        // marcada explícitamente como estimada (sin geometría de calles) y solo
        // para distancias cortas.
        if (distBetween > MAX_DIRECT_WALK_METERS) {
            return plan;
        }
        return solve(originLat, originLng, originName,
                destLat, destLng, destName, allowedTransports, distBetween,
                true, false, farePolicy);
    }

    /**
     * Ruta cuyo origen es la ubicación GPS del usuario. El origen solo se
     * conecta a un nodo cercano (máximo 250 m) y ese enlace cuenta distancia y
     * tiempo. Si no hay nodo cerca se informa que no existe conexión peatonal
     * válida.
     */
    public RoutePlan calculateGpsAlternatives(double originLat, double originLng, String originName,
                                              double destLat, double destLng, String destName,
                                              Set<TransportType> allowedTransports,
                                              FarePolicy farePolicy) {
        double distBetween = distanceMeters(originLat, originLng, destLat, destLng);
        if (distBetween < 20.0) {
            RouteResult samePoint = new RouteResult(OptimizationCriterion.FASTEST,
                    0, 0.0, 0.0, 0.0, true, 0,
                    Collections.emptyList(),
                    Collections.singletonList("El origen y el destino están en la misma ubicación."),
                    Collections.emptySet());
            return new RoutePlan(samePoint, samePoint, samePoint, null);
        }
        // Para GPS no se usa la caminata directa de respaldo: no se presenta
        // una línea recta como recorrido peatonal.
        return solve(originLat, originLng, originName,
                destLat, destLng, destName, allowedTransports, distBetween,
                false, true, farePolicy);
    }

    private RoutePlan solve(double originLat, double originLng, String originName,
                            double destLat, double destLng, String destName,
                            Set<TransportType> allowedTransports, double distBetween,
                            boolean allowDirectWalk, boolean strictOrigin,
                            FarePolicy farePolicy) {
        // Construir un subgrafo aumentado temporal para esta consulta
        TransitGraph.Builder augmentedBuilder = new TransitGraph.Builder();

        // 1. Agregar todos los nodos y aristas existentes
        for (Node node : baseGraph.getAllNodes().values()) {
            augmentedBuilder.addNode(node);
            for (Edge edge : baseGraph.getOutgoingEdges(node.getId())) {
                augmentedBuilder.addEdge(edge);
            }
        }

        // 2. Nodo virtual de origen
        String originNodeId = "__user_origin__";
        String originLabel = originName != null && !originName.trim().isEmpty() ? originName.trim() : "Origen";
        Node originNode = new Node(originNodeId, originLabel, originLat, originLng);
        augmentedBuilder.addNode(originNode);

        // 3. Nodo virtual de destino
        String destNodeId = "__user_dest__";
        String destLabel = destName != null && !destName.trim().isEmpty() ? destName.trim() : "Destino";
        Node destNode = new Node(destNodeId, destLabel, destLat, destLng);
        augmentedBuilder.addNode(destNode);

        // 4. Caminata directa: solo como respaldo cuando la red no llega al destino.
        if (allowDirectWalk) {
            int directWalkMins = Math.max(1, (int) Math.round(distBetween / WALKING_SPEED_METERS_PER_MIN));
            augmentedBuilder.addBidirectionalEdge(
                    new Edge("__direct_walk__", originNodeId, destNodeId,
                            TransportType.WALK, "Caminata directa estimada",
                            distBetween, directWalkMins, 0.0, null, null),
                    "__direct_walk_rev__"
            );
        }

        // 5. Conectar origen con la red
        if (strictOrigin) {
            if (!connectGpsOrigin(augmentedBuilder, originNodeId, originLat, originLng)) {
                return new RoutePlan(null, null, null, REASON_NO_PEDESTRIAN_CONNECTION);
            }
        } else {
            connectLocationToGraph(augmentedBuilder, originNodeId, originLat, originLng, "orig");
        }

        // 6. Conectar destino con nodos de la red dentro del radio accesible
        connectLocationToGraph(augmentedBuilder, destNodeId, destLat, destLng, "dest");

        TransitGraph augmentedGraph = augmentedBuilder.build();
        MultimodalRouter router = new MultimodalRouter(augmentedGraph, farePolicy, estimator);

        RouteResult fastest = router.findRoute(originNodeId, destNodeId,
                OptimizationCriterion.FASTEST, allowedTransports);
        RouteResult cheapest = router.findRoute(originNodeId, destNodeId,
                OptimizationCriterion.CHEAPEST, allowedTransports);
        RouteResult fewestTransfers = router.findRoute(originNodeId, destNodeId,
                OptimizationCriterion.FEWEST_TRANSFERS, allowedTransports);

        return new RoutePlan(fastest, cheapest, fewestTransfers, null);
    }

    /**
     * Conecta el punto GPS solo al nodo mas cercano y contabiliza la distancia
     * y el tiempo del enlace. Devuelve false si no hay un nodo dentro de la
     * cobertura permitida.
     */
    private boolean connectGpsOrigin(TransitGraph.Builder builder, String locationNodeId,
                                     double lat, double lng) {
        Node nearest = null;
        double bestDistance = Double.MAX_VALUE;
        for (Node node : baseGraph.getAllNodes().values()) {
            double d = distanceMeters(lat, lng, node.getLatitude(), node.getLongitude());
            if (d < bestDistance) {
                bestDistance = d;
                nearest = node;
            }
        }

        if (nearest == null || !CoveragePolicy.isWithinCoverage(bestDistance)) {
            return false;
        }

        double edgeDistance = bestDistance;
        int durationMins = 0;
        if (!CoveragePolicy.isOnNode(bestDistance)) {
            durationMins = Math.max(1, (int) Math.round(bestDistance / WALKING_SPEED_METERS_PER_MIN));
        } else {
            edgeDistance = 0.0;
        }

        builder.addEdge(new Edge("__gps_origin__", locationNodeId, nearest.getId(),
                TransportType.WALK, "Enlace peatonal estimado",
                edgeDistance, durationMins, 0.0, null, null));
        return true;
    }

    private void connectLocationToGraph(TransitGraph.Builder builder, String locationNodeId,
                                        double lat, double lng, String prefix) {
        // Encontrar los nodos más cercanos (máximo 4 nodos dentro de MAX_WALK_RADIUS_METERS)
        List<NodeDistance> candidates = new ArrayList<>();
        for (Node node : baseGraph.getAllNodes().values()) {
            double d = distanceMeters(lat, lng, node.getLatitude(), node.getLongitude());
            if (d <= MAX_WALK_RADIUS_METERS) {
                candidates.add(new NodeDistance(node, d));
            }
        }

        Collections.sort(candidates, (a, b) -> Double.compare(a.distance, b.distance));

        // Si el punto coincide con un nodo de la red, se entra por ese nodo sin
        // agregar caminatas rectas alternativas que cruzarían manzanas.
        if (!candidates.isEmpty() && candidates.get(0).distance <= SNAP_TO_NODE_METERS) {
            Node node = candidates.get(0).node;
            String edgeId = "__w_" + prefix + "_" + node.getId();
            builder.addBidirectionalEdge(
                    new Edge(edgeId, locationNodeId, node.getId(),
                            TransportType.WALK, "Enlace en el nodo", 0.0, 0, 0.0, null, null),
                    edgeId + "_rev"
            );
            return;
        }

        int count = Math.min(candidates.size(), 4);
        for (int i = 0; i < count; i++) {
            NodeDistance nd = candidates.get(i);
            int durationMins = Math.max(1, (int) Math.round(nd.distance / WALKING_SPEED_METERS_PER_MIN));
            String edgeId = "__w_" + prefix + "_" + nd.node.getId();
            builder.addBidirectionalEdge(
                    new Edge(edgeId, locationNodeId, nd.node.getId(),
                            TransportType.WALK, "Caminata de enlace estimada",
                            nd.distance, durationMins, 0.0, null, null),
                    edgeId + "_rev"
            );
        }
    }

    public static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }

    private static final class NodeDistance {
        final Node node;
        final double distance;

        NodeDistance(Node node, double distance) {
            this.node = node;
            this.distance = distance;
        }
    }

    public static final class RoutePlan {
        private final RouteResult fastest;
        private final RouteResult cheapest;
        private final RouteResult fewestTransfers;
        private final String noRouteReason;

        public RoutePlan(RouteResult fastest, RouteResult cheapest,
                         RouteResult fewestTransfers, String noRouteReason) {
            this.fastest = fastest;
            this.cheapest = cheapest;
            this.fewestTransfers = fewestTransfers;
            this.noRouteReason = noRouteReason;
        }

        public RouteResult getFastest() {
            return fastest;
        }

        public RouteResult getCheapest() {
            return cheapest;
        }

        public RouteResult getFewestTransfers() {
            return fewestTransfers;
        }

        /** Motivo cuando no hay ruta, por ejemplo falta de conexión peatonal. */
        public String getNoRouteReason() {
            return noRouteReason;
        }

        public boolean hasAnyRoute() {
            return fastest != null || cheapest != null || fewestTransfers != null;
        }
    }
}
