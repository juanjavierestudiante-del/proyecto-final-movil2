package com.atajo.app.data.user;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Serializa el catálogo de usuarios a JSON. No depende de Android, por lo que
 * se puede probar en JVM.
 */
public final class UserJsonCodec {

    private UserJsonCodec() {
    }

    public static String encode(List<User> users) {
        JSONArray array = new JSONArray();
        if (users != null) {
            for (User user : users) {
                JSONObject item = new JSONObject();
                try {
                    item.put("id", user.getId());
                    item.put("fullName", user.getFullName());
                    item.put("email", user.getEmail());
                    item.put("passwordHash", user.getPasswordHash());
                    item.put("passwordSalt", user.getPasswordSalt());
                    item.put("phone", user.getPhone());
                    item.put("zone", user.getZone());
                    item.put("photoFileName", user.getPhotoFileName() != null
                            ? user.getPhotoFileName() : JSONObject.NULL);
                    item.put("createdAt", user.getCreatedAt());
                } catch (JSONException e) {
                    throw new IllegalStateException("No se pudo serializar el usuario", e);
                }
                array.put(item);
            }
        }
        JSONObject root = new JSONObject();
        try {
            root.put("users", array);
        } catch (JSONException e) {
            throw new IllegalStateException("No se pudo serializar el catálogo", e);
        }
        return root.toString();
    }

    public static List<User> decode(String json) throws JSONException {
        List<User> result = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        JSONObject root = new JSONObject(json);
        JSONArray array = root.optJSONArray("users");
        if (array == null) {
            return result;
        }
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            String photoFileName = null;
            if (!item.isNull("photoFileName")) {
                photoFileName = item.optString("photoFileName", null);
                if (photoFileName != null && photoFileName.trim().isEmpty()) {
                    photoFileName = null;
                }
            }
            result.add(new User(
                    item.getString("id"),
                    item.optString("fullName"),
                    item.optString("email"),
                    item.optString("passwordHash"),
                    item.optString("passwordSalt"),
                    item.optString("phone"),
                    item.optString("zone"),
                    photoFileName,
                    item.optLong("createdAt", 0L)
            ));
        }
        return result;
    }
}
