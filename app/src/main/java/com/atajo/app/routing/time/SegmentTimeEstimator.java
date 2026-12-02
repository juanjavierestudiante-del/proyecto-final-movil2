package com.atajo.app.routing.time;

import com.atajo.app.routing.Edge;

/**
 * Estima la duracion de una arista del grafo. El router solo conoce esta
 * interfaz; el paquete {@code ml} proporciona la implementacion con el modelo
 * lineal.
 */
public interface SegmentTimeEstimator {

    /**
     * @return minutos estimados, siempre no negativos.
     */
    double estimateMinutes(Edge edge, BoardingContext context);
}
