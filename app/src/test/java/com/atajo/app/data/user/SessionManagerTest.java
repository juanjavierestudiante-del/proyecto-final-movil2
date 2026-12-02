package com.atajo.app.data.user;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SessionManagerTest {

    private final InMemoryStore store = new InMemoryStore();
    private final SessionManager session = new SessionManager(store);

    @Test
    public void guardaYRecuperaLaSesion() {
        assertFalse(session.isLoggedIn());
        assertNull(session.getActiveUserId());

        session.setActiveUser("user-1");
        assertTrue(session.isLoggedIn());
        assertEquals("user-1", session.getActiveUserId());
    }

    @Test
    public void limpiaLaSesion() {
        session.setActiveUser("user-1");
        session.clear();
        assertFalse(session.isLoggedIn());
        assertNull(session.getActiveUserId());
    }

    @Test
    public void unIdVacioLimpiaLaSesion() {
        session.setActiveUser("user-1");
        session.setActiveUser("   ");
        assertFalse(session.isLoggedIn());
    }
}
