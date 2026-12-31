package org.avdrobotov.craftdesk.data.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для модели Material.
 */
class MaterialTest {

    @Test
    void validMaterial_isCreated() {
        Material m = new Material(1, "SKU-001", "Краска", "л", new BigDecimal("500.00"), 10.0);
        assertEquals("SKU-001", m.sku());
        assertEquals("Краска", m.name());
        assertEquals("л", m.unit());
        assertEquals(10.0, m.qty());
    }

    @Test
    void blankSku_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, "", "Краска", "л", new BigDecimal("500.00"), 10.0));
    }

    @Test
    void nullSku_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, null, "Краска", "л", new BigDecimal("500.00"), 10.0));
    }

    @Test
    void blankName_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, "SKU-001", "", "л", new BigDecimal("500.00"), 10.0));
    }

    @Test
    void nullName_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, "SKU-001", null, "л", new BigDecimal("500.00"), 10.0));
    }

    @Test
    void zeroPrice_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, "SKU-001", "Краска", "л", BigDecimal.ZERO, 10.0));
    }

    @Test
    void negativePrice_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, "SKU-001", "Краска", "л", new BigDecimal("-100"), 10.0));
    }

    @Test
    void nullPrice_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, "SKU-001", "Краска", "л", null, 10.0));
    }

    @Test
    void negativeQty_throws() {
        assertThrows(IllegalArgumentException.class,
            () -> new Material(1, "SKU-001", "Краска", "л", new BigDecimal("500.00"), -1.0));
    }

    @Test
    void zeroQty_isValid() {
        Material m = new Material(1, "SKU-001", "Краска", "л", new BigDecimal("500.00"), 0.0);
        assertEquals(0.0, m.qty());
    }

    @Test
    void nullUnit_isValid() {
        Material m = new Material(1, "SKU-001", "Краска", null, new BigDecimal("500.00"), 10.0);
        assertNull(m.unit());
    }
}
