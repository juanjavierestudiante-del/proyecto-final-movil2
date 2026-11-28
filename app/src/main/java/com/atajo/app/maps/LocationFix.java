package com.atajo.app.maps;

/**
 * Lectura de ubicación independiente de Android para poder validarla y
 * probarla sin framework.
 */
public final class LocationFix {

    private final double latitude;
    private final double longitude;
    private final double accuracyMeters;
    private final long timestampMillis;
    private final String provider;

    public LocationFix(double latitude, double longitude, double accuracyMeters,
                       long timestampMillis, String provider) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.accuracyMeters = accuracyMeters;
        this.timestampMillis = timestampMillis;
        this.provider = provider != null ? provider : "";
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getAccuracyMeters() {
        return accuracyMeters;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }

    public String getProvider() {
        return provider;
    }

    public long ageMillis(long nowMillis) {
        return Math.max(0L, nowMillis - timestampMillis);
    }
}
