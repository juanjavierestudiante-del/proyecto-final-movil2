package com.atajo.app.maps;

/**
 * Valida frescura y precision de una lectura GPS.
 *
 * <p>Una lectura antigua es un respaldo, no una ubicacion actual confirmada.
 * La interfaz debe pedir confirmacion antes de usarla como origen.</p>
 */
public final class LocationValidator {

    /** Antiguedad maxima para considerar la lectura actual. */
    public static final long MAX_AGE_MILLIS = 60_000L; // 1 minuto

    /** Precision maxima aceptable; por encima se informa como aproximada. */
    public static final double MAX_ACCURACY_METERS = 100.0;

    public enum Validity {
        FRESH,
        STALE,
        IMPRECISE,
        UNKNOWN
    }

    private LocationValidator() {
    }

    public static Validity evaluate(LocationFix fix, long nowMillis) {
        if (fix == null) {
            return Validity.UNKNOWN;
        }
        if (fix.ageMillis(nowMillis) > MAX_AGE_MILLIS) {
            return Validity.STALE;
        }
        if (fix.getAccuracyMeters() > MAX_ACCURACY_METERS) {
            return Validity.IMPRECISE;
        }
        return Validity.FRESH;
    }

    public static boolean isUsable(LocationFix fix, long nowMillis) {
        return evaluate(fix, nowMillis) == Validity.FRESH;
    }

    public static boolean isApproximate(LocationFix fix) {
        return fix != null && fix.getAccuracyMeters() > MAX_ACCURACY_METERS;
    }
}
