package com.atajo.app.data.cloudinary;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CloudinaryConfigTest {

    @Test
    public void configuracionValida() {
        CloudinaryConfig config = new CloudinaryConfig("dslh6rwix", "atajo_unsigned");
        assertTrue(config.isConfigured());
        assertEquals("https://api.cloudinary.com/v1_1/dslh6rwix/image/upload",
                config.uploadUrl());
    }

    @Test
    public void configuracionVaciaNoEsValida() {
        assertFalse(new CloudinaryConfig("", "atajo_unsigned").isConfigured());
        assertFalse(new CloudinaryConfig("dslh6rwix", "").isConfigured());
        assertFalse(new CloudinaryConfig(null, null).isConfigured());
    }

    @Test
    public void placeholdersNoSonValidos() {
        assertFalse(new CloudinaryConfig("REPLACE_ME", "atajo_unsigned").isConfigured());
        assertFalse(new CloudinaryConfig("dslh6rwix", "CHANGE_ME").isConfigured());
        assertFalse(new CloudinaryConfig("dslh6rwix", "YOUR_PRESET").isConfigured());
    }
}
