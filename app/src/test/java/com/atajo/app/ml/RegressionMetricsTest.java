package com.atajo.app.ml;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RegressionMetricsTest {

    @Test
    public void calculaMaeRmseYR2() {
        RegressionMetrics metrics = RegressionMetrics.evaluate(
                new double[]{1, 2, 3},
                new double[]{1, 2, 4});
        assertEquals(1.0 / 3.0, metrics.getMae(), 1e-9);
        assertEquals(Math.sqrt(1.0 / 3.0), metrics.getRmse(), 1e-9);
        assertEquals(0.5, metrics.getR2(), 1e-9);
    }

    @Test
    public void prediccionPerfectaTieneR2Uno() {
        RegressionMetrics metrics = RegressionMetrics.evaluate(
                new double[]{2, 4, 6},
                new double[]{2, 4, 6});
        assertEquals(0.0, metrics.getMae(), 1e-9);
        assertEquals(0.0, metrics.getRmse(), 1e-9);
        assertEquals(1.0, metrics.getR2(), 1e-9);
    }

    @Test
    public void valoresConstantesNoDivergen() {
        RegressionMetrics perfect = RegressionMetrics.evaluate(
                new double[]{5, 5, 5}, new double[]{5, 5, 5});
        assertEquals(1.0, perfect.getR2(), 1e-9);

        RegressionMetrics wrong = RegressionMetrics.evaluate(
                new double[]{5, 5, 5}, new double[]{4, 4, 4});
        assertEquals(0.0, wrong.getR2(), 1e-9);
    }
}
