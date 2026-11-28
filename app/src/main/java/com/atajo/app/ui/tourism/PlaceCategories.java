package com.atajo.app.ui.tourism;

import android.content.Context;

import com.atajo.app.R;

/**
 * Traduce los códigos de categoría de places.json a etiquetas legibles.
 */
public final class PlaceCategories {

    private PlaceCategories() {
    }

    public static String label(Context context, String category) {
        if (category == null) {
            return "";
        }
        switch (category) {
            case "mirador":
                return context.getString(R.string.category_mirador);
            case "museo":
                return context.getString(R.string.category_museo);
            case "naturaleza":
                return context.getString(R.string.category_naturaleza);
            case "gastronomia":
                return context.getString(R.string.category_gastronomia);
            case "patrimonio":
                return context.getString(R.string.category_patrimonio);
            default:
                return category;
        }
    }
}
