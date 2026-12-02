package com.atajo.app.data.user;

import android.content.Context;

import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Fachada de usuarios: carga el catálogo desde SharedPreferences y persiste
 * cada cambio. Las contraseñas se guardan derivadas con PBKDF2.
 */
public final class UserRepository {

    static final String PREFS_NAME = "atajo_users";
    static final String KEY_USERS = "users_json";
    private static final String EMPTY_CATALOG = "{\"users\":[]}";

    private static UserRepository instance;

    private final KeyValueStore store;
    private final UserCatalog catalog;

    UserRepository(KeyValueStore store, PasswordHasher passwordHasher) {
        this.store = store;
        List<User> initial;
        try {
            initial = UserJsonCodec.decode(store.get(KEY_USERS, EMPTY_CATALOG));
        } catch (JSONException e) {
            // Catálogo corrupto: se empieza vacío en lugar de bloquear la app.
            initial = new ArrayList<>();
        }
        this.catalog = new UserCatalog(initial, passwordHasher);
    }

    private UserRepository(Context context) {
        this(new SharedPreferencesStore(context, PREFS_NAME), new PasswordHasher());
    }

    public static synchronized UserRepository getInstance(Context context) {
        if (instance == null) {
            instance = new UserRepository(context.getApplicationContext());
        }
        return instance;
    }

    public synchronized User register(String fullName, String email, String phone,
                                      String zone, String rawPassword) {
        User user = catalog.register(fullName, email, phone, zone, rawPassword,
                System.currentTimeMillis());
        persist();
        return user;
    }

    public synchronized User login(String email, String rawPassword) {
        return catalog.authenticate(email, rawPassword);
    }

    public synchronized User findById(String id) {
        return catalog.findById(id);
    }

    public synchronized User findByEmail(String email) {
        return catalog.findByEmail(email);
    }

    public synchronized boolean emailExists(String email) {
        return catalog.emailExists(email);
    }

    public synchronized User updateProfile(String userId, String fullName,
                                           String phone, String zone) {
        User user = catalog.updateProfile(userId, fullName, phone, zone);
        if (user != null) {
            persist();
        }
        return user;
    }

    public synchronized User updatePhoto(String userId, String fileName) {
        User user = catalog.updatePhoto(userId, fileName);
        if (user != null) {
            persist();
        }
        return user;
    }

    public synchronized User removePhoto(String userId) {
        User user = catalog.removePhoto(userId);
        if (user != null) {
            persist();
        }
        return user;
    }

    private void persist() {
        store.put(KEY_USERS, UserJsonCodec.encode(catalog.getAll()));
    }
}
