package com.atajo.app.data.tourism;

import com.atajo.app.models.TourismPhoto;
import com.atajo.app.models.TourismPhotoType;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Serializa las fotografías de comunidad para la persistencia local. */
public final class TourismPhotoJsonCodec {

    private TourismPhotoJsonCodec() {
    }

    public static String encode(List<TourismPhoto> photos) {
        JSONArray array = new JSONArray();
        if (photos != null) {
            for (TourismPhoto photo : photos) {
                JSONObject item = new JSONObject();
                try {
                    item.put("id", photo.getId());
                    item.put("placeId", photo.getPlaceId());
                    item.put("userId", photo.getUserId());
                    item.put("url", photo.getUrl() != null ? photo.getUrl() : JSONObject.NULL);
                    item.put("publicId", photo.getPublicId() != null
                            ? photo.getPublicId() : JSONObject.NULL);
                    item.put("createdAt", photo.getCreatedAt());
                    item.put("type", photo.getType().name());
                    item.put("author", photo.getAuthor());
                    item.put("license", photo.getLicense());
                    item.put("sourceUrl", photo.getSourceUrl());
                } catch (JSONException e) {
                    throw new IllegalStateException("No se pudo serializar la foto", e);
                }
                array.put(item);
            }
        }
        JSONObject root = new JSONObject();
        try {
            root.put("photos", array);
        } catch (JSONException e) {
            throw new IllegalStateException("No se pudo serializar el catálogo", e);
        }
        return root.toString();
    }

    public static List<TourismPhoto> decode(String json) throws JSONException {
        List<TourismPhoto> result = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        JSONObject root = new JSONObject(json);
        JSONArray array = root.optJSONArray("photos");
        if (array == null) {
            return result;
        }
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            String url = item.isNull("url") ? null : item.optString("url", null);
            String publicId = item.isNull("publicId")
                    ? null : item.optString("publicId", null);
            String typeName = item.optString("type", TourismPhotoType.COMUNIDAD.name());
            TourismPhotoType type;
            try {
                type = TourismPhotoType.valueOf(typeName);
            } catch (IllegalArgumentException e) {
                type = TourismPhotoType.COMUNIDAD;
            }
            // Compatibilidad: registros antiguos de ilustracion local no
            // tienen URL. Se ignoran para no mostrarlos como fotografias.
            if (type == TourismPhotoType.OFICIAL && url == null) {
                continue;
            }
            result.add(new TourismPhoto(
                    item.getString("id"),
                    item.getString("placeId"),
                    item.optString("userId", ""),
                    url,
                    publicId,
                    item.optLong("createdAt", 0L),
                    type,
                    item.optString("author", ""),
                    item.optString("license", ""),
                    item.optString("sourceUrl", "")
            ));
        }
        return result;
    }
}
