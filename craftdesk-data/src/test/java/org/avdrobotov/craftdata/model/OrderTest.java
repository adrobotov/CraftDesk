package org.avdrobotov.craftdesk.data.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для модели Order.
 */
class OrderTest {

    @Test
    void createOrder_validData() {
        Order order = new Order(1, 1001, 1, "Иванов", 2, "Петров",
            "NEW", java.time.LocalDate.now(), java.math.BigDecimal.valueOf(1000),
            "Тестовый заказ", java.time.LocalDateTime.now());

        assertEquals(1, order.id());
        assertEquals(1001, order.orderNo());
        assertEquals(1, order.clientId());
        assertEquals("Иванов", order.clientName());
        assertEquals(2, order.managerId());
        assertEquals("Петров", order.managerName());
        assertEquals("NEW", order.status());
        assertNotNull(order.deadline());
        assertEquals(1000, order.total().longValue());
        assertEquals("Тестовый заказ", order.note());
        assertNotNull(order.createdAt());
    }

    @Test
    void createOrder_statusNotBlank() {
        assertThrows(IllegalArgumentException.class, () ->
            new Order(1, 1001, 1, "Иванов", 2, "Петров",
                null, java.time.LocalDate.now(), java.math.BigDecimal.ZERO,
                null, java.time.LocalDateTime.now())
        );
    }

    @Test
    void createOrder_emptyStatus() {
        assertThrows(IllegalArgumentException.class, () ->
            new Order(1, 1001, 1, "Иванов", 2, "Петров",
                "", java.time.LocalDate.now(), java.math.BigDecimal.ZERO,
                null, java.time.LocalDateTime.now())
        );
    }

    @Test
    void createOrder_nullDeadline() {
        // deadline может быть null
        Order order = new Order(1, 1001, 1, "Иванов", 2, "Петров",
            "NEW", null, java.math.BigDecimal.ZERO,
            null, java.time.LocalDateTime.now());
        assertNull(order.deadline());
    }

    @Test
    void createOrder_nullStatus_throws() {
        // status не может быть null — validation бросает IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () ->
            new Order(1, 1001, 1, "Иванов", 2, "Петров",
                null, java.time.LocalDate.now(), java.math.BigDecimal.ZERO,
                null, java.time.LocalDateTime.now())
        );
    }

    @Test
    void createOrder_nullCreatedAt() {
        // createdAt может быть null
        Order order = new Order(1, 1001, 1, "Иванов", 2, "Petrov",
            "NEW", java.time.LocalDate.now(), java.math.BigDecimal.ZERO,
            "Note", null);
        assertNull(order.createdAt());
    }

    @Test
    void createOrder_zeroTotal() {
        Order order = new Order(1, 1001, 1, "Иванов", 2, "Петров",
            "NEW", java.time.LocalDate.now(), java.math.BigDecimal.ZERO,
            null, java.time.LocalDateTime.now());
        assertEquals(0, order.total().longValue());
    }
}
