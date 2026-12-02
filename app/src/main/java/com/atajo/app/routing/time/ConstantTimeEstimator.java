package com.atajo.app.routing.time;

import com.atajo.app.routing.Edge;

/**
 * Estimador de referencia: usa la duracion ya almacenada en la arista. Es el
 * comportamiento historico del motor y el fallback cuando el modelo no supera
 * sus guardas de activacion.
 */
public final class ConstantTimeEstimator implements SegmentTimeEstimator {

    @Override
    public double estimateMinutes(Edge edge, BoardingContext context) {
        if (edge.getDistanceMeters() <= 0.0) {
            return 0.0;
        }
        return Math.max(0, edge.getDurationMinutes());
    }
}
