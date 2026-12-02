package com.atajo.app.models;

/**
 * Fotografía de la galería de un lugar turístico. Puede ser oficial (Atajo)
 * o aportada por la comunidad. Una portada ausente se representa como null y
 * la interfaz muestra un placeholder; nunca se crea una ilustración local.
 */
public final class TourismPhoto {

    private final String id;
    private final String placeId;
    private final String userId;
    private final String url;
    private final String publicId;
    private final long createdAt;
    private final TourismPhotoType type;
    private final String author;
    private final String license;
    private final String sourceUrl;

    public TourismPhoto(String id, String placeId, String userId,
                        String url, String publicId, long createdAt,
                        TourismPhotoType type, String author, String license,
                        String sourceUrl) {
        this.id = id;
        this.placeId = placeId;
        this.userId = userId != null ? userId : "";
        this.url = url != null && !url.trim().isEmpty() ? url : null;
        this.publicId = publicId != null && !publicId.trim().isEmpty() ? publicId : null;
        this.createdAt = createdAt;
        this.type = type != null ? type : TourismPhotoType.COMUNIDAD;
        this.author = author != null ? author : "";
        this.license = license != null ? license : "";
        this.sourceUrl = sourceUrl != null ? sourceUrl : "";
    }

    public static TourismPhoto community(String id, String placeId, String userId,
                                         String url, String publicId, long createdAt) {
        return new TourismPhoto(id, placeId, userId, url, publicId, createdAt,
                TourismPhotoType.COMUNIDAD, "", "", "");
    }

    public static TourismPhoto official(String id, String placeId, String url,
                                        String publicId, String author, String license,
                                        String sourceUrl) {
        return new TourismPhoto(id, placeId, "", url, publicId, 0L,
                TourismPhotoType.OFICIAL, author, license, sourceUrl);
    }

    public String getId() {
        return id;
    }

    public String getPlaceId() {
        return placeId;
    }

    public String getUserId() {
        return userId;
    }

    public String getUrl() {
        return url;
    }

    public String getPublicId() {
        return publicId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public TourismPhotoType getType() {
        return type;
    }

    public String getAuthor() {
        return author;
    }

    public String getLicense() {
        return license;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public boolean isOfficial() {
        return type == TourismPhotoType.OFICIAL;
    }

    public boolean hasRemoteUrl() {
        return url != null;
    }
}
