package com.atajo.app.data.cloudinary;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.atajo.app.models.TourismPhoto;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sube una fotografía a Cloudinary con un preset unsigned. No usa API Key ni
 * API Secret: solo el Cloud Name y el preset públicos.
 */
public final class CloudinaryUploader {

    public interface Callback {
        void onSuccess(TourismPhoto photo);

        void onError(CloudinaryException error);
    }

    public static final class CloudinaryException extends Exception {
        public enum Reason {
            NOT_CONFIGURED,
            INVALID_PLACE,
            PREPARE,
            NETWORK,
            SERVER
        }

        private final Reason reason;

        public CloudinaryException(Reason reason, String message) {
            super(message);
            this.reason = reason;
        }

        public CloudinaryException(Reason reason, String message, Throwable cause) {
            super(message, cause);
            this.reason = reason;
        }

        public Reason getReason() {
            return reason;
        }
    }

    private static final int MAX_IMAGE_SIZE = 1600;
    private static final int JPEG_QUALITY = 85;

    private final Context context;
    private final CloudinaryConfig config;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public CloudinaryUploader(Context context, CloudinaryConfig config) {
        this.context = context.getApplicationContext();
        this.config = config;
    }

    public void shutdown() {
        executor.shutdown();
    }

    /**
     * Carpeta dinámica de comunidad para un lugar. Usa el placeId real y
     * rechaza valores vacíos o con caracteres de plantilla como &lt;placeId&gt;.
     */
    static String communityAssetFolder(String placeId) {
        String clean = placeId != null ? placeId.trim() : "";
        if (clean.isEmpty()
                || clean.contains("<")
                || clean.contains(">")
                || clean.contains("/")
                || clean.contains("\\")
                || clean.contains(" ")) {
            throw new IllegalArgumentException("placeId inválido para la carpeta");
        }
        return "atajo/turismo/" + clean + "/comunidad";
    }

    /**
     * Campos de la subida unsigned. Se usa asset_folder (Dynamic Folders) y
     * nunca folder, para evitar parámetros incompatibles.
     */
    static Map<String, String> communityUploadFields(String uploadPreset, String placeId) {
        String clean = placeId != null ? placeId.trim() : "";
        Map<String, String> fields = new HashMap<>();
        fields.put("upload_preset", uploadPreset);
        fields.put("asset_folder", communityAssetFolder(clean));
        fields.put("tags", "atajo,turismo,comunidad," + clean);
        return fields;
    }

    public void uploadAsync(String placeId, String userId, Uri uri, Callback callback) {
        if (callback == null) {
            return;
        }
        if (!config.isConfigured()) {
            main.post(() -> callback.onError(new CloudinaryException(
                    CloudinaryException.Reason.NOT_CONFIGURED,
                    "Cloudinary no está configurado. Revisa el Cloud Name y el preset.")));
            return;
        }
        executor.execute(() -> {
            try {
                TourismPhoto photo = upload(placeId, userId, uri);
                main.post(() -> callback.onSuccess(photo));
            } catch (CloudinaryException e) {
                main.post(() -> callback.onError(e));
            } catch (Exception e) {
                main.post(() -> callback.onError(new CloudinaryException(
                        CloudinaryException.Reason.NETWORK,
                        "No se pudo subir la fotografía.", e)));
            }
        });
    }

    private TourismPhoto upload(String placeId, String userId, Uri uri)
            throws CloudinaryException {
        ImagePreparer.PreparedImage image;
        try {
            image = ImagePreparer.prepare(context, uri, MAX_IMAGE_SIZE, JPEG_QUALITY);
        } catch (IOException | OutOfMemoryError e) {
            throw new CloudinaryException(CloudinaryException.Reason.PREPARE,
                    "No se pudo preparar la imagen.", e);
        }

        String boundary = "----atajo" + UUID.randomUUID().toString().replace("-", "");
        Map<String, String> fields;
        try {
            fields = communityUploadFields(config.getUploadPreset(), placeId);
        } catch (IllegalArgumentException e) {
            throw new CloudinaryException(CloudinaryException.Reason.INVALID_PLACE,
                    "El lugar no tiene un identificador válido para la carpeta.", e);
        }
        byte[] body = MultipartBodyBuilder.build(boundary, fields, "file",
                "photo.jpg", image.getMimeType(), image.getBytes());

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(config.uploadUrl()).openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(30_000);
            connection.setReadTimeout(60_000);
            connection.setRequestProperty("Content-Type",
                    "multipart/form-data; boundary=" + boundary);
            connection.setRequestProperty("User-Agent", "Atajo/1.0 (demo academica)");
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }

            int code = connection.getResponseCode();
            InputStream responseStream = code >= 200 && code < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String response = readAll(responseStream);
            if (code < 200 || code >= 300) {
                throw new CloudinaryException(CloudinaryException.Reason.SERVER,
                        "Cloudinary rechazó la subida (HTTP " + code + "). "
                                + extractError(response));
            }

            CloudinaryResponse parsed = CloudinaryResponse.parse(response);
            return TourismPhoto.community(
                    UUID.randomUUID().toString(),
                    placeId,
                    userId,
                    parsed.getSecureUrl(),
                    parsed.getPublicId(),
                    System.currentTimeMillis());
        } catch (CloudinaryException e) {
            throw e;
        } catch (IOException | JSONException e) {
            throw new CloudinaryException(CloudinaryException.Reason.NETWORK,
                    "No se pudo conectar con Cloudinary.", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }
        return result.toString();
    }

    private static String extractError(String response) {
        try {
            JSONObject root = new JSONObject(response);
            JSONObject error = root.optJSONObject("error");
            if (error != null) {
                String message = error.optString("message", "");
                if (!message.isEmpty()) {
                    return message;
                }
            }
        } catch (JSONException ignored) {
            // Se devuelve un texto genérico.
        }
        return "";
    }
}
