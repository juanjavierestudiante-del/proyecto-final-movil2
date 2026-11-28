package com.atajo.app.maps;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;

/**
 * Obtiene una ubicacion actual con las APIs nativas de Android.
 *
 * <p>No usa Google Play Services. Solicita una sola actualizacion y, si no
 * llega, ofrece la ultima ubicacion conocida como respaldo para que la
 * interfaz pida confirmacion. No hay seguimiento en segundo plano.</p>
 */
public final class GpsLocationProvider {

    public static final String REASON_PERMISSION = "permission";
    public static final String REASON_DISABLED = "disabled";
    public static final String REASON_TIMEOUT = "timeout";
    public static final String REASON_ERROR = "error";

    private static final long TIMEOUT_MILLIS = 12_000L;

    public interface Callback {
        /**
         * @param validity frescura/precision de la lectura
         * @param fromLastKnown true si es un respaldo y no una lectura nueva
         */
        void onFix(LocationFix fix, LocationValidator.Validity validity, boolean fromLastKnown);

        void onUnavailable(String reason);
    }

    private final Context context;
    private final LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private LocationListener listener;
    private Runnable timeoutRunnable;
    private boolean active;

    public GpsLocationProvider(Context context) {
        this.context = context.getApplicationContext();
        this.locationManager = (LocationManager)
                this.context.getSystemService(Context.LOCATION_SERVICE);
    }

    public boolean hasPermission() {
        return ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isLocationEnabled() {
        if (locationManager == null) {
            return false;
        }
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                return locationManager.isLocationEnabled();
            }
            return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public void requestCurrentLocation(Callback callback) {
        if (callback == null) {
            return;
        }
        cancel();
        if (locationManager == null) {
            callback.onUnavailable(REASON_ERROR);
            return;
        }
        if (!hasPermission()) {
            callback.onUnavailable(REASON_PERMISSION);
            return;
        }
        if (!isLocationEnabled()) {
            callback.onUnavailable(REASON_DISABLED);
            return;
        }

        LocationFix lastKnown = bestLastKnown();
        String provider = chooseProvider();
        if (provider == null) {
            if (lastKnown != null) {
                callback.onFix(lastKnown, LocationValidator.evaluate(lastKnown,
                        System.currentTimeMillis()), true);
            } else {
                callback.onUnavailable(REASON_DISABLED);
            }
            return;
        }

        active = true;
        listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                LocationFix fix = toFix(location);
                LocationValidator.Validity validity = LocationValidator.evaluate(fix,
                        System.currentTimeMillis());
                stopUpdates();
                callback.onFix(fix, validity, false);
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
                // No se usa: basta con la primera lectura o el timeout.
            }

            @Override
            public void onProviderEnabled(String provider) {
                // No se usa.
            }

            @Override
            public void onProviderDisabled(String provider) {
                // No se usa.
            }
        };

        timeoutRunnable = () -> {
            stopUpdates();
            if (lastKnown != null) {
                callback.onFix(lastKnown, LocationValidator.evaluate(lastKnown,
                        System.currentTimeMillis()), true);
            } else {
                callback.onUnavailable(REASON_TIMEOUT);
            }
        };

        try {
            locationManager.requestLocationUpdates(provider, 0L, 0f,
                    listener, Looper.getMainLooper());
            handler.postDelayed(timeoutRunnable, TIMEOUT_MILLIS);
        } catch (SecurityException e) {
            stopUpdates();
            callback.onUnavailable(REASON_PERMISSION);
        } catch (RuntimeException e) {
            stopUpdates();
            callback.onUnavailable(REASON_ERROR);
        }
    }

    public void cancel() {
        stopUpdates();
    }

    private void stopUpdates() {
        active = false;
        if (timeoutRunnable != null) {
            handler.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }
        if (listener != null && locationManager != null) {
            try {
                locationManager.removeUpdates(listener);
            } catch (SecurityException ignored) {
                // Sin permiso ya no hay actualizaciones que quitar.
            }
            listener = null;
        }
    }

    private String chooseProvider() {
        try {
            boolean fineGranted = ContextCompat.checkSelfPermission(context,
                    Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
            if (fineGranted && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                return LocationManager.GPS_PROVIDER;
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                return LocationManager.NETWORK_PROVIDER;
            }
        } catch (RuntimeException ignored) {
            // Sin proveedores disponibles.
        }
        return null;
    }

    private LocationFix bestLastKnown() {
        LocationFix best = null;
        for (String provider : new String[]{
                LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                if (!locationManager.isProviderEnabled(provider)) {
                    continue;
                }
                Location location = locationManager.getLastKnownLocation(provider);
                if (location == null) {
                    continue;
                }
                LocationFix fix = toFix(location);
                if (best == null || fix.getTimestampMillis() > best.getTimestampMillis()) {
                    best = fix;
                }
            } catch (SecurityException ignored) {
                // Sin permiso para ese proveedor; se prueba el siguiente.
            } catch (RuntimeException ignored) {
                // Proveedor no disponible.
            }
        }
        return best;
    }

    private LocationFix toFix(Location location) {
        double accuracy = location.hasAccuracy() ? location.getAccuracy() : Double.MAX_VALUE;
        return new LocationFix(location.getLatitude(), location.getLongitude(),
                accuracy, location.getTime(), location.getProvider());
    }
}
