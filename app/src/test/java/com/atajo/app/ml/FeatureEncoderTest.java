package com.atajo.app.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.atajo.app.routing.Edge;
import com.atajo.app.routing.TransportType;
import com.atajo.app.routing.time.BoardingContext;

import org.junit.Test;

public class FeatureEncoderTest {

    @Test
    public void caminataSinIntercepto() {
        TravelTimeSample walk = new TravelTimeSample("w", 1000, TransportType.WALK,
                false, 0, false, false, 13.9);
        double[] x = FeatureEncoder.encode(walk);
        assertEquals(FeatureEncoder.FEATURE_COUNT, x.length);
        assertEquals(1.0, x[0], 1e-9);
        for (int i = 1; i < x.length; i++) {
            assertEquals(0.0, x[i], 1e-9);
        }
    }

    @Test
    public void boardingYClampDeK() {
        TravelTimeSample sample = new TravelTimeSample("t", 2000,
                TransportType.TELEFERICO, true, 5, true, true, 20);
        double[] x = FeatureEncoder.encode(sample);
        assertEquals(2.0, x[1], 1e-9);
        assertEquals(1.0, x[4], 1e-9);
        assertEquals(3.0, x[7], 1e-9);
        assertEquals(2.0, x[8], 1e-9);
        assertEquals(1.0, x[9], 1e-9);
        assertEquals(2.0, x[10], 1e-9);
    }

    @Test
    public void continuacionNoPagaAbordaje() {
        TravelTimeSample sample = new TravelTimeSample("c", 2000,
                TransportType.TELEFERICO, false, 2, true, false, 10);
        double[] x = FeatureEncoder.encode(sample);
        assertEquals(2.0, x[1], 1e-9);
        assertEquals(0.0, x[4], 1e-9);
        assertEquals(0.0, x[7], 1e-9);
        assertEquals(0.0, x[9], 1e-9);
    }

    @Test
    public void aristaYCondicionesProducenElMismoVector() {
        Edge edge = new Edge("e", "a", "b", TransportType.MINIBUS, "mb",
                1500, 8, 0, "mb-42", null);
        double[] x = FeatureEncoder.encode(edge, new BoardingContext(true, 1),
                EstimationConditions.of(true, false));
        assertEquals(1.5, x[2], 1e-9);
        assertEquals(1.0, x[5], 1e-9);
        assertEquals(1.0, x[7], 1e-9);
        assertEquals(1.5, x[8], 1e-9);
        assertEquals(1.0, x[9], 1e-9);
        assertEquals(0.0, x[10], 1e-9);
    }
}
