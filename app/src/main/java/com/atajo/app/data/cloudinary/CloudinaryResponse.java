package com.atajo.app.data.cloudinary;

import org.json.JSONException;
import org.json.JSONObject;

/** Respuesta mínima de una subida a Cloudinary. */
public final class CloudinaryResponse {

    private final String secureUrl;
    private final String publicId;
    private final int width;
    private final int height;

    public CloudinaryResponse(String secureUrl, String publicId, int width, int height) {
        this.secureUrl = secureUrl;
        this.publicId = publicId;
        this.width = width;
        this.height = height;
    }

    public static CloudinaryResponse parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        String secureUrl = root.optString("secure_url", null);
        String publicId = root.optString("public_id", null);
        if (secureUrl == null || secureUrl.isEmpty() || publicId == null || publicId.isEmpty()) {
            throw new JSONException("Cloudinary no devolvió secure_url/public_id");
        }
        return new CloudinaryResponse(secureUrl, publicId,
                root.optInt("width", 0), root.optInt("height", 0));
    }

    public String getSecureUrl() {
        return secureUrl;
    }

    public String getPublicId() {
        return publicId;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
