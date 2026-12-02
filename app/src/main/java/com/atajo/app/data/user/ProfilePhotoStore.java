package com.atajo.app.data.user;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Guarda la foto de perfil en el almacenamiento privado de la app.
 *
 * <p>La imagen se recorta en cuadrado, se reduce a 512 px y se guarda como
 * JPEG. En el usuario solo se persiste el nombre del archivo.</p>
 */
public final class ProfilePhotoStore {

    public interface Callback {
        void onSaved(String fileName);

        void onError(Exception error);
    }

    private static final String DIRECTORY = "profile_photos";
    private static final int MAX_SIZE = 512;
    private static final int LOAD_SIZE = 256;
    private static final int JPEG_QUALITY = 85;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Context context;

    public ProfilePhotoStore(Context context) {
        this.context = context.getApplicationContext();
    }

    public static String fileNameFor(String userId) {
        return userId + ".jpg";
    }

    public File fileFor(String userId, String fileName) {
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        String name = (fileName != null && !fileName.trim().isEmpty())
                ? fileName : fileNameFor(userId);
        return new File(new File(context.getFilesDir(), DIRECTORY), name);
    }

    public Bitmap load(String userId, String fileName) {
        File file = fileFor(userId, fileName);
        if (file == null || !file.exists()) {
            return null;
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, LOAD_SIZE);
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }

    public void saveAsync(String userId, Uri uri, Callback callback) {
        if (userId == null || uri == null || callback == null) {
            return;
        }
        EXECUTOR.execute(() -> {
            try {
                Bitmap bitmap = decodeSquare(uri, MAX_SIZE);
                if (bitmap == null) {
                    throw new IllegalStateException("No se pudo leer la imagen");
                }
                File dir = new File(context.getFilesDir(), DIRECTORY);
                if (!dir.exists() && !dir.mkdirs()) {
                    throw new IllegalStateException("No se pudo crear el directorio de fotos");
                }
                File output = new File(dir, fileNameFor(userId));
                try (OutputStream stream = new FileOutputStream(output)) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream);
                }
                bitmap.recycle();
                MAIN.post(() -> callback.onSaved(output.getName()));
            } catch (Exception e) {
                MAIN.post(() -> callback.onError(e));
            }
        });
    }

    public void delete(String userId, String fileName) {
        File file = fileFor(userId, fileName);
        if (file != null && file.exists()) {
            // Si falla el borrado se conserva el archivo anterior; no es crítico.
            file.delete();
        }
    }

    private Bitmap decodeSquare(Uri uri, int maxSize) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(stream, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSize * 2);
        Bitmap decoded;
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            decoded = BitmapFactory.decodeStream(stream, null, options);
        }
        if (decoded == null) {
            return null;
        }

        int side = Math.min(decoded.getWidth(), decoded.getHeight());
        int left = (decoded.getWidth() - side) / 2;
        int top = (decoded.getHeight() - side) / 2;
        Bitmap square = Bitmap.createBitmap(decoded, left, top, side, side);
        if (square != decoded) {
            decoded.recycle();
        }
        Bitmap scaled = Bitmap.createScaledBitmap(square, maxSize, maxSize, true);
        if (scaled != square) {
            square.recycle();
        }
        return scaled;
    }

    private int sampleSize(int width, int height, int target) {
        int sample = 1;
        while (width / (sample * 2) >= target && height / (sample * 2) >= target) {
            sample *= 2;
        }
        return sample;
    }
}
