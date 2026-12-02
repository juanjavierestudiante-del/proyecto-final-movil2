package com.atajo.app.ml;

import java.util.List;

/**
 * Entrena una regresion lineal con regularizacion Ridge mediante ecuaciones
 * normales y eliminacion gaussiana con pivoteo parcial. Sin dependencias
 * externas.
 */
public final class LinearRegressionTrainer {

    public static final double DEFAULT_RIDGE = 1e-3;

    private LinearRegressionTrainer() {
    }

    public static double[] fit(TravelTimeDataset dataset) {
        return fit(dataset, DEFAULT_RIDGE);
    }

    public static double[] fit(TravelTimeDataset dataset, double ridge) {
        if (dataset == null || dataset.isEmpty()) {
            throw new IllegalArgumentException("Dataset de entrenamiento vacio");
        }
        return fit(dataset.getSamples(), ridge);
    }

    public static double[] fit(List<TravelTimeSample> samples, double ridge) {
        if (samples == null || samples.isEmpty()) {
            throw new IllegalArgumentException("Muestras de entrenamiento vacias");
        }
        int n = FeatureEncoder.FEATURE_COUNT;
        double[][] xtx = new double[n][n];
        double[] xty = new double[n];

        for (TravelTimeSample sample : samples) {
            double[] x = FeatureEncoder.encode(sample);
            double y = sample.getDurationMinutes();
            for (int i = 0; i < n; i++) {
                xty[i] += x[i] * y;
                for (int j = 0; j < n; j++) {
                    xtx[i][j] += x[i] * x[j];
                }
            }
        }

        for (int i = 0; i < n; i++) {
            xtx[i][i] += ridge;
        }

        double[] weights = solve(xtx, xty);
        if (weights == null) {
            throw new IllegalArgumentException(
                    "No se pudo resolver el sistema: matriz singular");
        }
        return weights;
    }

    private static double[] solve(double[][] matrix, double[] rhs) {
        int n = rhs.length;
        double[][] a = new double[n][n + 1];
        for (int i = 0; i < n; i++) {
            System.arraycopy(matrix[i], 0, a[i], 0, n);
            a[i][n] = rhs[i];
        }

        for (int col = 0; col < n; col++) {
            int pivot = col;
            double best = Math.abs(a[col][col]);
            for (int row = col + 1; row < n; row++) {
                double value = Math.abs(a[row][col]);
                if (value > best) {
                    best = value;
                    pivot = row;
                }
            }
            if (best < 1e-12) {
                return null;
            }
            if (pivot != col) {
                double[] tmp = a[col];
                a[col] = a[pivot];
                a[pivot] = tmp;
            }
            double diag = a[col][col];
            for (int row = col + 1; row < n; row++) {
                double factor = a[row][col] / diag;
                if (factor == 0.0) {
                    continue;
                }
                for (int j = col; j <= n; j++) {
                    a[row][j] -= factor * a[col][j];
                }
            }
        }

        double[] solution = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double sum = a[i][n];
            for (int j = i + 1; j < n; j++) {
                sum -= a[i][j] * solution[j];
            }
            solution[i] = sum / a[i][i];
        }
        return solution;
    }

    static double[] predicted(LinearTravelTimeModel model,
                              List<TravelTimeSample> samples) {
        double[] result = new double[samples.size()];
        for (int i = 0; i < samples.size(); i++) {
            result[i] = model.predict(FeatureEncoder.encode(samples.get(i))).getValue();
        }
        return result;
    }

    static double[] actual(List<TravelTimeSample> samples) {
        double[] result = new double[samples.size()];
        for (int i = 0; i < samples.size(); i++) {
            result[i] = samples.get(i).getDurationMinutes();
        }
        return result;
    }

    static double meanDuration(List<TravelTimeSample> samples) {
        if (samples.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (TravelTimeSample sample : samples) {
            sum += sample.getDurationMinutes();
        }
        return sum / samples.size();
    }

}
