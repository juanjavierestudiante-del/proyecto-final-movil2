package com.atajo.app.ml;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

public class EstimationConditionsTest {

    @Test
    public void horaPicoEnVentanasDeLunesAViernes() {
        assertTrue(EstimationConditions.isPeak(
                LocalDateTime.of(2026, 11, 30, 8, 0)));
        assertTrue(EstimationConditions.isPeak(
                LocalDateTime.of(2026, 11, 30, 18, 0)));
        assertFalse(EstimationConditions.isPeak(
                LocalDateTime.of(2026, 11, 30, 12, 0)));
        assertFalse(EstimationConditions.isPeak(
                LocalDateTime.of(2026, 11, 30, 6, 59)));
        assertFalse(EstimationConditions.isPeak(
                LocalDateTime.of(2026, 11, 30, 20, 1)));
    }

    @Test
    public void finDeSemanaNoEsHoraPico() {
        assertFalse(EstimationConditions.isPeak(
                LocalDateTime.of(2026, 11, 28, 8, 0))); // sabado
        assertFalse(EstimationConditions.isPeak(
                LocalDateTime.of(2026, 11, 29, 18, 0))); // domingo
    }

    @Test
    public void condicionesActualesNuncaSimulanLluvia() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-30T08:00:00Z"),
                ZoneOffset.UTC);
        EstimationConditions conditions = EstimationConditions.current(clock);
        assertTrue(conditions.isPeak());
        assertFalse(conditions.isRain());
    }
}
