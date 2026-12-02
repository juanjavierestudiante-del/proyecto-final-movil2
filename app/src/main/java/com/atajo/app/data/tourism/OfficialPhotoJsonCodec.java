package com.atajo.app.data.tourism;

import com.atajo.app.models.TourismPhoto;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Parsea assets/official_photos.json. El catálogo puede estar vacío: la
 * aplicación usa entonces un placeholder neutro, nunca una ilustración.
 */
public final class OfficialPhotoJsonCodec {

    private OfficialPhotoJsonCodec() {
    }

    public static List<TourismPhoto> parse(String json) throws JSONException {
        List<TourismPhoto> result = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        JSONObject root = new JSONObject(json);
        JSONArray places = root.optJSONArray("places");
        if (places == null) {
            return result;
        }
        for (int i = 0; i < places.length(); i++) {
            JSONObject place = places.getJSONObject(i);
            String placeId = place.getString("placeId");
            JSONArray photos = place.optJSONArray("photos");
            if (photos == null) {
                continue;
            }
            for (int j = 0; j < photos.length(); j++) {
                JSONObject photo = photos.getJSONObject(j);
                String url = photo.optString("url", null);
                if (url != null && url.trim().isEmpty()) {
                    url = null;
                }
                if (url == null) {
                    continue;
                }
                String publicId = photo.optString("publicId", null);
                result.add(TourismPhoto.official(
                        placeId + "-official-" + j,
                        placeId,
                        url,
                        publicId,
                        photo.optString("author", ""),
                        photo.optString("license", ""),
                        photo.optString("sourceUrl", "")
                ));
            }
        }
        return result;
    }
}
