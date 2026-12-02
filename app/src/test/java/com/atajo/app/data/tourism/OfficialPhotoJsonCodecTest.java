package com.atajo.app.data.tourism;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.atajo.app.models.TourismPhoto;

import org.junit.Test;

import java.util.List;

public class OfficialPhotoJsonCodecTest {

    @Test
    public void parseaPlaceIdYAtribucion() throws Exception {
        String json = "{\"places\":[{\"placeId\":\"killi-killi\",\"photos\":["
                + "{\"url\":\"https://example.com/a.jpg\",\"publicId\":\"p1\","
                + "\"author\":\"Ana\",\"license\":\"CC BY-SA 4.0\","
                + "\"sourceUrl\":\"https://commons.wikimedia.org/a\"}]}]}";
        List<TourismPhoto> photos = OfficialPhotoJsonCodec.parse(json);
        assertEquals(1, photos.size());
        TourismPhoto photo = photos.get(0);
        assertTrue(photo.isOfficial());
        assertEquals("killi-killi", photo.getPlaceId());
        assertEquals("https://example.com/a.jpg", photo.getUrl());
        assertEquals("p1", photo.getPublicId());
        assertEquals("Ana", photo.getAuthor());
        assertEquals("CC BY-SA 4.0", photo.getLicense());
        assertEquals("https://commons.wikimedia.org/a", photo.getSourceUrl());
    }

    @Test
    public void ignoraEntradasSinUrl() throws Exception {
        String json = "{\"places\":[{\"placeId\":\"x\",\"photos\":["
                + "{\"url\":\"\"},{\"author\":\"Ana\"}]}]}";
        assertEquals(0, OfficialPhotoJsonCodec.parse(json).size());
    }

    @Test
    public void catalogoVacio() throws Exception {
        assertEquals(0, OfficialPhotoJsonCodec.parse("").size());
        assertEquals(0, OfficialPhotoJsonCodec.parse("{\"places\":[]}").size());
    }
}
