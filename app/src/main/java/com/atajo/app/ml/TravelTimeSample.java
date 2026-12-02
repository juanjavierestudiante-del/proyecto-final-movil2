package com.atajo.app.ml;

import com.atajo.app.routing.TransportType;

import java.util.Objects;

/**
 * Una fila del dataset simulado de tiempos de viaje.
 */
public final class TravelTimeSample {

    private final String id;
    private final double distanceMeters;
    private final TransportType mode;
    private final boolean boarding;
    private final int transfersAtBoarding;
    private final boolean peak;
    private final boolean rain;
    private final double durationMinutes;

    public TravelTimeSample(String id,
                            double distanceMeters,
                            TransportType mode,
                            boolean boarding,
                            int transfersAtBoarding,
                            boolean peak,
                            boolean rain,
                            double durationMinutes) {
        this.id = Objects.requireNonNull(id, "id no puede ser null");
        this.distanceMeters = distanceMeters;
        this.mode = Objects.requireNonNull(mode, "mode no puede ser null");
        this.boarding = boarding;
        this.transfersAtBoarding = Math.max(0, transfersAtBoarding);
        this.peak = peak;
        this.rain = rain;
        this.durationMinutes = durationMinutes;
    }

    public String getId() {
        return id;
    }

    public double getDistanceMeters() {
        return distanceMeters;
    }

    public double getDistanceKm() {
        return distanceMeters / 1000.0;
    }

    public TransportType getMode() {
        return mode;
    }

    public boolean isBoarding() {
        return boarding;
    }

    public int getTransfersAtBoarding() {
        return transfersAtBoarding;
    }

    public boolean isPeak() {
        return peak;
    }

    public boolean isRain() {
        return rain;
    }

    public double getDurationMinutes() {
        return durationMinutes;
    }
}
