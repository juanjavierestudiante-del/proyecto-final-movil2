package com.atajo.app.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LinearRegressionTrainerTest {

    @Test
    public void recuperaCoeficientesSinRuido() {
        TravelTimeDataset dataset = SyntheticDatasetGenerator.generate(false);
        double[] weights = LinearRegressionTrainer.fit(dataset, 0.0);

        assertEquals(FeatureEncoder.FEATURE_COUNT, weights.length);
        for (int i = 0; i < weights.length; i++) {
            assertEquals("Peso " + FeatureEncoder.featureNames()[i],
                    SyntheticDatasetGenerator.TRUE_WEIGHTS[i], weights[i], 1e-6);
        }
    }

    @Test
    public void conRuidoAprendeYGeneraliza() {
        TravelTimeDataset dataset = SyntheticDatasetGenerator.generate(true);
        DatasetSplit split = DatasetSplit.stratified(dataset,
                SyntheticDatasetGenerator.SEED, 0.8);
        double[] weights = LinearRegressionTrainer.fit(split.getTrain());
        LinearTravelTimeModel model = new LinearTravelTimeModel(weights);

        RegressionMetrics metrics = RegressionMetrics.evaluate(
                LinearRegressionTrainer.actual(split.getTest().getSamples()),
                LinearRegressionTrainer.predicted(model, split.getTest().getSamples()));

        assertTrue("R2 test debe ser alto", metrics.getR2() > 0.90);
        assertTrue("MAE test debe ser bajo", metrics.getMae() < 2.0);
        assertTrue("El peso de transbordos debe ser positivo", weights[7] > 0);
    }

    @Test
    public void splitSoloEntregaTrainAlEntrenador() {
        TravelTimeDataset dataset = SyntheticDatasetGenerator.generate(true);
        DatasetSplit split = DatasetSplit.stratified(dataset,
                SyntheticDatasetGenerator.SEED, 0.8);
        double[] weights = LinearRegressionTrainer.fit(split.getTrain());
        assertTrue(weights[0] > 0);
        assertEquals(640, split.getTrain().size());
        assertEquals(160, split.getTest().size());
    }
}
