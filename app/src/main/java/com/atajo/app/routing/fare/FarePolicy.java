package com.atajo.app.routing.fare;

import com.atajo.app.routing.TransportType;

/**
 * Politica tarifaria independiente de la interfaz y de cualquier cuenta de
 * usuario. La modalidad se elige inyectando una implementacion.
 */
public interface FarePolicy {

    FareType getFareType();

    /**
     * Tarifa de un abordaje segun el medio, la linea y la relacion con el
     * abordaje anterior.
     */
    FareQuote boardingFare(TransportType transportType, String routeId,
                           RideContext context, RideTransition transition);

    /**
     * Tarifa de PumaKatari. Se mantiene fuera del motor mientras no existan
     * lineas PumaKatari en el grafo.
     */
    FareQuote pumaKatariFare(RideContext.PumaPayment payment);

    /** Transbordo de PumaKatari (solo aplica con pago con tarjeta). */
    FareQuote pumaKatariTransferFare();
}
