package com.atajo.app.data.images;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import com.atajo.app.R;
import com.atajo.app.models.TourismPhoto;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Carga imágenes remotas con caché en memoria y en disco, sin librerías
 * externas. El fallback es siempre un placeholder neutro; nunca una
 * ilustración que pueda confundirse con una fotografía.
 */
public final class RemoteImageLoader {

    public interface Callback {
        void onLoaded();

        void onError();
    }

    private static final String CACHE_DIR = "tourism_images";
    private static RemoteImageLoader instance;

    private final Context context;
    private final LruCache<String, Bitmap> memoryCache;
    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());

    private RemoteImageLoader(Context context) {
        this.context = context.getApplicationContext();
        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheKb = Math.max(4 * 1024, maxKb / 8);
        this.memoryCache = new LruCache<>(cacheKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
    }

    public static synchronized RemoteImageLoader getInstance(Context context) {
        if (instance == null) {
            instance = new RemoteImageLoader(context.getApplicationContext());
        }
        return instance;
    }

    public void loadThumbnail(TourismPhoto photo, ImageView view) {
        loadThumbnail(photo, view, R.drawable.ic_photo, null);
    }

    /**
     * @param fallbackResId placeholder que se muestra si la descarga remota
     *                      falla. Evita dejar la tarjeta vacía.
     */
    public void loadThumbnail(TourismPhoto photo, ImageView view, int fallbackResId) {
        loadThumbnail(photo, view, fallbackResId, null);
    }

    public void loadThumbnail(TourismPhoto photo, ImageView view, int fallbackResId,
                              Callback callback) {
        if (photo == null || view == null) {
            return;
        }
        final int fallback = fallbackResId != 0 ? fallbackResId : R.drawable.ic_photo;
        if (!photo.hasRemoteUrl()) {
            view.setTag(null);
            view.setImageResource(fallback);
            if (callback != null) {
                callback.onError();
            }
            return;
        }
        load(displayUrl(photo.getUrl(), 700), view, fallback, 700, callback);
    }

    public void loadFull(TourismPhoto photo, ImageView view, Callback callback) {
        if (photo == null || view == null) {
            return;
        }
        if (!photo.hasRemoteUrl()) {
            view.setTag(null);
            view.setImageResource(R.drawable.ic_photo);
            if (callback != null) {
                callback.onError();
            }
            return;
        }
        load(displayUrl(photo.getUrl(), 1600), view, R.drawable.ic_photo, 1600, callback);
    }

    public void load(String url, ImageView view, int placeholderRes, int targetPx,
                     Callback callback) {
        if (url == null || url.isEmpty()) {
            view.setImageResource(placeholderRes);
            if (callback != null) {
                callback.onError();
            }
            return;
        }
        view.setTag(url);
        view.setImageResource(placeholderRes);

        Bitmap cached = memoryCache.get(url);
        if (cached != null) {
            view.setImageBitmap(cached);
            if (callback != null) {
                callback.onLoaded();
            }
            return;
        }

        executor.execute(() -> {
            Bitmap bitmap = loadFromDisk(url, targetPx);
            if (bitmap == null) {
                bitmap = download(url, targetPx);
                if (bitmap != null) {
                    saveToDisk(url, bitmap);
                }
            }
            final Bitmap result = bitmap;
            main.post(() -> {
                if (!url.equals(view.getTag())) {
                    return;
                }
                if (result != null) {
                    memoryCache.put(url, result);
                    view.setImageBitmap(result);
                    if (callback != null) {
                        callback.onLoaded();
                    }
                } else {
                    view.setImageResource(placeholderRes);
                    if (callback != null) {
                        callback.onError();
                    }
                }
            });
        });
    }

    /** Clave SHA-1 estable para la caché en disco. */
    public static String cacheKey(String url) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(url.getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return Integer.toHexString(url.hashCode());
        }
    }

    private String displayUrl(String url, int targetPx) {
        if (url.contains("res.cloudinary.com") && url.contains("/upload/")
                && !url.contains("/upload/w_")) {
            return url.replace("/upload/",
                    "/upload/w_" + targetPx + ",c_limit,q_auto,f_auto/");
        }
        // Wikimedia solo garantiza la miniatura generada (1920px) para estos
        // archivos; no se reescribe el tamano para evitar respuestas 400.
        return url;
    }

    private Bitmap loadFromDisk(String url, int targetPx) {
        File file = cacheFile(url);
        if (!file.exists()) {
            return null;
        }
        return decodeFile(file, targetPx);
    }

    private void saveToDisk(String url, Bitmap bitmap) {
        File dir = new File(context.getCacheDir(), CACHE_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            return;
        }
        File file = new File(dir, cacheKey(url) + ".img");
        try (FileOutputStream output = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output);
        } catch (IOException ignored) {
            // La caché es opcional.
        }
    }

    private File cacheFile(String url) {
        return new File(new File(context.getCacheDir(), CACHE_DIR),
                cacheKey(url) + ".img");
    }

    private Bitmap download(String url, int targetPx) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(20_000);
            connection.setReadTimeout(30_000);
            connection.setRequestProperty("User-Agent", "Atajo/1.0 (demo academica)");
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                return null;
            }
            try (InputStream input = connection.getInputStream()) {
                byte[] data = readAll(input);
                return decodeBytes(data, targetPx);
            }
        } catch (IOException | OutOfMemoryError e) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static byte[] readAll(InputStream input) throws IOException {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private Bitmap decodeFile(File file, int targetPx) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, targetPx);
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }

    private Bitmap decodeBytes(byte[] data, int targetPx) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, targetPx);
        return BitmapFactory.decodeByteArray(data, 0, data.length, options);
    }

    private static int sampleSize(int width, int height, int target) {
        int sample = 1;
        while (width / (sample * 2) >= target && height / (sample * 2) >= target) {
            sample *= 2;
        }
        return sample;
    }
}
