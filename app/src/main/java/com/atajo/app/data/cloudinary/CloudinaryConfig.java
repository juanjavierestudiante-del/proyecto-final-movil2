package com.atajo.app.data.cloudinary;

import android.content.Context;

import com.atajo.app.R;

/**
 * Configuración pública de Cloudinary. El API Secret nunca forma parte del
 * APK: solo se usa el Cloud Name y un preset unsigned.
 */
public final class CloudinaryConfig {

    private final String cloudName;
    private final String uploadPreset;

    public CloudinaryConfig(String cloudName, String uploadPreset) {
        this.cloudName = cloudName != null ? cloudName.trim() : "";
        this.uploadPreset = uploadPreset != null ? uploadPreset.trim() : "";
    }

    public static CloudinaryConfig from(Context context) {
        return new CloudinaryConfig(
                context.getString(R.string.cloudinary_cloud_name),
                context.getString(R.string.cloudinary_upload_preset));
    }

    public boolean isConfigured() {
        return isRealValue(cloudName) && isRealValue(uploadPreset);
    }

    public String getCloudName() {
        return cloudName;
    }

    public String getUploadPreset() {
        return uploadPreset;
    }

    public String uploadUrl() {
        return "https://api.cloudinary.com/v1_1/" + cloudName + "/image/upload";
    }

    private static boolean isRealValue(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        String upper = value.toUpperCase();
        return !upper.contains("REPLACE")
                && !upper.contains("CHANGE_ME")
                && !upper.contains("YOUR_")
                && !value.equals("...");
    }
}
