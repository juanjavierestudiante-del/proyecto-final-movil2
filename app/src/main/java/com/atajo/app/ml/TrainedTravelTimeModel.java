package com.atajo.app.ml;

/**
 * Resultado del entrenamiento: modelo, metricas y decision de activacion.
 */
public final class TrainedTravelTimeModel {

    public static final String MODEL_NAME = "Atajo Intelligence - regresion lineal Ridge";

    private final String modelName;
    private final LinearTravelTimeModel model;
    private final RegressionMetrics trainMetrics;
    private final RegressionMetrics testMetrics;
    private final RegressionMetrics meanBaselineMetrics;
    private final RegressionMetrics heuristicBaselineMetrics;
    private final int datasetSize;
    private final int trainSize;
    private final int testSize;
    private final boolean active;
    private final String inactiveReason;
    private final long seed;

    public TrainedTravelTimeModel(String modelName,
                                  LinearTravelTimeModel model,
                                  RegressionMetrics trainMetrics,
                                  RegressionMetrics testMetrics,
                                  RegressionMetrics meanBaselineMetrics,
                                  RegressionMetrics heuristicBaselineMetrics,
                                  int datasetSize,
                                  int trainSize,
                                  int testSize,
                                  boolean active,
                                  String inactiveReason,
                                  long seed) {
        this.modelName = modelName;
        this.model = model;
        this.trainMetrics = trainMetrics;
        this.testMetrics = testMetrics;
        this.meanBaselineMetrics = meanBaselineMetrics;
        this.heuristicBaselineMetrics = heuristicBaselineMetrics;
        this.datasetSize = datasetSize;
        this.trainSize = trainSize;
        this.testSize = testSize;
        this.active = active;
        this.inactiveReason = inactiveReason != null ? inactiveReason : "";
        this.seed = seed;
    }

    public String getModelName() {
        return modelName;
    }

    public LinearTravelTimeModel getModel() {
        return model;
    }

    public double[] getWeights() {
        return model.getWeights();
    }

    public RegressionMetrics getTrainMetrics() {
        return trainMetrics;
    }

    public RegressionMetrics getTestMetrics() {
        return testMetrics;
    }

    public RegressionMetrics getMeanBaselineMetrics() {
        return meanBaselineMetrics;
    }

    public RegressionMetrics getHeuristicBaselineMetrics() {
        return heuristicBaselineMetrics;
    }

    public int getDatasetSize() {
        return datasetSize;
    }

    public int getTrainSize() {
        return trainSize;
    }

    public int getTestSize() {
        return testSize;
    }

    public boolean isActive() {
        return active;
    }

    public String getInactiveReason() {
        return inactiveReason;
    }

    public long getSeed() {
        return seed;
    }
}
