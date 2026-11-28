package com.atajo.app.routing;

/**
 * Politica de cobertura para conectar un punto GPS con la red peatonal.
 *
 * <p>No se conecta mediante lineas rectas largas: solo se acepta un enlace
 * cuando el punto esta a una distancia pequena de un nodo. El enlace sigue
 * siendo estimado porque no existe geometria peatonal desde el punto GPS hasta
 * el nodo.</p>
 */
public final class CoveragePolicy {

    /** Distancia maxima para aceptar el enlace GPS -> nodo. */
    public static final double GPS_SNAP_RADIUS_METERS = 250.0;

    /** A esta distancia se considera que el punto ya esta sobre el nodo. */
    public static final double ON_NODE_METERS = 8.0;

    private CoveragePolicy() {
    }

    public static boolean isWithinCoverage(double distanceMeters) {
        return distanceMeters <= GPS_SNAP_RADIUS_METERS;
    }

    public static boolean isOnNode(double distanceMeters) {
        return distanceMeters <= ON_NODE_METERS;
    }
}
