package com.atajo.app.routing.fare;

/**
 * Datos del viaje que el grafo actual no documenta. El motor los deja en
 * UNKNOWN hasta que exista una fuente verificable (tramo de minibus, horario
 * de micro o modalidad de pago de PumaKatari).
 */
public final class RideContext {

    public enum Tramo {
        SHORT,
        LONG,
        UNKNOWN
    }

    public enum DayPeriod {
        DAY,
        NIGHT,
        UNKNOWN
    }

    public enum PumaPayment {
        CASH,
        CARD,
        UNIVERSITY,
        UNKNOWN
    }

    private final Tramo tramo;
    private final DayPeriod period;
    private final PumaPayment pumaPayment;

    public RideContext(Tramo tramo, DayPeriod period, PumaPayment pumaPayment) {
        this.tramo = tramo != null ? tramo : Tramo.UNKNOWN;
        this.period = period != null ? period : DayPeriod.UNKNOWN;
        this.pumaPayment = pumaPayment != null ? pumaPayment : PumaPayment.UNKNOWN;
    }

    public static RideContext unknown() {
        return new RideContext(Tramo.UNKNOWN, DayPeriod.UNKNOWN, PumaPayment.UNKNOWN);
    }

    public Tramo getTramo() {
        return tramo;
    }

    public DayPeriod getPeriod() {
        return period;
    }

    public PumaPayment getPumaPayment() {
        return pumaPayment;
    }
}
