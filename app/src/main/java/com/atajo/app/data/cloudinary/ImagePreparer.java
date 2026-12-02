package com.atajo.app.data.cloudinary;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Decodifica, corrige la orientación, reduce y comprime una imagen antes de
 * subirla. El JPEG resultante se mantiene por debajo de un tamaño razonable.
 */
public final class ImagePreparer {

    public static final class PreparedImage {
        private final byte[] bytes;
        private final String mimeType;

        public PreparedImage(byte[] bytes, String mimeType) {
            this.bytes = bytes;
            this.mimeType = mimeType;
        }

        public byte[] getBytes() {
            return bytes;
        }

        public String getMimeType() {
            return mimeType;
        }
    }

    private ImagePreparer() {
    }

    public static PreparedImage prepare(Context context, Uri uri, int maxSize, int quality)
            throws IOException {
        Bitmap bitmap = decode(context, uri, maxSize);
        if (bitmap == null) {
            throw new IOException("No se pudo leer la imagen");
        }
        Bitmap oriented = applyExif(context, uri, bitmap);
        Bitmap scaled = scale(oriented, maxSize);
        if (scaled != oriented) {
            oriented.recycle();
        }
        Bitmap opaque = toOpaque(scaled);
        if (opaque != scaled) {
            scaled.recycle();
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        opaque.compress(Bitmap.CompressFormat.JPEG, quality, output);
        opaque.recycle();
        return new PreparedImage(output.toByteArray(), "image/jpeg");
    }

    public static Bitmap decodePreview(Context context, Uri uri, int maxSize) {
        try {
            Bitmap bitmap = decode(context, uri, maxSize);
            if (bitmap == null) {
                return null;
            }
            Bitmap oriented = applyExif(context, uri, bitmap);
            Bitmap scaled = scale(oriented, maxSize);
            if (scaled != oriented) {
                oriented.recycle();
            }
            return scaled;
        } catch (IOException e) {
            return null;
        }
    }

    private static Bitmap decode(Context context, Uri uri, int maxSize) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(stream, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSize);
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(stream, null, options);
        }
    }

    private static Bitmap applyExif(Context context, Uri uri, Bitmap bitmap) {
        int orientation;
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            if (stream == null) {
                return bitmap;
            }
            ExifInterface exif = new ExifInterface(stream);
            orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
        } catch (Exception e) {
            return bitmap;
        }
        int degrees;
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                degrees = 90;
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                degrees = 180;
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                degrees = 270;
                break;
            default:
                return bitmap;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0,
                bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) {
            bitmap.recycle();
        }
        return rotated;
    }

    private static Bitmap scale(Bitmap bitmap, int maxSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int largest = Math.max(width, height);
        if (largest <= maxSize) {
            return bitmap;
        }
        float ratio = (float) maxSize / largest;
        return Bitmap.createScaledBitmap(bitmap,
                Math.max(1, Math.round(width * ratio)),
                Math.max(1, Math.round(height * ratio)), true);
    }

    private static Bitmap toOpaque(Bitmap bitmap) {
        if (!bitmap.hasAlpha()) {
            return bitmap;
        }
        Bitmap opaque = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(opaque);
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(bitmap, 0, 0, null);
        return opaque;
    }

    private static int sampleSize(int width, int height, int target) {
        int sample = 1;
        while (width / (sample * 2) >= target && height / (sample * 2) >= target) {
            sample *= 2;
        }
        return sample;
    }
}
