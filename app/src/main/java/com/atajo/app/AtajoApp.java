package com.atajo.app;

import android.app.Application;
import android.util.Log;

import com.atajo.app.maps.MapEngine;
import com.atajo.app.ml.AtajoIntelligence;
import com.atajo.app.ml.TrainedTravelTimeModel;

/**
 * Configura osmdroid antes de que cualquier pantalla infle su MapView.
 */
public class AtajoApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        MapEngine.configure(this);
        TrainedTravelTimeModel model = AtajoIntelligence.getInstance(this).getTrainedModel();
        if (model.isActive()) {
            Log.i("AtajoML", "Modelo activo · test MAE="
                    + String.format(java.util.Locale.US, "%.3f", model.getTestMetrics().getMae())
                    + " · R2=" + String.format(java.util.Locale.US, "%.3f",
                    model.getTestMetrics().getR2()));
        } else {
            Log.w("AtajoML", "Modelo desactivado: " + model.getInactiveReason());
        }
    }
}
