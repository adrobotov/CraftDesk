package org.avdrobotov.craftdesk.data.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для модели OrderStage.
 */
class OrderStageTest {

    @Test
    void validStage_isCreated() {
        LocalDateTime now = LocalDateTime.now();
        OrderStage s = new OrderStage(1, 10, "Дизайн", 1, "WAITING", now, null);
        assertEquals(10, s.orderId());
        assertEquals("Дизайн", s.name());
        assertEquals(1, s.position());
        assertEquals("WAITING", s.status());
    }

    @Test
    void blankName_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new OrderStage(1, 10, "", 1, "WAITING", null, null));
    }

    @Test
    void nullName_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new OrderStage(1, 10, null, 1, "WAITING", null, null));
    }

    @Test
    void blankStatus_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new OrderStage(1, 10, "Дизайн", 1, "", null, null));
    }

    @Test
    void nullStatus_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new OrderStage(1, 10, "Дизайн", 1, null, null, null));
    }

    @Test
    void nullTimestamps_areValid() {
        OrderStage s = new OrderStage(1, 10, "Дизайн", 1, "WAITING", null, null);
        assertNull(s.startedAt());
        assertNull(s.finishedAt());
    }

    @Test
    void allFields_set() {
        LocalDateTime started = LocalDateTime.now().minusDays(1);
        LocalDateTime finished = LocalDateTime.now();
        OrderStage s = new OrderStage(1, 10, "Дизайн", 1, "DONE", started, finished);
        assertEquals(started, s.startedAt());
        assertEquals(finished, s.finishedAt());
    }
}
