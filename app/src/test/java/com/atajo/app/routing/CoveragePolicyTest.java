package com.atajo.app.routing;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CoveragePolicyTest {

    @Test
    public void sobreElNodoNoGeneraCaminata() {
        assertTrue(CoveragePolicy.isOnNode(0.0));
        assertTrue(CoveragePolicy.isOnNode(CoveragePolicy.ON_NODE_METERS));
        assertFalse(CoveragePolicy.isOnNode(CoveragePolicy.ON_NODE_METERS + 0.1));
    }

    @Test
    public void dentroDelRadioSeAceptaElEnlace() {
        assertTrue(CoveragePolicy.isWithinCoverage(50.0));
        assertTrue(CoveragePolicy.isWithinCoverage(CoveragePolicy.GPS_SNAP_RADIUS_METERS));
    }

    @Test
    public void fueraDelRadioNoHayConexion() {
        assertFalse(CoveragePolicy.isWithinCoverage(
                CoveragePolicy.GPS_SNAP_RADIUS_METERS + 0.1));
        assertFalse(CoveragePolicy.isWithinCoverage(1200.0));
    }
}
