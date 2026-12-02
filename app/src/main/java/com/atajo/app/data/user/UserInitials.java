package com.atajo.app.data.user;

import java.util.Locale;

/**
 * Obtiene las iniciales visibles de un nombre para el avatar sin fotografía.
 */
public final class UserInitials {

    private UserInitials() {
    }

    public static String of(String fullName) {
        if (fullName == null) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            initials.append(part.charAt(0));
            if (initials.length() == 2) {
                break;
            }
        }
        if (initials.length() == 0) {
            return "?";
        }
        return initials.toString().toUpperCase(Locale.ROOT);
    }
}
