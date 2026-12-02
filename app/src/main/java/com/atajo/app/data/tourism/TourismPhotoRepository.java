package com.atajo.app.data.tourism;

import android.content.Context;

import com.atajo.app.data.user.KeyValueStore;
import com.atajo.app.data.user.SharedPreferencesStore;
import com.atajo.app.models.TourismPhoto;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Combina las fotografías oficiales del catálogo local con las aportaciones
 * de comunidad guardadas en SharedPreferences.
 */
public final class TourismPhotoRepository {

    static final String PREFS_NAME = "atajo_tourism_photos";
    static final String KEY_PHOTOS = "photos_json";
    private static final String ASSET_OFFICIAL = "official_photos.json";
    private static final String EMPTY = "{\"photos\":[]}";

    private static TourismPhotoRepository instance;

    private final KeyValueStore store;
    private final List<TourismPhoto> officialPhotos;
    private final List<TourismPhoto> communityPhotos;

    TourismPhotoRepository(KeyValueStore store, List<TourismPhoto> officialPhotos) {
        this.store = store;
        this.officialPhotos = new ArrayList<>(officialPhotos != null
                ? officialPhotos : Collections.emptyList());
        List<TourismPhoto> loaded;
        try {
            loaded = TourismPhotoJsonCodec.decode(store.get(KEY_PHOTOS, EMPTY));
        } catch (JSONException e) {
            loaded = new ArrayList<>();
        }
        this.communityPhotos = new ArrayList<>(loaded);
    }

    public static synchronized TourismPhotoRepository getInstance(Context context) {
        if (instance == null) {
            Context app = context.getApplicationContext();
            instance = new TourismPhotoRepository(
                    new SharedPreferencesStore(app, PREFS_NAME),
                    loadOfficialPhotos(app));
        }
        return instance;
    }

    /**
     * Fotografías reales del lugar: oficiales primero y luego comunidad.
     * Si no hay ninguna, devuelve una lista vacía; la interfaz usa el
     * placeholder.
     */
    public synchronized List<TourismPhoto> getByPlace(String placeId) {
        List<TourismPhoto> result = new ArrayList<>();
        for (TourismPhoto photo : officialPhotos) {
            if (placeId.equals(photo.getPlaceId())) {
                result.add(photo);
            }
        }
        result.addAll(communityForPlace(placeId));
        return result;
    }

    /**
     * Portada de la tarjeta turística.
     *
     * Política: primera fotografía oficial; si el lugar no tiene oficial, la
     * aportación comunitaria más reciente; si tampoco hay, {@code null} y la
     * interfaz muestra el placeholder. Nunca se crea una ilustración local.
     */
    public synchronized TourismPhoto getCoverPhoto(String placeId) {
        if (placeId == null) {
            return null;
        }
        for (TourismPhoto photo : officialPhotos) {
            if (placeId.equals(photo.getPlaceId())) {
                return photo;
            }
        }
        List<TourismPhoto> community = communityForPlace(placeId);
        return community.isEmpty() ? null : community.get(0);
    }

    public synchronized List<TourismPhoto> getByUser(String userId) {
        List<TourismPhoto> result = new ArrayList<>();
        if (userId == null) {
            return result;
        }
        for (TourismPhoto photo : communityPhotos) {
            if (userId.equals(photo.getUserId())) {
                result.add(photo);
            }
        }
        sortNewestFirst(result);
        return result;
    }

    public synchronized void add(TourismPhoto photo) {
        if (photo == null) {
            return;
        }
        communityPhotos.add(photo);
        persist();
    }

    public synchronized List<TourismPhoto> getCommunityPhotos() {
        return Collections.unmodifiableList(new ArrayList<>(communityPhotos));
    }

    private List<TourismPhoto> communityForPlace(String placeId) {
        List<TourismPhoto> result = new ArrayList<>();
        for (TourismPhoto photo : communityPhotos) {
            if (placeId.equals(photo.getPlaceId())) {
                result.add(photo);
            }
        }
        sortNewestFirst(result);
        return result;
    }

    private static void sortNewestFirst(List<TourismPhoto> photos) {
        Collections.sort(photos, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
    }

    private void persist() {
        store.put(KEY_PHOTOS, TourismPhotoJsonCodec.encode(communityPhotos));
    }

    private static List<TourismPhoto> loadOfficialPhotos(Context context) {
        try (InputStream stream = context.getAssets().open(ASSET_OFFICIAL);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder json = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }
            return OfficialPhotoJsonCodec.parse(json.toString());
        } catch (IOException | JSONException e) {
            // Sin catálogo oficial la interfaz usará el placeholder.
            return Collections.emptyList();
        }
    }
}
