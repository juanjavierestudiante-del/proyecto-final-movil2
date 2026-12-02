package com.atajo.app.data.user;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Implementación de KeyValueStore sobre SharedPreferences.
 */
public final class SharedPreferencesStore implements KeyValueStore {

    private final SharedPreferences preferences;

    public SharedPreferencesStore(Context context, String name) {
        this.preferences = context.getApplicationContext()
                .getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    @Override
    public String get(String key, String defaultValue) {
        return preferences.getString(key, defaultValue);
    }

    @Override
    public void put(String key, String value) {
        preferences.edit().putString(key, value).apply();
    }

    @Override
    public void remove(String key) {
        preferences.edit().remove(key).apply();
    }
}
