package org.avdrobotov.craftdesk.data.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для модели Client.
 */
class ClientTest {

    @Test
    void validClient_isCreated() {
        Client c = new Client(1, "Иванов Иван", "+79991234567", "ivan@example.com", "Заметка", LocalDateTime.now());
        assertEquals("Иванов Иван", c.name());
        assertEquals("+79991234567", c.phone());
        assertEquals("ivan@example.com", c.email());
    }

    @Test
    void blankName_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Client(1, "", "+79991234567", "ivan@example.com", "Заметка", null));
    }

    @Test
    void nullName_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Client(1, null, "+79991234567", "ivan@example.com", "Заметка", null));
    }

    @Test
    void nullPhone_isValid() {
        Client c = new Client(1, "Иванов Иван", null, "ivan@example.com", "Заметка", null);
        assertNull(c.phone());
    }

    @Test
    void nullEmail_isValid() {
        Client c = new Client(1, "Иванов Иван", "+79991234567", null, "Заметка", null);
        assertNull(c.email());
    }

    @Test
    void nullNote_isValid() {
        Client c = new Client(1, "Иванов Иван", "+79991234567", "ivan@example.com", null, null);
        assertNull(c.note());
    }

    @Test
    void nullCreatedAt_isValid() {
        Client c = new Client(1, "Иванов Иван", "+79991234567", "ivan@example.com", "Заметка", null);
        assertNull(c.createdAt());
    }
}
