package com.atajo.app.ml;

import com.atajo.app.routing.TransportType;

import java.util.Arrays;

/**
 * Datos preparados para la presentacion academica en la interfaz.
 */
public final class ModelSummary {

    private final TrainedTravelTimeModel trained;
    private final EstimationConditions conditions;
    private final int clampedCount;
    private final String lastClamp;

    public ModelSummary(TrainedTravelTimeModel trained,
                        EstimationConditions conditions,
                        int clampedCount,
                        String lastClamp) {
        this.trained = trained;
        this.conditions = conditions;
        this.clampedCount = clampedCount;
        this.lastClamp = lastClamp != null ? lastClamp : "";
    }

    public boolean isActive() {
        return trained.isActive();
    }

    public String getModelName() {
        return trained.getModelName();
    }

    public String getInactiveReason() {
        return trained.getInactiveReason();
    }

    public int getDatasetSize() {
        return trained.getDatasetSize();
    }

    public int getTrainSize() {
        return trained.getTrainSize();
    }

    public int getTestSize() {
        return trained.getTestSize();
    }

    public RegressionMetrics getTrainMetrics() {
        return trained.getTrainMetrics();
    }

    public RegressionMetrics getTestMetrics() {
        return trained.getTestMetrics();
    }

    public RegressionMetrics getMeanBaselineMetrics() {
        return trained.getMeanBaselineMetrics();
    }

    public RegressionMetrics getHeuristicBaselineMetrics() {
        return trained.getHeuristicBaselineMetrics();
    }

    public EstimationConditions getConditions() {
        return conditions;
    }

    public int getClampedCount() {
        return clampedCount;
    }

    public String getLastClamp() {
        return lastClamp;
    }

    public double[] getWeights() {
        return trained.getWeights();
    }

    /**
     * Prediccion de ejemplo para la hoja academica. Usa el modelo entrenado
     * y las condiciones actuales; no forma parte del dataset de evaluacion.
     */
    public double predictExample(TransportType mode, double distanceMeters,
                                 boolean boarding, int transfers, boolean peak) {
        TravelTimeSample example = new TravelTimeSample("ejemplo", distanceMeters,
                mode, boarding, transfers, peak, conditions.isRain(), 0.0);
        return trained.getModel().predict(FeatureEncoder.encode(example)).getValue();
    }

    public String weightsAsText() {
        double[] weights = getWeights();
        String[] names = FeatureEncoder.featureNames();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < weights.length; i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(names[i]).append(" = ")
                    .append(String.format(java.util.Locale.US, "%.4f", weights[i]));
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return "ModelSummary{active=" + isActive()
                + ", dataset=" + getDatasetSize()
                + ", weights=" + Arrays.toString(getWeights()) + '}';
    }
}
