package com.atajo.app.data.cloudinary;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Map;

public class CloudinaryUploaderTest {

    @Test
    public void usaAssetFolderConElPlaceIdReal() {
        assertEquals("atajo/turismo/plaza-murillo/comunidad",
                CloudinaryUploader.communityAssetFolder("plaza-murillo"));
    }

    @Test
    public void losCamposUsanAssetFolderYNoFolder() {
        Map<String, String> fields = CloudinaryUploader.communityUploadFields(
                "atajo_unsigned", "killi-killi");

        assertEquals("atajo_unsigned", fields.get("upload_preset"));
        assertEquals("atajo/turismo/killi-killi/comunidad", fields.get("asset_folder"));
        assertFalse("No debe enviarse folder junto con asset_folder",
                fields.containsKey("folder"));
        assertTrue(fields.get("tags").contains("killi-killi"));
    }

    @Test
    public void rechazaPlaceIdLiteralVacioOConRuta() {
        assertThrows(IllegalArgumentException.class,
                () -> CloudinaryUploader.communityAssetFolder("<placeId>"));
        assertThrows(IllegalArgumentException.class,
                () -> CloudinaryUploader.communityAssetFolder(""));
        assertThrows(IllegalArgumentException.class,
                () -> CloudinaryUploader.communityAssetFolder("atajo/turismo"));
        assertThrows(IllegalArgumentException.class,
                () -> CloudinaryUploader.communityUploadFields("atajo_unsigned", " "));
    }
}
