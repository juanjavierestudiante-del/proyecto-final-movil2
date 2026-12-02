package com.atajo.app.data.user;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UserRepositoryTest {

    @Test
    public void persisteUsuariosEntreInstancias() {
        InMemoryStore store = new InMemoryStore();
        UserRepository first = new UserRepository(store, new PasswordHasher());
        User registered = first.register("Ana", "ana@example.com", "", "",
                "clave123");

        // Nueva instancia sobre el mismo almacenamiento (simula reabrir la app).
        UserRepository reopened = new UserRepository(store, new PasswordHasher());
        User found = reopened.findById(registered.getId());
        assertNotNull(found);
        assertEquals("ana@example.com", found.getEmail());
        assertNotNull(reopened.login("ANA@example.com", "clave123"));
        assertTrue(reopened.emailExists("ana@example.com"));
    }

    @Test
    public void actualizaPerfilYFotoDeFormaPersistente() {
        InMemoryStore store = new InMemoryStore();
        UserRepository repository = new UserRepository(store, new PasswordHasher());
        User user = repository.register("Ana", "ana@example.com", "", "",
                "clave123");

        repository.updateProfile(user.getId(), "Ana María", "70000000", "Miraflores");
        repository.updatePhoto(user.getId(), user.getId() + ".jpg");

        UserRepository reopened = new UserRepository(store, new PasswordHasher());
        User found = reopened.findById(user.getId());
        assertEquals("Ana María", found.getFullName());
        assertEquals("70000000", found.getPhone());
        assertEquals("Miraflores", found.getZone());
        assertEquals(user.getId() + ".jpg", found.getPhotoFileName());
    }

    @Test
    public void usuarioInexistenteNoSeActualiza() {
        UserRepository repository = new UserRepository(new InMemoryStore(),
                new PasswordHasher());
        assertNull(repository.updateProfile("no-existe", "Ana", "", ""));
        assertNull(repository.updatePhoto("no-existe", "foto.jpg"));
        assertNull(repository.removePhoto("no-existe"));
    }
}
