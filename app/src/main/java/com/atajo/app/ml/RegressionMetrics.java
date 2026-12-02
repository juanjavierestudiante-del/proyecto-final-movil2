package com.atajo.app.ml;

/**
 * Metricas de regresion calculadas sobre un conjunto de evaluacion.
 */
public final class RegressionMetrics {

    private final int count;
    private final double mae;
    private final double rmse;
    private final double r2;

    public RegressionMetrics(int count, double mae, double rmse, double r2) {
        this.count = count;
        this.mae = mae;
        this.rmse = rmse;
        this.r2 = r2;
    }

    public static RegressionMetrics empty() {
        return new RegressionMetrics(0, 0.0, 0.0, 0.0);
    }

    public static RegressionMetrics evaluate(double[] actual, double[] predicted) {
        if (actual == null || predicted == null || actual.length != predicted.length) {
            throw new IllegalArgumentException("Arreglos de evaluacion invalidos");
        }
        if (actual.length == 0) {
            return empty();
        }

        double sumAbs = 0.0;
        double sumSq = 0.0;
        double sum = 0.0;
        for (double value : actual) {
            sum += value;
        }
        double mean = sum / actual.length;

        double ssTot = 0.0;
        for (int i = 0; i < actual.length; i++) {
            double error = actual[i] - predicted[i];
            sumAbs += Math.abs(error);
            sumSq += error * error;
            double centered = actual[i] - mean;
            ssTot += centered * centered;
        }
        double ssRes = sumSq;
        double r2;
        if (ssTot < 1e-12) {
            r2 = ssRes < 1e-12 ? 1.0 : 0.0;
        } else {
            r2 = 1.0 - ssRes / ssTot;
        }
        return new RegressionMetrics(actual.length,
                sumAbs / actual.length,
                Math.sqrt(sumSq / actual.length),
                r2);
    }

    public int getCount() {
        return count;
    }

    public double getMae() {
        return mae;
    }

    public double getRmse() {
        return rmse;
    }

    public double getR2() {
        return r2;
    }
}
