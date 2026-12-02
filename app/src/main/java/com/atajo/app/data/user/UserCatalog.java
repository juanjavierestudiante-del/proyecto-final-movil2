package com.atajo.app.data.user;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Lógica pura del catálogo de usuarios: registro, autenticación y edición.
 * No depende de Android.
 */
public final class UserCatalog {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MIN_NAME_LENGTH = 3;
    private static final int MAX_NAME_LENGTH = 80;

    private final List<User> users;
    private final PasswordHasher passwordHasher;

    public UserCatalog(List<User> initialUsers, PasswordHasher passwordHasher) {
        this.users = new ArrayList<>(initialUsers != null
                ? initialUsers : Collections.emptyList());
        this.passwordHasher = passwordHasher != null
                ? passwordHasher : new PasswordHasher();
    }

    public List<User> getAll() {
        return Collections.unmodifiableList(users);
    }

    public User findById(String id) {
        if (id == null) {
            return null;
        }
        for (User user : users) {
            if (id.equals(user.getId())) {
                return user;
            }
        }
        return null;
    }

    public User findByEmail(String email) {
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty()) {
            return null;
        }
        for (User user : users) {
            if (normalized.equals(normalizeEmail(user.getEmail()))) {
                return user;
            }
        }
        return null;
    }

    public boolean emailExists(String email) {
        return findByEmail(email) != null;
    }

    public User register(String fullName, String email, String phone, String zone,
                         String rawPassword, long now) {
        String name = requireName(fullName);
        String mail = requireEmail(email);
        if (emailExists(mail)) {
            throw new UserValidationException(UserValidationException.Reason.EMAIL_TAKEN,
                    "Ese correo ya está registrado");
        }
        String password = requirePassword(rawPassword);
        String cleanPhone = validatePhone(phone);
        String cleanZone = trimToEmpty(zone);

        PasswordHasher.PasswordHash hash = passwordHasher.hash(password);
        User user = new User(UUID.randomUUID().toString(), name, mail,
                hash.getHash(), hash.getSalt(), cleanPhone, cleanZone, null, now);
        users.add(user);
        return user;
    }

    /**
     * Devuelve el usuario si las credenciales son correctas; null en caso
     * contrario (no se distingue entre correo inexistente y contraseña mala).
     */
    public User authenticate(String email, String rawPassword) {
        if (email == null || rawPassword == null) {
            return null;
        }
        User user = findByEmail(email);
        if (user == null) {
            return null;
        }
        boolean valid = passwordHasher.verify(rawPassword,
                user.getPasswordSalt(), user.getPasswordHash());
        return valid ? user : null;
    }

    public User updateProfile(String userId, String fullName, String phone, String zone) {
        User current = findById(userId);
        if (current == null) {
            return null;
        }
        String name = requireName(fullName);
        String cleanPhone = validatePhone(phone);
        String cleanZone = trimToEmpty(zone);
        User updated = current.withProfile(name, cleanPhone, cleanZone);
        replace(updated);
        return updated;
    }

    public User updatePhoto(String userId, String fileName) {
        User current = findById(userId);
        if (current == null) {
            return null;
        }
        User updated = current.withPhoto(fileName);
        replace(updated);
        return updated;
    }

    public User removePhoto(String userId) {
        User current = findById(userId);
        if (current == null) {
            return null;
        }
        User updated = current.withoutPhoto();
        replace(updated);
        return updated;
    }

    private void replace(User updated) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getId().equals(updated.getId())) {
                users.set(i, updated);
                return;
            }
        }
    }

    public static String normalizeEmail(String email) {
        return email != null ? email.trim().toLowerCase(Locale.ROOT) : "";
    }

    private String requireName(String fullName) {
        String name = fullName != null ? fullName.trim() : "";
        if (name.length() < MIN_NAME_LENGTH || name.length() > MAX_NAME_LENGTH) {
            throw new UserValidationException(UserValidationException.Reason.NAME,
                    "Ingresa un nombre válido");
        }
        return name;
    }

    private String requireEmail(String email) {
        String mail = normalizeEmail(email);
        if (mail.isEmpty() || !EMAIL_PATTERN.matcher(mail).matches()) {
            throw new UserValidationException(UserValidationException.Reason.EMAIL,
                    "Ingresa un correo válido");
        }
        return mail;
    }

    private String requirePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new UserValidationException(UserValidationException.Reason.PASSWORD,
                    "La contraseña debe tener al menos 6 caracteres");
        }
        return rawPassword;
    }

    private String validatePhone(String phone) {
        String trimmed = phone != null ? phone.trim() : "";
        if (trimmed.isEmpty()) {
            return "";
        }
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() < 7 || digits.length() > 15) {
            throw new UserValidationException(UserValidationException.Reason.PHONE,
                    "Ingresa un teléfono válido");
        }
        return trimmed;
    }

    private String trimToEmpty(String value) {
        return value != null ? value.trim() : "";
    }
}
