package com.atajo.app.data.cloudinary;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class MultipartBodyBuilderTest {

    @Test
    public void incluyeCamposYArchivo() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("upload_preset", "atajo_unsigned");
        fields.put("folder", "atajo/turismo/killi-killi/comunidad");

        byte[] body = MultipartBodyBuilder.build("BOUNDARY", fields,
                "file", "photo.jpg", "image/jpeg", new byte[]{1, 2, 3});
        String text = new String(body, StandardCharsets.ISO_8859_1);

        assertTrue(text.contains("--BOUNDARY"));
        assertTrue(text.contains("name=\"upload_preset\""));
        assertTrue(text.contains("atajo_unsigned"));
        assertTrue(text.contains("name=\"folder\""));
        assertTrue(text.contains("atajo/turismo/killi-killi/comunidad"));
        assertTrue(text.contains("name=\"file\"; filename=\"photo.jpg\""));
        assertTrue(text.contains("Content-Type: image/jpeg"));
        assertTrue(text.endsWith("--BOUNDARY--\r\n"));
    }

    @Test
    public void limpiaComillasEnNombres() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("a\"b", "valor");
        byte[] body = MultipartBodyBuilder.build("B", fields,
                "file", "f\"oto.jpg", "image/jpeg", new byte[0]);
        String text = new String(body, StandardCharsets.ISO_8859_1);
        assertEquals(-1, text.indexOf("name=\"a\"b\""));
        assertTrue(text.contains("name=\"ab\""));
        assertTrue(text.contains("filename=\"foto.jpg\""));
    }
}
