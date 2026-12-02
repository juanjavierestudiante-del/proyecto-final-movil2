package com.atajo.app.data.user;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UserCatalogTest {

    private UserCatalog newCatalog() {
        return new UserCatalog(null, new PasswordHasher());
    }

    @Test
    public void registraYAutenticaUnUsuario() {
        UserCatalog catalog = newCatalog();
        User user = catalog.register("Ana Pérez", "Ana@Example.com ",
                "71234567", "Sopocachi", "clave123", 1000L);

        assertNotNull(user.getId());
        assertEquals("ana@example.com", user.getEmail());
        assertEquals("Ana Pérez", user.getFullName());
        assertEquals("Sopocachi", user.getZone());
        assertTrue(catalog.emailExists("ANA@example.com"));

        User authenticated = catalog.authenticate("ana@example.com", "clave123");
        assertNotNull(authenticated);
        assertEquals(user.getId(), authenticated.getId());
        assertNull(catalog.authenticate("ana@example.com", "incorrecta"));
    }

    @Test
    public void noPermiteCorreosDuplicados() {
        UserCatalog catalog = newCatalog();
        catalog.register("Ana", "ana@example.com", "", "", "clave123", 1L);

        UserValidationException error = assertThrows(UserValidationException.class,
                () -> catalog.register("Otra Ana", "ANA@example.com", "", "", "clave456", 2L));
        assertEquals(UserValidationException.Reason.EMAIL_TAKEN, error.getReason());
    }

    @Test
    public void validaNombreCorreoContrasenaYTelefono() {
        UserCatalog catalog = newCatalog();

        assertEquals(UserValidationException.Reason.NAME,
                assertThrows(UserValidationException.class,
                        () -> catalog.register("Al", "a@b.com", "", "", "clave123", 1L))
                        .getReason());
        assertEquals(UserValidationException.Reason.EMAIL,
                assertThrows(UserValidationException.class,
                        () -> catalog.register("Ana", "correo-invalido", "", "", "clave123", 1L))
                        .getReason());
        assertEquals(UserValidationException.Reason.PASSWORD,
                assertThrows(UserValidationException.class,
                        () -> catalog.register("Ana", "a@b.com", "", "", "123", 1L))
                        .getReason());
        assertEquals(UserValidationException.Reason.PHONE,
                assertThrows(UserValidationException.class,
                        () -> catalog.register("Ana", "a@b.com", "123", "", "clave123", 1L))
                        .getReason());
    }

    @Test
    public void actualizaElPerfil() {
        UserCatalog catalog = newCatalog();
        User user = catalog.register("Ana", "ana@example.com", "", "", "clave123", 1L);

        User updated = catalog.updateProfile(user.getId(), "Ana María",
                "70000000", "Miraflores");
        assertNotNull(updated);
        assertEquals("Ana María", updated.getFullName());
        assertEquals("70000000", updated.getPhone());
        assertEquals("Miraflores", updated.getZone());
        assertEquals("Ana María", catalog.findById(user.getId()).getFullName());
        // El correo y la contraseña no cambian con la edición del perfil.
        assertEquals("ana@example.com", updated.getEmail());
        assertEquals(user.getPasswordHash(), updated.getPasswordHash());
    }

    @Test
    public void actualizaYEliminaLaFoto() {
        UserCatalog catalog = newCatalog();
        User user = catalog.register("Ana", "ana@example.com", "", "", "clave123", 1L);

        User withPhoto = catalog.updatePhoto(user.getId(), "ana.jpg");
        assertEquals("ana.jpg", withPhoto.getPhotoFileName());
        assertEquals("ana.jpg", catalog.findById(user.getId()).getPhotoFileName());

        User withoutPhoto = catalog.removePhoto(user.getId());
        assertNull(withoutPhoto.getPhotoFileName());
        assertNull(catalog.findById(user.getId()).getPhotoFileName());
    }

    @Test
    public void elTelefonoVacioEsValidoYSeNormalizaElCorreo() {
        UserCatalog catalog = newCatalog();
        User user = catalog.register("Ana", "  ANA@EXAMPLE.COM  ", null, "  La Paz  ",
                "clave123", 1L);
        assertEquals("ana@example.com", user.getEmail());
        assertEquals("", user.getPhone());
        assertEquals("La Paz", user.getZone());
    }
}
