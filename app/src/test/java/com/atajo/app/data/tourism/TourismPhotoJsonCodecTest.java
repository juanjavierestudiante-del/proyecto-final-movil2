package com.atajo.app.data.tourism;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.models.TourismPhoto;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class TourismPhotoJsonCodecTest {

    @Test
    public void idaYVueltaDeComunidad() throws Exception {
        TourismPhoto photo = TourismPhoto.community("id-1", "killi-killi", "user-1",
                "https://res.cloudinary.com/demo/image/upload/a.jpg",
                "atajo/turismo/killi-killi/comunidad/a", 1234L);
        String json = TourismPhotoJsonCodec.encode(Collections.singletonList(photo));
        List<TourismPhoto> decoded = TourismPhotoJsonCodec.decode(json);

        assertEquals(1, decoded.size());
        TourismPhoto result = decoded.get(0);
        assertEquals("id-1", result.getId());
        assertEquals("killi-killi", result.getPlaceId());
        assertEquals("user-1", result.getUserId());
        assertEquals("https://res.cloudinary.com/demo/image/upload/a.jpg", result.getUrl());
        assertEquals("atajo/turismo/killi-killi/comunidad/a", result.getPublicId());
        assertEquals(1234L, result.getCreatedAt());
        assertFalse(result.isOfficial());
    }

    @Test
    public void catalogoVacio() throws Exception {
        String json = TourismPhotoJsonCodec.encode(Collections.emptyList());
        assertTrue(json.contains("photos"));
        assertEquals(0, TourismPhotoJsonCodec.decode(json).size());
        assertEquals(0, TourismPhotoJsonCodec.decode("").size());
    }

    @Test
    public void urlNulaSeConservaComoNula() throws Exception {
        TourismPhoto photo = new TourismPhoto("id", "place", "user", null, null,
                1L, com.atajo.app.models.TourismPhotoType.COMUNIDAD, "", "", "");
        List<TourismPhoto> decoded = TourismPhotoJsonCodec.decode(
                TourismPhotoJsonCodec.encode(Collections.singletonList(photo)));
        assertNull(decoded.get(0).getUrl());
        assertNull(decoded.get(0).getPublicId());
    }

    @Test
    public void ignoraIlustracionLocalAntiguaSinPerderComunidad() throws Exception {
        String json = "{\"photos\":["
                + "{\"id\":\"place-local-official\",\"placeId\":\"place\","
                + "\"userId\":\"\",\"url\":null,\"publicId\":null,"
                + "\"createdAt\":0,\"type\":\"OFICIAL\",\"author\":\"Atajo\","
                + "\"license\":\"Ilustracion local\",\"sourceUrl\":\"\"},"
                + "{\"id\":\"c1\",\"placeId\":\"place\",\"userId\":\"u1\","
                + "\"url\":\"https://example.com/c1.jpg\",\"publicId\":\"p1\","
                + "\"createdAt\":100,\"type\":\"COMUNIDAD\",\"author\":\"\","
                + "\"license\":\"\",\"sourceUrl\":\"\"}"
                + "]}";
        List<TourismPhoto> decoded = TourismPhotoJsonCodec.decode(json);
        assertEquals(1, decoded.size());
        assertEquals("c1", decoded.get(0).getId());
    }
}
