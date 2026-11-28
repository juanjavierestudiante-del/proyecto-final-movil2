package com.atajo.app.models;

import java.util.List;

/**
 * Lugar turístico de La Paz que se muestra en el módulo de Turismo.
 */
public class Place {

    private final String id;
    private final String name;
    private final String category;
    private final String zone;
    private final double latitude;
    private final double longitude;
    private final String idealFor;
    private final String shortDescription;
    private final String description;
    private final int imageResId;
    private final List<String> highlights;
    private final boolean featured;

    public Place(String id,
                 String name,
                 String category,
                 String zone,
                 double latitude,
                 double longitude,
                 String idealFor,
                 String shortDescription,
                 String description,
                 int imageResId,
                 List<String> highlights,
                 boolean featured) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.zone = zone;
        this.latitude = latitude;
        this.longitude = longitude;
        this.idealFor = idealFor;
        this.shortDescription = shortDescription;
        this.description = description;
        this.imageResId = imageResId;
        this.highlights = highlights;
        this.featured = featured;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getZone() {
        return zone;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public boolean hasLocation() {
        return latitude != 0d && longitude != 0d;
    }

    public String getIdealFor() {
        return idealFor;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public String getDescription() {
        return description;
    }

    public int getImageResId() {
        return imageResId;
    }

    public List<String> getHighlights() {
        return highlights;
    }

    public boolean isFeatured() {
        return featured;
    }
}
