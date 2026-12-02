package com.atajo.app.data.tourism;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.atajo.app.models.TourismPhoto;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TourismPhotoRepositoryTest {

    private TourismPhotoRepository repository(InMemoryStore store) {
        TourismPhoto official = TourismPhoto.official("off-1", "place-a",
                "https://example.com/a.jpg", "p1", "Ana", "CC BY-SA 4.0",
                "https://commons.wikimedia.org/a");
        return new TourismPhotoRepository(store, Collections.singletonList(official));
    }

    @Test
    public void combinaOficialYComunidad() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        repository.add(TourismPhoto.community("c1", "place-a", "u1",
                "https://example.com/c1.jpg", "pc1", 100L));

        List<TourismPhoto> photos = repository.getByPlace("place-a");
        assertEquals(2, photos.size());
        assertTrue(photos.get(0).isOfficial());
        assertFalse(photos.get(1).isOfficial());
        assertEquals("c1", photos.get(1).getId());
    }

    @Test
    public void sinFotografiasNoCreaRegistrosFicticios() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        assertTrue(repository.getByPlace("place-sin-oficial").isEmpty());
    }

    @Test
    public void persisteLasAportaciones() {
        InMemoryStore store = new InMemoryStore();
        TourismPhotoRepository first = repository(store);
        first.add(TourismPhoto.community("c1", "place-a", "u1",
                "https://example.com/c1.jpg", "pc1", 100L));

        TourismPhotoRepository reopened = repository(store);
        List<TourismPhoto> photos = reopened.getByPlace("place-a");
        assertEquals(2, photos.size());
        assertNotNull(photos.get(1));
        assertEquals("c1", photos.get(1).getId());
    }

    @Test
    public void consultaPorUsuarioYOrdenaPorFecha() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        repository.add(TourismPhoto.community("old", "place-a", "u1", "u", "p", 100L));
        repository.add(TourismPhoto.community("new", "place-b", "u1", "u", "p", 200L));
        repository.add(TourismPhoto.community("other", "place-a", "u2", "u", "p", 300L));

        List<TourismPhoto> photos = repository.getByUser("u1");
        assertEquals(2, photos.size());
        assertEquals("new", photos.get(0).getId());
        assertEquals("old", photos.get(1).getId());
    }

    @Test
    public void comunidadSeOrdenaDeMasRecienteAMasAntigua() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        repository.add(TourismPhoto.community("old", "place-a", "u1", "u", "p", 100L));
        repository.add(TourismPhoto.community("new", "place-a", "u1", "u", "p", 200L));

        List<TourismPhoto> photos = repository.getByPlace("place-a");
        assertEquals("new", photos.get(1).getId());
        assertEquals("old", photos.get(2).getId());
    }

    @Test
    public void variosUsuariosNoSeMezclan() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        repository.add(TourismPhoto.community("a", "place-a", "u1", "u", "p", 1L));
        repository.add(TourismPhoto.community("b", "place-a", "u2", "u", "p", 2L));

        assertEquals(1, repository.getByUser("u1").size());
        assertEquals(1, repository.getByUser("u2").size());
        assertEquals(2, repository.getCommunityPhotos().size());
    }

    @Test
    public void portadaUsaOficialAunqueHayaComunidad() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        repository.add(TourismPhoto.community("old", "place-a", "u1", "u", "p", 100L));
        repository.add(TourismPhoto.community("new", "place-a", "u1", "u", "p", 200L));

        TourismPhoto cover = repository.getCoverPhoto("place-a");
        assertNotNull(cover);
        assertEquals("off-1", cover.getId());
        assertTrue(cover.isOfficial());
    }

    @Test
    public void portadaUsaComunidadSiNoHayOficial() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        repository.add(TourismPhoto.community("old", "place-b", "u1", "u", "p", 100L));
        repository.add(TourismPhoto.community("new", "place-b", "u1", "u", "p", 200L));

        TourismPhoto cover = repository.getCoverPhoto("place-b");
        assertNotNull(cover);
        assertEquals("new", cover.getId());
        assertFalse(cover.isOfficial());
    }

    @Test
    public void portadaUsaOficialSiNoHayComunidad() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        TourismPhoto cover = repository.getCoverPhoto("place-a");
        assertNotNull(cover);
        assertEquals("off-1", cover.getId());
        assertTrue(cover.isOfficial());
    }

    @Test
    public void portadaNulaSinFotos() {
        TourismPhotoRepository repository = repository(new InMemoryStore());
        assertNull(repository.getCoverPhoto("place-sin-fotos"));
    }
}
