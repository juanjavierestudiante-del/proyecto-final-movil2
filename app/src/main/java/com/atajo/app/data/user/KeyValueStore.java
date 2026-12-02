package com.atajo.app.data.user;

/**
 * Abstracción mínima de almacenamiento clave-valor para poder probar la lógica
 * sin Android.
 */
public interface KeyValueStore {

    String get(String key, String defaultValue);

    void put(String key, String value);

    void remove(String key);
}
