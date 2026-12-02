package com.atajo.app.ml;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Coleccion inmutable de muestras sinteticas.
 */
public final class TravelTimeDataset {

    private final List<TravelTimeSample> samples;

    public TravelTimeDataset(List<TravelTimeSample> samples) {
        this.samples = Collections.unmodifiableList(new ArrayList<>(samples));
    }

    public List<TravelTimeSample> getSamples() {
        return samples;
    }

    public int size() {
        return samples.size();
    }

    public boolean isEmpty() {
        return samples.isEmpty();
    }
}
