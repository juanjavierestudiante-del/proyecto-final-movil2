package com.atajo.app;

import android.app.Application;

import com.atajo.app.maps.MapEngine;

/**
 * Configura osmdroid antes de que cualquier pantalla infle su MapView.
 */
public class AtajoApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        MapEngine.configure(this);
    }
}
