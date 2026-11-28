package com.atajo.app.routing.fare;

import com.atajo.app.routing.TransportType;

/**
 * Tarifas generales de referencia. Los descuentos estudiantiles no aplican.
 *
 * <p>Los valores son referencias iniciales y no una tarifa oficial
 * garantizada. Cuando el dato necesario (tramo, horario o pago) no se conoce,
 * la tarifa se marca como ESTIMADO con su condicion y se compara con el limite
 * superior de la banda.</p>
 */
public final class GeneralFarePolicy implements FarePolicy {

    public static final double MINIBUS_SHORT = 3.00;
    public static final double MINIBUS_LONG = 3.50;
    public static final double MICRO_DAY = 2.50;
    public static final double MICRO_NIGHT = 2.80;
    public static final double TELEFERICO_FIRST = 3.00;
    public static final double TELEFERICO_TRANSFER = 2.00;
    public static final double PUMA_CASH = 3.50;
    public static final double PUMA_CARD = 3.00;
    public static final double PUMA_TRANSFER = 0.80;

    @Override
    public FareType getFareType() {
        return FareType.GENERAL;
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
                return microFare(context != null ? context.getPeriod() : RideContext.DayPeriod.UNKNOWN);
            case TELEFERICO:
                return telefericoFare(transition);
            default:
                return FareQuote.unavailable("Tarifa no disponible para este medio");
        }
    }

    private FareQuote minibusFare(RideContext.Tramo tramo) {
        switch (tramo) {
            case SHORT:
                return FareQuote.referential(MINIBUS_SHORT, "Tramo corto de referencia");
            case LONG:
                return FareQuote.referential(MINIBUS_LONG, "Tramo largo de referencia");
            case UNKNOWN:
            default:
                return FareQuote.estimated(MINIBUS_SHORT, MINIBUS_LONG,
                        "Tramo corto/largo no verificado; se compara con el límite superior");
        }
    }

    private FareQuote microFare(RideContext.DayPeriod period) {
        switch (period) {
            case DAY:
                return FareQuote.referential(MICRO_DAY, "Tarifa diurna de referencia");
            case NIGHT:
                return FareQuote.referential(MICRO_NIGHT, "Tarifa nocturna de referencia");
            case UNKNOWN:
            default:
                return FareQuote.estimated(MICRO_DAY, MICRO_NIGHT,
                        "Horario diurno/nocturno no verificado; se compara con el límite superior");
        }
    }

    private FareQuote telefericoFare(RideTransition transition) {
        switch (transition) {
            case TRANSFER_DIRECT:
                return FareQuote.referential(TELEFERICO_TRANSFER, "Transbordo de referencia");
            case TRANSFER_INDETERMINATE:
                return FareQuote.estimated(TELEFERICO_TRANSFER, TELEFERICO_FIRST,
                        "No se puede confirmar si se conserva la integración tarifaria tras "
                                + "caminar entre estaciones; importe estimado");
            case FIRST_BOARDING:
            case CONTINUATION:
            default:
                return FareQuote.referential(TELEFERICO_FIRST, "Primera línea de referencia");
        }
    }

    @Override
    public FareQuote pumaKatariFare(RideContext.PumaPayment payment) {
        if (payment == null) {
            payment = RideContext.PumaPayment.UNKNOWN;
        }
        switch (payment) {
            case CASH:
                return FareQuote.referential(PUMA_CASH, "Pago en efectivo");
            case CARD:
                return FareQuote.referential(PUMA_CARD, "Pago con tarjeta");
            case UNIVERSITY:
                return FareQuote.unavailable("La tarifa universitaria no aplica a la modalidad general");
            case UNKNOWN:
            default:
                return FareQuote.estimated(PUMA_CARD, PUMA_CASH,
                        "Modalidad de pago PumaKatari no verificada; se compara con el límite superior");
        }
    }

    @Override
    public FareQuote pumaKatariTransferFare() {
        return FareQuote.referential(PUMA_TRANSFER, "Transbordo con pago electronico");
    }
}
