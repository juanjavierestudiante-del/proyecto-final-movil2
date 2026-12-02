package com.atajo.app.data.user;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UserInitialsTest {

    @Test
    public void obtieneHastaDosIniciales() {
        assertEquals("AP", UserInitials.of("Ana Pérez"));
        assertEquals("A", UserInitials.of("Ana"));
        assertEquals("AM", UserInitials.of("ana maría lópez"));
        assertEquals("J", UserInitials.of("  Juan  "));
    }

    @Test
    public void nombreVacioDevuelveInterrogacion() {
        assertEquals("?", UserInitials.of(""));
        assertEquals("?", UserInitials.of("   "));
        assertEquals("?", UserInitials.of(null));
    }
}
