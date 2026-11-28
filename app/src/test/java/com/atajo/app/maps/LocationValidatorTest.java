package com.atajo.app.maps;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LocationValidatorTest {

    private static final long NOW = 1_700_000_000_000L;

    private LocationFix fix(long ageMillis, double accuracy) {
        return new LocationFix(-16.50, -68.13, accuracy, NOW - ageMillis, "gps");
    }

    @Test
    public void lecturaRecienteYPrecisaEsUtilizable() {
        LocationFix fix = fix(10_000L, 15.0);
        assertEquals(LocationValidator.Validity.FRESH,
                LocationValidator.evaluate(fix, NOW));
        assertTrue(LocationValidator.isUsable(fix, NOW));
        assertFalse(LocationValidator.isApproximate(fix));
    }

    @Test
    public void lecturaAntiguaEsAnteriorNoActual() {
        LocationFix fix = fix(LocationValidator.MAX_AGE_MILLIS + 1, 15.0);
        assertEquals(LocationValidator.Validity.STALE,
                LocationValidator.evaluate(fix, NOW));
        assertFalse(LocationValidator.isUsable(fix, NOW));
    }

    @Test
    public void lecturaImprecisaSeInforma() {
        LocationFix fix = fix(5_000L, LocationValidator.MAX_ACCURACY_METERS + 1);
        assertEquals(LocationValidator.Validity.IMPRECISE,
                LocationValidator.evaluate(fix, NOW));
        assertFalse(LocationValidator.isUsable(fix, NOW));
        assertTrue(LocationValidator.isApproximate(fix));
    }

    @Test
    public void sinLecturaNoHayUbicacion() {
        assertEquals(LocationValidator.Validity.UNKNOWN,
                LocationValidator.evaluate(null, NOW));
        assertFalse(LocationValidator.isUsable(null, NOW));
        assertFalse(LocationValidator.isApproximate(null));
    }

    @Test
    public void justoEnElLimiteDeAntiguedadSigueSiendoReciente() {
        LocationFix fix = fix(LocationValidator.MAX_AGE_MILLIS, 15.0);
        assertEquals(LocationValidator.Validity.FRESH,
                LocationValidator.evaluate(fix, NOW));
    }

    @Test
    public void marcaDeTiempoFuturaNoRompeLaEdad() {
        LocationFix fix = new LocationFix(-16.50, -68.13, 15.0, NOW + 5_000L, "gps");
        assertEquals(0L, fix.ageMillis(NOW));
        assertEquals(LocationValidator.Validity.FRESH,
                LocationValidator.evaluate(fix, NOW));
    }
}
