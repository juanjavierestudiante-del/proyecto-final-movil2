package com.atajo.app.data.cloudinary;

import static org.junit.Assert.assertEquals;

import org.json.JSONException;
import org.junit.Test;

public class CloudinaryResponseTest {

    @Test
    public void parseaRespuestaValida() throws Exception {
        String json = "{\"secure_url\":\"https://res.cloudinary.com/demo/a.jpg\","
                + "\"public_id\":\"atajo/turismo/a\",\"width\":1600,\"height\":1200}";
        CloudinaryResponse response = CloudinaryResponse.parse(json);
        assertEquals("https://res.cloudinary.com/demo/a.jpg", response.getSecureUrl());
        assertEquals("atajo/turismo/a", response.getPublicId());
        assertEquals(1600, response.getWidth());
        assertEquals(1200, response.getHeight());
    }

    @Test(expected = JSONException.class)
    public void rechazaRespuestaSinSecureUrl() throws Exception {
        CloudinaryResponse.parse("{\"public_id\":\"x\"}");
    }
}
