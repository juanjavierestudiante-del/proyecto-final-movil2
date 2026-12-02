package com.atajo.app.data.tourism;

import com.atajo.app.data.user.KeyValueStore;

import java.util.HashMap;
import java.util.Map;

final class InMemoryStore implements KeyValueStore {

    private final Map<String, String> values = new HashMap<>();

    @Override
    public String get(String key, String defaultValue) {
        return values.containsKey(key) ? values.get(key) : defaultValue;
    }

    @Override
    public void put(String key, String value) {
        values.put(key, value);
    }

    @Override
    public void remove(String key) {
        values.remove(key);
    }
}
