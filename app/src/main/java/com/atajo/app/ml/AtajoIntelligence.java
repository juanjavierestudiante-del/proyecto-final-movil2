package com.atajo.app.ml;

import android.content.Context;

import com.atajo.app.routing.time.ConstantTimeEstimator;
import com.atajo.app.routing.time.SegmentTimeEstimator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Fachada de Atajo Intelligence: carga el dataset sintetico, entrena, evalua
 * con las guardas de activacion y expone el estimador que usa el router.
 */
public final class AtajoIntelligence {

    public static final long SEED = 20261129L;
    public static final double RIDGE = LinearRegressionTrainer.DEFAULT_RIDGE;
    public static final double MIN_TEST_R2 = 0.75;
    public static final double MIN_MAE_IMPROVEMENT_VS_MEAN = 0.20;
    public static final double MIN_MAE_IMPROVEMENT_VS_HEURISTIC = 0.10;

    private static final String DATASET_ASSET = "ml/travel_time_demo.csv";
    private static volatile AtajoIntelligence instance;

    private final TrainedTravelTimeModel trained;
    private final EstimationConditions conditions;
    private final SegmentTimeEstimator estimator;

    private AtajoIntelligence(TrainedTravelTimeModel trained,
                              EstimationConditions conditions) {
        this.trained = trained;
        this.conditions = conditions;
        this.estimator = trained.isActive()
                ? new LinearTravelTimeEstimator(trained.getModel(), conditions)
                : new ConstantTimeEstimator();
    }

    public static synchronized AtajoIntelligence getInstance(Context context) {
        if (instance == null) {
            instance = load(context.getApplicationContext());
        }
        return instance;
    }

    private static AtajoIntelligence load(Context context) {
        EstimationConditions conditions = EstimationConditions.current();
        try (InputStream stream = context.getAssets().open(DATASET_ASSET);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return train(TravelTimeDatasetParser.parse(sb.toString()),
                    SEED, conditions);
        } catch (IOException | RuntimeException e) {
            return failed("No se pudo cargar el dataset: " + e.getMessage(), conditions);
        }
    }

    public static AtajoIntelligence train(TravelTimeDataset dataset, long seed,
                                          EstimationConditions conditions) {
        if (dataset == null || dataset.isEmpty()) {
            return failed("Dataset vacio", conditions);
        }
        EstimationConditions effectiveConditions = conditions != null
                ? conditions : EstimationConditions.of(false, false);

        DatasetSplit split = DatasetSplit.stratified(dataset, seed, 0.8);
        List<TravelTimeSample> trainSamples = split.getTrain().getSamples();
        List<TravelTimeSample> testSamples = split.getTest().getSamples();

        double[] weights = LinearRegressionTrainer.fit(split.getTrain(), RIDGE);
        LinearTravelTimeModel model = new LinearTravelTimeModel(weights);

        RegressionMetrics trainMetrics = RegressionMetrics.evaluate(
                LinearRegressionTrainer.actual(trainSamples),
                LinearRegressionTrainer.predicted(model, trainSamples));
        RegressionMetrics testMetrics = RegressionMetrics.evaluate(
                LinearRegressionTrainer.actual(testSamples),
                LinearRegressionTrainer.predicted(model, testSamples));

        double trainMean = LinearRegressionTrainer.meanDuration(trainSamples);
        double[] meanPredictions = new double[testSamples.size()];
        java.util.Arrays.fill(meanPredictions, trainMean);
        RegressionMetrics meanBaseline = RegressionMetrics.evaluate(
                LinearRegressionTrainer.actual(testSamples), meanPredictions);

        double[] heuristicPredictions = new double[testSamples.size()];
        for (int i = 0; i < testSamples.size(); i++) {
            heuristicPredictions[i] = heuristicMinutes(testSamples.get(i));
        }
        RegressionMetrics heuristicBaseline = RegressionMetrics.evaluate(
                LinearRegressionTrainer.actual(testSamples), heuristicPredictions);

        String reason = activationFailureReason(weights, testMetrics,
                meanBaseline, heuristicBaseline);
        boolean active = reason.isEmpty();

        TrainedTravelTimeModel trained = new TrainedTravelTimeModel(
                TrainedTravelTimeModel.MODEL_NAME,
                model,
                trainMetrics,
                testMetrics,
                meanBaseline,
                heuristicBaseline,
                dataset.size(),
                trainSamples.size(),
                testSamples.size(),
                active,
                reason,
                seed);

        return new AtajoIntelligence(trained, effectiveConditions);
    }

    private static AtajoIntelligence failed(String reason,
                                            EstimationConditions conditions) {
        double[] zeros = new double[FeatureEncoder.FEATURE_COUNT];
        TrainedTravelTimeModel trained = new TrainedTravelTimeModel(
                TrainedTravelTimeModel.MODEL_NAME,
                new LinearTravelTimeModel(zeros),
                RegressionMetrics.empty(),
                RegressionMetrics.empty(),
                RegressionMetrics.empty(),
                RegressionMetrics.empty(),
                0, 0, 0, false, reason, SEED);
        return new AtajoIntelligence(trained,
                conditions != null ? conditions : EstimationConditions.of(false, false));
    }

    private static String activationFailureReason(double[] weights,
                                                  RegressionMetrics test,
                                                  RegressionMetrics meanBaseline,
                                                  RegressionMetrics heuristicBaseline) {
        for (double weight : weights) {
            if (!Double.isFinite(weight)) {
                return "Pesos no finitos";
            }
        }
        for (int i = 0; i <= 3; i++) {
            if (weights[i] < 0.0) {
                return "Pendiente de distancia negativa";
            }
        }
        if (weights[7] < 0.0) {
            return "Peso de transbordos negativo";
        }
        if (test.getR2() < MIN_TEST_R2) {
            return String.format(java.util.Locale.US,
                    "R2 de test insuficiente (%.3f)", test.getR2());
        }
        double meanMae = meanBaseline.getMae();
        double meanImprovement = meanMae > 0.0
                ? (meanMae - test.getMae()) / meanMae : 0.0;
        if (meanImprovement < MIN_MAE_IMPROVEMENT_VS_MEAN) {
            return String.format(java.util.Locale.US,
                    "Mejora de MAE frente a la media insuficiente (%.1f%%)",
                    meanImprovement * 100.0);
        }
        double heuristicMae = heuristicBaseline.getMae();
        double heuristicImprovement = heuristicMae > 0.0
                ? (heuristicMae - test.getMae()) / heuristicMae : 0.0;
        if (heuristicImprovement < MIN_MAE_IMPROVEMENT_VS_HEURISTIC) {
            return String.format(java.util.Locale.US,
                    "Mejora de MAE frente a la heuristica insuficiente (%.1f%%)",
                    heuristicImprovement * 100.0);
        }
        return "";
    }

    /**
     * Heuristica de referencia: velocidad fija por modo, sin esperas de
     * abordaje, transbordos ni hora pico.
     */
    static double heuristicMinutes(TravelTimeSample sample) {
        double speed;
        switch (sample.getMode()) {
            case WALK:
                speed = 75.0;
                break;
            case TELEFERICO:
                speed = 240.0;
                break;
            case MICRO:
                speed = 195.0;
                break;
            case MINIBUS:
            default:
                speed = 175.0;
                break;
        }
        return sample.getDistanceMeters() / speed;
    }

    public TrainedTravelTimeModel getTrainedModel() {
        return trained;
    }

    public EstimationConditions getConditions() {
        return conditions;
    }

    public SegmentTimeEstimator getEstimator() {
        return estimator;
    }

    public ModelSummary getSummary() {
        int clamped = estimator instanceof LinearTravelTimeEstimator
                ? ((LinearTravelTimeEstimator) estimator).getClampedCount() : 0;
        String lastClamp = estimator instanceof LinearTravelTimeEstimator
                ? ((LinearTravelTimeEstimator) estimator).getLastClamp() : "";
        return new ModelSummary(trained, conditions, clamped, lastClamp);
    }

    public void resetDiagnostics() {
        if (estimator instanceof LinearTravelTimeEstimator) {
            ((LinearTravelTimeEstimator) estimator).resetDiagnostics();
        }
    }

    static void resetForTests() {
        instance = null;
    }
}
