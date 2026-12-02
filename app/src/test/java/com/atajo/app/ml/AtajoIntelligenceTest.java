package com.atajo.app.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.routing.Edge;
import com.atajo.app.routing.TransportType;
import com.atajo.app.routing.time.BoardingContext;
import com.atajo.app.routing.time.ConstantTimeEstimator;

import org.junit.Test;

import java.util.List;

public class AtajoIntelligenceTest {

    @Test
    public void entrenaActivaYExponeMetricasDeTest() {
        AtajoIntelligence intelligence = AtajoIntelligence.train(
                SyntheticDatasetGenerator.generate(true),
                SyntheticDatasetGenerator.SEED,
                EstimationConditions.of(false, false));

        TrainedTravelTimeModel model = intelligence.getTrainedModel();
        assertTrue(model.isActive());
        assertEquals(800, model.getDatasetSize());
        assertEquals(640, model.getTrainSize());
        assertEquals(160, model.getTestSize());
        assertTrue(model.getTestMetrics().getR2() >= 0.75);
        assertTrue(model.getTestMetrics().getMae()
                < model.getMeanBaselineMetrics().getMae());
        assertTrue(model.getTestMetrics().getMae()
                < model.getHeuristicBaselineMetrics().getMae());
        assertTrue(model.getWeights()[7] >= 0);
        assertNotNull(intelligence.getSummary().weightsAsText());
        assertEquals(11, intelligence.getSummary().getWeights().length);
    }

    @Test
    public void desactivaModeloSinRelacionAprendible() {
        List<TravelTimeSample> samples = new java.util.ArrayList<>();
        for (int i = 0; i < 80; i++) {
            samples.add(new TravelTimeSample("s" + i, 100 + i * 10,
                    i % 2 == 0 ? TransportType.WALK : TransportType.MINIBUS,
                    i % 2 != 0, i % 4, true, false, 10.0));
        }
        AtajoIntelligence intelligence = AtajoIntelligence.train(
                new TravelTimeDataset(samples),
                SyntheticDatasetGenerator.SEED,
                EstimationConditions.of(false, false));

        assertFalse(intelligence.getTrainedModel().isActive());
        assertFalse(intelligence.getTrainedModel().getInactiveReason().isEmpty());
        assertTrue(intelligence.getEstimator() instanceof ConstantTimeEstimator);
    }

    @Test
    public void caminataCeroProduceCeroYClampSeRegistra() {
        double[] weights = new double[FeatureEncoder.FEATURE_COUNT];
        weights[0] = 13.9;
        LinearTravelTimeEstimator estimator = new LinearTravelTimeEstimator(
                new LinearTravelTimeModel(weights), EstimationConditions.of(false, false));

        Edge zero = new Edge("z", "a", "b", TransportType.WALK, "w", 0, 0, 0, null, null);
        assertEquals(0.0, estimator.estimateMinutes(zero,
                BoardingContext.continuation()), 1e-9);

        double[] negative = new double[FeatureEncoder.FEATURE_COUNT];
        negative[0] = -10;
        LinearTravelTimeEstimator clamped = new LinearTravelTimeEstimator(
                new LinearTravelTimeModel(negative), EstimationConditions.of(false, false));
        Edge walk = new Edge("w", "a", "b", TransportType.WALK, "w", 1000, 10, 0, null, null);
        assertEquals(0.0, clamped.estimateMinutes(walk,
                BoardingContext.continuation()), 1e-9);
        assertEquals(1, clamped.getClampedCount());
        assertFalse(clamped.getLastClamp().isEmpty());
    }
}
