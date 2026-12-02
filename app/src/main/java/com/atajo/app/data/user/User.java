package com.atajo.app.data.user;

import java.util.Objects;

/**
 * Usuario local de Atajo. El perfil es inmutable: las actualizaciones crean
 * una copia con los campos modificados.
 */
public final class User {

    private final String id;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final String passwordSalt;
    private final String phone;
    private final String zone;
    private final String photoFileName;
    private final long createdAt;

    public User(String id, String fullName, String email,
                String passwordHash, String passwordSalt,
                String phone, String zone, String photoFileName, long createdAt) {
        this.id = Objects.requireNonNull(id, "id no puede ser null");
        this.fullName = fullName != null ? fullName : "";
        this.email = email != null ? email : "";
        this.passwordHash = passwordHash != null ? passwordHash : "";
        this.passwordSalt = passwordSalt != null ? passwordSalt : "";
        this.phone = phone != null ? phone : "";
        this.zone = zone != null ? zone : "";
        this.photoFileName = (photoFileName != null && !photoFileName.trim().isEmpty())
                ? photoFileName : null;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getPasswordSalt() {
        return passwordSalt;
    }

    public String getPhone() {
        return phone;
    }

    public String getZone() {
        return zone;
    }

    public String getPhotoFileName() {
        return photoFileName;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public User withProfile(String fullName, String phone, String zone) {
        return new User(id, fullName, email, passwordHash, passwordSalt,
                phone, zone, photoFileName, createdAt);
    }

    public User withPhoto(String fileName) {
        return new User(id, fullName, email, passwordHash, passwordSalt,
                phone, zone, fileName, createdAt);
    }

    public User withoutPhoto() {
        return withPhoto(null);
    }
}
