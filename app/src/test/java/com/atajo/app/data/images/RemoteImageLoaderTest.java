package com.atajo.app.data.images;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class RemoteImageLoaderTest {

    @Test
    public void cacheKeyEsDeterminista() {
        String a = RemoteImageLoader.cacheKey("https://example.com/a.jpg");
        String b = RemoteImageLoader.cacheKey("https://example.com/a.jpg");
        assertEquals(a, b);
        assertEquals(40, a.length());
    }

    @Test
    public void cacheKeyDistingueUrls() {
        assertNotEquals(
                RemoteImageLoader.cacheKey("https://example.com/a.jpg"),
                RemoteImageLoader.cacheKey("https://example.com/b.jpg"));
    }
}
