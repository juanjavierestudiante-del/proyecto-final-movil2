package com.atajo.app.data.cloudinary;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Construye un cuerpo multipart/form-data sin dependencias externas. */
public final class MultipartBodyBuilder {

    private MultipartBodyBuilder() {
    }

    public static byte[] build(String boundary, Map<String, String> fields,
                               String fileField, String fileName, String mimeType,
                               byte[] fileBytes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Map.Entry<String, String> field : fields.entrySet()) {
            write(out, "--" + boundary + "\r\n");
            write(out, "Content-Disposition: form-data; name=\""
                    + safe(field.getKey()) + "\"\r\n\r\n");
            write(out, field.getValue() != null ? field.getValue() : "");
            write(out, "\r\n");
        }
        write(out, "--" + boundary + "\r\n");
        write(out, "Content-Disposition: form-data; name=\"" + safe(fileField)
                + "\"; filename=\"" + safe(fileName) + "\"\r\n");
        write(out, "Content-Type: " + mimeType + "\r\n\r\n");
        if (fileBytes != null) {
            out.write(fileBytes, 0, fileBytes.length);
        }
        write(out, "\r\n--" + boundary + "--\r\n");
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.write(bytes, 0, bytes.length);
    }

    private static String safe(String value) {
        return value != null ? value.replace("\"", "") : "";
    }
}
