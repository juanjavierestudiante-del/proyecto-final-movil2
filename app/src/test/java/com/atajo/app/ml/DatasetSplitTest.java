package com.atajo.app.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DatasetSplitTest {

    private static Set<String> ids(List<TravelTimeSample> samples) {
        Set<String> result = new HashSet<>();
        for (TravelTimeSample sample : samples) {
            result.add(sample.getId());
        }
        return result;
    }

    @Test
    public void splitEsDeterministaYDisjunto() {
        TravelTimeDataset dataset = SyntheticDatasetGenerator.generate(true);
        DatasetSplit first = DatasetSplit.stratified(dataset,
                SyntheticDatasetGenerator.SEED, 0.8);
        DatasetSplit second = DatasetSplit.stratified(dataset,
                SyntheticDatasetGenerator.SEED, 0.8);

        assertEquals(640, first.getTrain().size());
        assertEquals(160, first.getTest().size());
        assertEquals(ids(first.getTrain().getSamples()),
                ids(second.getTrain().getSamples()));
        assertEquals(ids(first.getTest().getSamples()),
                ids(second.getTest().getSamples()));

        Set<String> train = ids(first.getTrain().getSamples());
        Set<String> test = ids(first.getTest().getSamples());
        train.retainAll(test);
        assertTrue("Train y test no deben solaparse", train.isEmpty());
    }

    @Test
    public void estratificaPorModoYBoarding() {
        TravelTimeDataset dataset = SyntheticDatasetGenerator.generate(true);
        DatasetSplit split = DatasetSplit.stratified(dataset,
                SyntheticDatasetGenerator.SEED, 0.8);

        int walkTrain = 0;
        int walkTest = 0;
        int telBoardingTrain = 0;
        int telBoardingTest = 0;
        for (TravelTimeSample sample : split.getTrain().getSamples()) {
            if (sample.getMode() == com.atajo.app.routing.TransportType.WALK) {
                walkTrain++;
            } else if (sample.getMode() == com.atajo.app.routing.TransportType.TELEFERICO
                    && sample.isBoarding()) {
                telBoardingTrain++;
            }
        }
        for (TravelTimeSample sample : split.getTest().getSamples()) {
            if (sample.getMode() == com.atajo.app.routing.TransportType.WALK) {
                walkTest++;
            } else if (sample.getMode() == com.atajo.app.routing.TransportType.TELEFERICO
                    && sample.isBoarding()) {
                telBoardingTest++;
            }
        }
        assertEquals(160, walkTrain);
        assertEquals(40, walkTest);
        assertEquals(96, telBoardingTrain);
        assertEquals(24, telBoardingTest);
        assertFalse(split.getTrain().isEmpty());
    }
}
