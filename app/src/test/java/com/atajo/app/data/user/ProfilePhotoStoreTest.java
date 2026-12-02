package com.atajo.app.data.user;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ProfilePhotoStoreTest {

    @Test
    public void elNombreDeArchivoSeDerivaDelUsuario() {
        assertEquals("abc-123.jpg", ProfilePhotoStore.fileNameFor("abc-123"));
        assertEquals("user.jpg", ProfilePhotoStore.fileNameFor("user"));
    }
}
