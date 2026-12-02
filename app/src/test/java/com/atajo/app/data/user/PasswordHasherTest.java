package com.atajo.app.data.user;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    public void noGuardaLaContrasenaEnTextoPlano() {
        PasswordHasher.PasswordHash hash = hasher.hash("clave-segura");
        assertNotNull(hash.getHash());
        assertNotNull(hash.getSalt());
        assertNotEquals("clave-segura", hash.getHash());
        assertFalse(hash.getHash().isEmpty());
        assertFalse(hash.getSalt().isEmpty());
    }

    @Test
    public void verificaLaContrasenaCorrecta() {
        PasswordHasher.PasswordHash hash = hasher.hash("clave-segura");
        assertTrue(hasher.verify("clave-segura", hash.getSalt(), hash.getHash()));
    }

    @Test
    public void rechazaLaContrasenaIncorrecta() {
        PasswordHasher.PasswordHash hash = hasher.hash("clave-segura");
        assertFalse(hasher.verify("otra-clave", hash.getSalt(), hash.getHash()));
    }

    @Test
    public void cadaHashUsaUnSaltDistinto() {
        PasswordHasher.PasswordHash first = hasher.hash("clave-segura");
        PasswordHasher.PasswordHash second = hasher.hash("clave-segura");
        assertNotEquals(first.getSalt(), second.getSalt());
        assertNotEquals(first.getHash(), second.getHash());
    }

    @Test
    public void datosInvalidosNoAutentican() {
        assertFalse(hasher.verify("clave", null, "abc"));
        assertFalse(hasher.verify(null, "abc", "abc"));
        assertFalse(hasher.verify("clave", "no-base64", "tampoco"));
    }
}
