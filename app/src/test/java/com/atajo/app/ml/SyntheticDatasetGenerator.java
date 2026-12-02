package com.atajo.app.ml;

import com.atajo.app.routing.TransportType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Generador determinista del dataset sintetico usado para demostrar el
 * entrenamiento. Vive en pruebas; el CSV versionado se produce con el.
 */
public final class SyntheticDatasetGenerator {

    public static final long SEED = 20261129L;
    public static final int ROWS_PER_MODE = 200;

    /**
     * Coeficientes verdaderos del generador. No son velocidades reales del
     * transporte paceño: son parametros de diseno de la demostracion.
     */
    public static final double[] TRUE_WEIGHTS = {
            13.9, // d * WALK min/km
            4.2,  // d * TELEFERICO min/km
            5.7,  // d * MINIBUS min/km
            5.1,  // d * MICRO min/km
            3.0,  // boarding TELEFERICO min
            2.5,  // boarding MINIBUS min
            2.0,  // boarding MICRO min
            2.5,  // k transbordos min
            1.5,  // d * peak min/km
            1.0,  // boarding * peak min
            1.0   // d * rain min/km
    };

    private static final double MIN_DISTANCE = 150.0;
    private static final double MAX_DISTANCE = 5500.0;

    private SyntheticDatasetGenerator() {
    }

    public static TravelTimeDataset generate() {
        return generate(true);
    }

    public static TravelTimeDataset generate(boolean withNoise) {
        Random random = new Random(SEED);
        List<TravelTimeSample> samples = new ArrayList<>();
        int counter = 1;

        counter = addWalk(samples, random, counter, withNoise);
        counter = addMode(samples, random, counter, withNoise, TransportType.TELEFERICO);
        counter = addMode(samples, random, counter, withNoise, TransportType.MINIBUS);
        addMode(samples, random, counter, withNoise, TransportType.MICRO);

        return new TravelTimeDataset(samples);
    }

    private static int addWalk(List<TravelTimeSample> samples, Random random,
                               int counter, boolean withNoise) {
        for (int j = 0; j < ROWS_PER_MODE; j++) {
            double distance = distance(random);
            boolean peak = j % 2 == 0;
            boolean rain = (j / 2) % 2 == 0;
            double duration = TRUE_WEIGHTS[0] * distance / 1000.0
                    + (peak ? TRUE_WEIGHTS[8] * distance / 1000.0 : 0.0)
                    + (rain ? TRUE_WEIGHTS[10] * distance / 1000.0 : 0.0);
            duration = applyNoise(duration, random, withNoise);
            samples.add(new TravelTimeSample(sampleId(counter++), distance,
                    TransportType.WALK, false, 0, peak, rain, duration));
        }
        return counter;
    }

    private static int addMode(List<TravelTimeSample> samples, Random random,
                               int counter, boolean withNoise, TransportType mode) {
        int slopeIndex;
        int boardingIndex;
        switch (mode) {
            case TELEFERICO:
                slopeIndex = 1;
                boardingIndex = 4;
                break;
            case MICRO:
                slopeIndex = 3;
                boardingIndex = 6;
                break;
            case MINIBUS:
            default:
                slopeIndex = 2;
                boardingIndex = 5;
                break;
        }

        for (int j = 0; j < ROWS_PER_MODE; j++) {
            double distance = distance(random);
            boolean boarding = j < 120;
            int transfers = boarding ? (j / 30) % 4 : 0;
            boolean peak = j % 2 == 0;
            boolean rain = (j / 2) % 2 == 0;

            double duration = TRUE_WEIGHTS[slopeIndex] * distance / 1000.0;
            if (boarding) {
                duration += TRUE_WEIGHTS[boardingIndex];
                duration += TRUE_WEIGHTS[7] * transfers;
                if (peak) {
                    duration += TRUE_WEIGHTS[9];
                }
            }
            if (peak) {
                duration += TRUE_WEIGHTS[8] * distance / 1000.0;
            }
            if (rain) {
                duration += TRUE_WEIGHTS[10] * distance / 1000.0;
            }
            duration = applyNoise(duration, random, withNoise);
            samples.add(new TravelTimeSample(sampleId(counter++), distance,
                    mode, boarding, transfers, peak, rain, duration));
        }
        return counter;
    }

    private static double distance(Random random) {
        double r = random.nextDouble();
        return Math.exp(Math.log(MIN_DISTANCE)
                + r * (Math.log(MAX_DISTANCE) - Math.log(MIN_DISTANCE)));
    }

    private static double applyNoise(double duration, Random random,
                                     boolean withNoise) {
        if (!withNoise) {
            return Math.max(0.5, duration);
        }
        double value = duration + random.nextGaussian() * 0.8;
        if (random.nextDouble() < 0.02) {
            value *= 1.5;
        }
        return Math.max(0.5, value);
    }

    private static String sampleId(int counter) {
        return String.format(Locale.US, "s%04d", counter);
    }

    public static String toCsv(TravelTimeDataset dataset) {
        StringBuilder sb = new StringBuilder();
        sb.append("# DATASET SIMULADO - ATAJO INTELLIGENCE - FASE 07.3\n");
        sb.append("# Generado con semilla ").append(SEED).append(".\n");
        sb.append("# NO representa tiempos reales del transporte paceño.\n");
        sb.append("# Uso exclusivo: demostrar entrenamiento, evaluacion y prediccion.\n");
        sb.append(TravelTimeDatasetParser.HEADER).append('\n');
        for (TravelTimeSample s : dataset.getSamples()) {
            sb.append(s.getId()).append(',')
                    .append(String.format(Locale.US, "%.2f", s.getDistanceMeters())).append(',')
                    .append(s.getMode().name()).append(',')
                    .append(s.isBoarding() ? 1 : 0).append(',')
                    .append(s.getTransfersAtBoarding()).append(',')
                    .append(s.isPeak() ? 1 : 0).append(',')
                    .append(s.isRain() ? 1 : 0).append(',')
                    .append(String.format(Locale.US, "%.4f", s.getDurationMinutes()))
                    .append('\n');
        }
        return sb.toString();
    }
}
