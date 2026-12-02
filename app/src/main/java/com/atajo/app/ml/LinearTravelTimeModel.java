package com.atajo.app.ml;

/**
 * Modelo lineal entrenado. Predice minutos y marca cuando el valor crudo cae
 * fuera del rango [0, 180].
 */
public final class LinearTravelTimeModel {

    public static final double MIN_MINUTES = 0.0;
    public static final double MAX_MINUTES = 180.0;

    private final double[] weights;

    public LinearTravelTimeModel(double[] weights) {
        if (weights == null || weights.length != FeatureEncoder.FEATURE_COUNT) {
            throw new IllegalArgumentException(
                    "Se esperaban " + FeatureEncoder.FEATURE_COUNT + " pesos");
        }
        this.weights = weights.clone();
    }

    public double[] getWeights() {
        return weights.clone();
    }

    public Prediction predict(double[] features) {
        if (features == null || features.length != FeatureEncoder.FEATURE_COUNT) {
            throw new IllegalArgumentException(
                    "Se esperaban " + FeatureEncoder.FEATURE_COUNT + " features");
        }
        double raw = 0.0;
        for (int i = 0; i < weights.length; i++) {
            raw += weights[i] * features[i];
        }
        boolean clamped = false;
        double value = raw;
        if (!Double.isFinite(raw)) {
            value = 0.0;
            clamped = true;
        } else if (raw < MIN_MINUTES) {
            value = MIN_MINUTES;
            clamped = true;
        } else if (raw > MAX_MINUTES) {
            value = MAX_MINUTES;
            clamped = true;
        }
        return new Prediction(raw, value, clamped);
    }

    public static final class Prediction {
        private final double raw;
        private final double value;
        private final boolean clamped;

        Prediction(double raw, double value, boolean clamped) {
            this.raw = raw;
            this.value = value;
            this.clamped = clamped;
        }

        public double getRaw() {
            return raw;
        }

        public double getValue() {
            return value;
        }

        public boolean isClamped() {
            return clamped;
        }
    }
}
