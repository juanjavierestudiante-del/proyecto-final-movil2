package com.atajo.app.ui.tourism;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class PhotoDateFormatter {

    private PhotoDateFormatter() {
    }

    public static String format(long millis) {
        if (millis <= 0L) {
            return "";
        }
        SimpleDateFormat format = new SimpleDateFormat("d MMM yyyy",
                new Locale("es", "BO"));
        return format.format(new Date(millis));
    }
}
