package com.atajo.app.ml;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * Particion determinista y estratificada por (modo, boarding).
 */
public final class DatasetSplit {

    private final TravelTimeDataset train;
    private final TravelTimeDataset test;
    private final long seed;

    private DatasetSplit(TravelTimeDataset train, TravelTimeDataset test, long seed) {
        this.train = train;
        this.test = test;
        this.seed = seed;
    }

    public static DatasetSplit stratified(TravelTimeDataset dataset, long seed,
                                          double trainRatio) {
        if (dataset == null || dataset.isEmpty()) {
            throw new IllegalArgumentException("Dataset vacio");
        }
        if (trainRatio <= 0.0 || trainRatio >= 1.0) {
            throw new IllegalArgumentException("trainRatio debe estar entre 0 y 1");
        }

        Map<String, List<TravelTimeSample>> groups = new TreeMap<>();
        for (TravelTimeSample sample : dataset.getSamples()) {
            String key = sample.getMode().name() + "|" + sample.isBoarding();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(sample);
        }

        Random random = new Random(seed);
        List<TravelTimeSample> train = new ArrayList<>();
        List<TravelTimeSample> test = new ArrayList<>();

        for (Map.Entry<String, List<TravelTimeSample>> entry : groups.entrySet()) {
            List<TravelTimeSample> group = new ArrayList<>(entry.getValue());
            Collections.shuffle(group, random);
            int size = group.size();
            int trainCount = (int) Math.round(size * trainRatio);
            if (size > 1) {
                trainCount = Math.max(1, Math.min(size - 1, trainCount));
            } else {
                trainCount = 1;
            }
            for (int i = 0; i < size; i++) {
                if (i < trainCount) {
                    train.add(group.get(i));
                } else {
                    test.add(group.get(i));
                }
            }
        }

        if (train.isEmpty() || test.isEmpty()) {
            throw new IllegalArgumentException("La particion quedo vacia");
        }
        return new DatasetSplit(new TravelTimeDataset(train),
                new TravelTimeDataset(test), seed);
    }

    public TravelTimeDataset getTrain() {
        return train;
    }

    public TravelTimeDataset getTest() {
        return test;
    }

    public long getSeed() {
        return seed;
    }
}
