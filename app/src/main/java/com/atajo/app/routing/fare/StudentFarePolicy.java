package com.atajo.app.routing.fare;

import com.atajo.app.routing.TransportType;

/**
 * Tarifas estudiantiles y universitarias de referencia.
 *
 * <p>Solo el teleferico y PumaKatari universitario son PREFERENCIAL porque
 * requieren tarjeta. Minibus y micro se mantienen REFERENCIAL: son tarifas
 * estudiantiles de referencia, no un beneficio garantizado. Los datos que no
 * se conocen se marcan ESTIMADO.</p>
 */
public final class StudentFarePolicy implements FarePolicy {

    public static final double MINIBUS_SHORT = 2.50;
    public static final double MINIBUS_LONG = 3.00;
    public static final double MICRO = 1.80;
    public static final double TELEFERICO_FIRST = 1.50;
    public static final double TELEFERICO_TRANSFER = 1.00;
    public static final double PUMA_UNIVERSITY = 2.60;
    public static final double PUMA_TRANSFER = 0.80;

    static final String STUDENT_REFERENCE = "Tarifa estudiantil de referencia";
    static final String STUDENT_CARD = "Requiere Tarjeta Estudiantil";
    static final String PUMA_CARD = "Requiere Tarjeta Inteligente";

    @Override
    public FareType getFareType() {
        return FareType.STUDENT;
    }

    @Override
    public FareQuote boardingFare(TransportType transportType, String routeId,
                                  RideContext context, RideTransition transition) {
        if (transportType == null) {
            return FareQuote.unavailable("Medio de transporte desconocido");
        }
        if (transition == RideTransition.CONTINUATION) {
            return FareQuote.continuation();
        }
        switch (transportType) {
            case WALK:
                return FareQuote.free();
            case MINIBUS:
                return minibusFare(context != null ? context.getTramo() : RideContext.Tramo.UNKNOWN);
            case MICRO:
                return FareQuote.referential(MICRO, STUDENT_REFERENCE);
            case TELEFERICO:
                return telefericoFare(transition);
            default:
                return FareQuote.unavailable("Tarifa no disponible para este medio");
        }
    }

    private FareQuote minibusFare(RideContext.Tramo tramo) {
        switch (tramo) {
            case SHORT:
                return FareQuote.referential(MINIBUS_SHORT, STUDENT_REFERENCE);
            case LONG:
                return FareQuote.referential(MINIBUS_LONG, STUDENT_REFERENCE);
            case UNKNOWN:
            default:
                return FareQuote.estimated(MINIBUS_SHORT, MINIBUS_LONG,
                        "Tramo no verificado; " + STUDENT_REFERENCE
                                + "; se compara con el límite superior");
        }
    }

    private FareQuote telefericoFare(RideTransition transition) {
        switch (transition) {
            case TRANSFER_DIRECT:
                return FareQuote.preferential(TELEFERICO_TRANSFER, STUDENT_CARD);
            case TRANSFER_INDETERMINATE:
                return FareQuote.estimated(TELEFERICO_TRANSFER, TELEFERICO_FIRST,
                        "No se puede confirmar si se conserva la integración tarifaria tras "
                                + "caminar entre estaciones; " + STUDENT_CARD
                                + "; importe estimado");
            case FIRST_BOARDING:
            case CONTINUATION:
            default:
                return FareQuote.preferential(TELEFERICO_FIRST, STUDENT_CARD);
        }
    }

    @Override
    public FareQuote pumaKatariFare(RideContext.PumaPayment payment) {
        if (payment == null) {
            payment = RideContext.PumaPayment.UNKNOWN;
        }
        switch (payment) {
            case UNIVERSITY:
                return FareQuote.preferential(PUMA_UNIVERSITY, PUMA_CARD);
            case UNKNOWN:
                return FareQuote.preferential(PUMA_UNIVERSITY,
                        PUMA_CARD + "; modalidad de pago no verificada");
            case CASH:
            case CARD:
            default:
                return FareQuote.unavailable(
                        "La tarifa universitaria requiere Tarjeta Inteligente");
        }
    }

    @Override
    public FareQuote pumaKatariTransferFare() {
        return FareQuote.preferential(PUMA_TRANSFER, "Requiere pago electronico");
    }
}
