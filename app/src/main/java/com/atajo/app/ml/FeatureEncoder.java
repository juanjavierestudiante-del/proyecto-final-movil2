package com.atajo.app.ml;

import com.atajo.app.routing.Edge;
import com.atajo.app.routing.TransportType;
import com.atajo.app.routing.time.BoardingContext;

/**
 * Codifica una muestra o una arista en las 11 features del modelo.
 *
 * <p>No hay intercepto global ni peatonal. La caminata es proporcional a la
 * distancia, de modo que dividirla en varias aristas no aumenta su tiempo.</p>
 */
public final class FeatureEncoder {

    public static final int FEATURE_COUNT = 11;

    private static final String[] NAMES = {
            "d_walk", "d_teleferico", "d_minibus", "d_micro",
            "boarding_teleferico", "boarding_minibus", "boarding_micro",
            "transbordos_k", "d_peak", "boarding_peak", "d_rain"
    };

    private FeatureEncoder() {
    }

    public static String[] featureNames() {
        return NAMES.clone();
    }

    public static double[] encode(TravelTimeSample sample) {
        return encode(sample.getDistanceKm(), sample.getMode(),
                sample.isBoarding(), sample.getTransfersAtBoarding(),
                sample.isPeak(), sample.isRain());
    }

    public static double[] encode(Edge edge, BoardingContext context,
                                  EstimationConditions conditions) {
        boolean boarding = context != null && context.isBoarding();
        int transfers = context != null ? context.getTransfersAtBoarding() : 0;
        return encode(edge.getDistanceMeters() / 1000.0, edge.getTransportType(),
                boarding, transfers,
                conditions != null && conditions.isPeak(),
                conditions != null && conditions.isRain());
    }

    private static double[] encode(double distanceKm,
                                   TransportType mode,
                                   boolean boarding,
                                   int transfersAtBoarding,
                                   boolean peak,
                                   boolean rain) {
        double d = Math.max(0.0, distanceKm);
        boolean walk = mode == TransportType.WALK;
        boolean tel = mode == TransportType.TELEFERICO;
        boolean min = mode == TransportType.MINIBUS;
        boolean mic = mode == TransportType.MICRO;
        boolean boards = boarding && !walk;
        int k = boards ? Math.min(Math.max(0, transfersAtBoarding), 3) : 0;

        double[] x = new double[FEATURE_COUNT];
        x[0] = walk ? d : 0.0;
        x[1] = tel ? d : 0.0;
        x[2] = min ? d : 0.0;
        x[3] = mic ? d : 0.0;
        x[4] = boards && tel ? 1.0 : 0.0;
        x[5] = boards && min ? 1.0 : 0.0;
        x[6] = boards && mic ? 1.0 : 0.0;
        x[7] = k;
        x[8] = peak ? d : 0.0;
        x[9] = peak && boards ? 1.0 : 0.0;
        x[10] = rain ? d : 0.0;
        return x;
    }
}
