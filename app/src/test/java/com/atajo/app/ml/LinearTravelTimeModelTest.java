package com.atajo.app.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LinearTravelTimeModelTest {

    private static double[] weightsWith(int index, double value) {
        double[] weights = new double[FeatureEncoder.FEATURE_COUNT];
        weights[index] = value;
        return weights;
    }

    @Test
    public void prediccionMonotonaEnDistancia() {
        LinearTravelTimeModel model = new LinearTravelTimeModel(weightsWith(0, 13.9));
        double near = model.predict(FeatureEncoder.encode(
                new TravelTimeSample("a", 200, com.atajo.app.routing.TransportType.WALK,
                        false, 0, false, false, 0))).getValue();
        double far = model.predict(FeatureEncoder.encode(
                new TravelTimeSample("b", 1800, com.atajo.app.routing.TransportType.WALK,
                        false, 0, false, false, 0))).getValue();
        assertTrue(far > near);
        assertEquals(13.9 * 1.8, far, 1e-9);
    }

    @Test
    public void clampeaLimitesYRegistra() {
        LinearTravelTimeModel negative = new LinearTravelTimeModel(weightsWith(0, -5));
        LinearTravelTimeModel.Prediction low = negative.predict(FeatureEncoder.encode(
                new TravelTimeSample("a", 1000, com.atajo.app.routing.TransportType.WALK,
                        false, 0, false, false, 0)));
        assertEquals(0.0, low.getValue(), 1e-9);
        assertTrue(low.isClamped());

        LinearTravelTimeModel huge = new LinearTravelTimeModel(weightsWith(0, 500));
        LinearTravelTimeModel.Prediction high = huge.predict(FeatureEncoder.encode(
                new TravelTimeSample("a", 1000, com.atajo.app.routing.TransportType.WALK,
                        false, 0, false, false, 0)));
        assertEquals(180.0, high.getValue(), 1e-9);
        assertTrue(high.isClamped());

        LinearTravelTimeModel normal = new LinearTravelTimeModel(weightsWith(0, 13.9));
        LinearTravelTimeModel.Prediction ok = normal.predict(FeatureEncoder.encode(
                new TravelTimeSample("a", 1000, com.atajo.app.routing.TransportType.WALK,
                        false, 0, false, false, 0)));
        assertFalse(ok.isClamped());
    }

    @Test
    public void caminataEsMasLentaQueTelefericoPorKm() {
        LinearTravelTimeModel model = new LinearTravelTimeModel(
                SyntheticDatasetGenerator.TRUE_WEIGHTS);
        double walk = model.predict(FeatureEncoder.encode(
                new TravelTimeSample("a", 1000, com.atajo.app.routing.TransportType.WALK,
                        false, 0, false, false, 0))).getValue();
        double teleferico = model.predict(FeatureEncoder.encode(
                new TravelTimeSample("b", 1000, com.atajo.app.routing.TransportType.TELEFERICO,
                        false, 0, false, false, 0))).getValue();
        assertTrue(walk > teleferico);
    }
}
