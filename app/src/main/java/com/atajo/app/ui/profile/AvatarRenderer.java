package com.atajo.app.ui.profile;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

import androidx.core.content.ContextCompat;

import com.atajo.app.R;
import com.atajo.app.data.user.UserInitials;

/**
 * Dibuja un avatar circular con las iniciales del usuario, para cuando no hay
 * fotografía de perfil.
 */
public final class AvatarRenderer {

    private AvatarRenderer() {
    }

    public static Bitmap initials(Context context, String fullName, int sizePx) {
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
        background.setColor(ContextCompat.getColor(context, R.color.teal_container));
        canvas.drawRect(0f, 0f, sizePx, sizePx, background);

        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setColor(ContextCompat.getColor(context, R.color.brand_teal_dark));
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(sizePx * 0.40f);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));

        Paint.FontMetrics metrics = text.getFontMetrics();
        float baseline = sizePx / 2f - (metrics.ascent + metrics.descent) / 2f;
        canvas.drawText(UserInitials.of(fullName), sizePx / 2f, baseline, text);
        return bitmap;
    }
}
