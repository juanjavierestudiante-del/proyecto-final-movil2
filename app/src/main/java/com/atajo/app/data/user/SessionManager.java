package com.atajo.app.data.user;

import android.content.Context;

/**
 * Guarda el id del usuario con sesión activa. La sesión es opcional: si no
 * hay id, la app funciona en modo invitado.
 */
public final class SessionManager {

    static final String PREFS_NAME = "atajo_session";
    static final String KEY_ACTIVE_USER = "active_user_id";

    private static SessionManager instance;

    private final KeyValueStore store;

    public SessionManager(KeyValueStore store) {
        this.store = store;
    }

    private SessionManager(Context context) {
        this(new SharedPreferencesStore(context, PREFS_NAME));
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context.getApplicationContext());
        }
        return instance;
    }

    public void setActiveUser(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            clear();
            return;
        }
        store.put(KEY_ACTIVE_USER, userId);
    }

    public String getActiveUserId() {
        String id = store.get(KEY_ACTIVE_USER, null);
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        return id;
    }

    public boolean isLoggedIn() {
        return getActiveUserId() != null;
    }

    public void clear() {
        store.remove(KEY_ACTIVE_USER);
    }
}
