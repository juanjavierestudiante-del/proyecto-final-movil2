package com.atajo.app.ml;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Condiciones simuladas de viaje.
 *
 * <p>La hora pico se deriva del reloj local. La lluvia no se consulta ni se
 * estima: en runtime siempre vale {@code false}. Las pruebas inyectan valores
 * fijos para que el resultado sea determinista.</p>
 */
public final class EstimationConditions {

    private static final LocalTime MORNING_START = LocalTime.of(7, 0);
    private static final LocalTime MORNING_END = LocalTime.of(9, 30);
    private static final LocalTime EVENING_START = LocalTime.of(17, 30);
    private static final LocalTime EVENING_END = LocalTime.of(20, 0);

    private final boolean peak;
    private final boolean rain;

    private EstimationConditions(boolean peak, boolean rain) {
        this.peak = peak;
        this.rain = rain;
    }

    public static EstimationConditions of(boolean peak, boolean rain) {
        return new EstimationConditions(peak, rain);
    }

    /** Condiciones actuales: hora pico por reloj; lluvia siempre false. */
    public static EstimationConditions current() {
        return current(Clock.systemDefaultZone());
    }

    public static EstimationConditions current(Clock clock) {
        LocalDateTime now = LocalDateTime.now(clock);
        return of(isPeak(now), false);
    }

    public static boolean isPeak(LocalDateTime dateTime) {
        DayOfWeek day = dateTime.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            return false;
        }
        LocalTime time = dateTime.toLocalTime();
        boolean morning = !time.isBefore(MORNING_START) && !time.isAfter(MORNING_END);
        boolean evening = !time.isBefore(EVENING_START) && !time.isAfter(EVENING_END);
        return morning || evening;
    }

    public boolean isPeak() {
        return peak;
    }

    public boolean isRain() {
        return rain;
    }
}
