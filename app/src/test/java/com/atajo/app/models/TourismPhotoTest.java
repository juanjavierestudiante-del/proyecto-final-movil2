package com.atajo.app.models;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TourismPhotoTest {

    @Test
    public void fotoOficial() {
        TourismPhoto photo = TourismPhoto.official("id", "place", "url", "pid",
                "Ana", "CC BY-SA 4.0", "source");
        assertTrue(photo.isOfficial());
        assertTrue(photo.hasRemoteUrl());
        assertEquals("Ana", photo.getAuthor());
    }

    @Test
    public void fotoDeComunidad() {
        TourismPhoto photo = TourismPhoto.community("id", "place", "user",
                "url", "pid", 100L);
        assertFalse(photo.isOfficial());
        assertEquals("user", photo.getUserId());
        assertEquals(100L, photo.getCreatedAt());
    }
}
