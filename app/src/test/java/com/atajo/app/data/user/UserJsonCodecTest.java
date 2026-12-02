package com.atajo.app.data.user;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class UserJsonCodecTest {

    @Test
    public void idaYVueltaConFoto() throws Exception {
        User user = new User("id-1", "Ana Pérez", "ana@example.com",
                "hash", "salt", "71234567", "Sopocachi", "id-1.jpg", 1234L);
        String json = UserJsonCodec.encode(Collections.singletonList(user));

        List<User> decoded = UserJsonCodec.decode(json);
        assertEquals(1, decoded.size());
        User result = decoded.get(0);
        assertEquals("id-1", result.getId());
        assertEquals("Ana Pérez", result.getFullName());
        assertEquals("ana@example.com", result.getEmail());
        assertEquals("hash", result.getPasswordHash());
        assertEquals("salt", result.getPasswordSalt());
        assertEquals("71234567", result.getPhone());
        assertEquals("Sopocachi", result.getZone());
        assertEquals("id-1.jpg", result.getPhotoFileName());
        assertEquals(1234L, result.getCreatedAt());
    }

    @Test
    public void idaYVueltaSinFoto() throws Exception {
        User user = new User("id-2", "Luis", "luis@example.com",
                "h", "s", "", "", null, 1L);
        List<User> decoded = UserJsonCodec.decode(
                UserJsonCodec.encode(Collections.singletonList(user)));
        assertNull(decoded.get(0).getPhotoFileName());
    }

    @Test
    public void soportaCaracteresEspeciales() throws Exception {
        User user = new User("id-3", "Ñandú \"El\" Pérez", "nandu@example.com",
                "h", "s", "", "La Paz / Sopocachi", null, 1L);
        String json = UserJsonCodec.encode(Collections.singletonList(user));
        User result = UserJsonCodec.decode(json).get(0);
        assertEquals("Ñandú \"El\" Pérez", result.getFullName());
        assertEquals("La Paz / Sopocachi", result.getZone());
    }

    @Test
    public void catalogoVacio() throws Exception {
        String json = UserJsonCodec.encode(Collections.emptyList());
        assertTrue(json.contains("users"));
        assertEquals(0, UserJsonCodec.decode(json).size());
        assertEquals(0, UserJsonCodec.decode("").size());
    }

    @Test
    public void variosUsuarios() throws Exception {
        User first = new User("1", "Ana", "ana@example.com", "h1", "s1", "", "", null, 1L);
        User second = new User("2", "Luis", "luis@example.com", "h2", "s2", "", "", null, 2L);
        List<User> decoded = UserJsonCodec.decode(
                UserJsonCodec.encode(Arrays.asList(first, second)));
        assertEquals(2, decoded.size());
        assertEquals("Ana", decoded.get(0).getFullName());
        assertEquals("Luis", decoded.get(1).getFullName());
    }
}
