package com.atajo.app.ml;

import com.atajo.app.routing.Edge;
import com.atajo.app.routing.time.BoardingContext;
import com.atajo.app.routing.time.SegmentTimeEstimator;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Estimador del router respaldado por el modelo lineal. Registra las
 * predicciones que el clamp tuvo que limitar.
 */
public final class LinearTravelTimeEstimator implements SegmentTimeEstimator {

    private final LinearTravelTimeModel model;
    private final EstimationConditions conditions;
    private final AtomicInteger clampedCount = new AtomicInteger(0);
    private volatile String lastClamp = "";

    public LinearTravelTimeEstimator(LinearTravelTimeModel model,
                                     EstimationConditions conditions) {
        this.model = model;
        this.conditions = conditions != null
                ? conditions : EstimationConditions.of(false, false);
    }

    @Override
    public double estimateMinutes(Edge edge, BoardingContext context) {
        if (edge.getDistanceMeters() <= 0.0) {
            return 0.0;
        }
        LinearTravelTimeModel.Prediction prediction =
                model.predict(FeatureEncoder.encode(edge, context, conditions));
        if (prediction.isClamped()) {
            clampedCount.incrementAndGet();
            lastClamp = edge.getId() + " (" + edge.getTransportType()
                    + ", " + Math.round(edge.getDistanceMeters()) + " m): "
                    + String.format(java.util.Locale.US, "%.2f -> %.2f min",
                    prediction.getRaw(), prediction.getValue());
        }
        return prediction.getValue();
    }

    public LinearTravelTimeModel getModel() {
        return model;
    }

    public EstimationConditions getConditions() {
        return conditions;
    }

    public int getClampedCount() {
        return clampedCount.get();
    }

    public String getLastClamp() {
        return lastClamp;
    }

    public void resetDiagnostics() {
        clampedCount.set(0);
        lastClamp = "";
    }
}
