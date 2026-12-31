package org.avdrobotov.craftdesk.data.service;

import org.avdrobotov.craftdesk.data.util.FirebirdErrors;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для StockService — retry logic и бизнес-исключения.
 */
class StockServiceTest {

    @Test
    void isRetryable_deadlock() {
        assertTrue(FirebirdErrors.isRetryable(FirebirdErrors.ERR_DEADLOCK));
    }

    @Test
    void isRetryable_lockConflict() {
        assertTrue(FirebirdErrors.isRetryable(FirebirdErrors.ERR_LOCK_CONFLICT));
    }

    @Test
    void isRetryable_notDeadlock() {
        assertFalse(FirebirdErrors.isRetryable(335544344)); // EX_NO_STOCK
    }

    @Test
    void isNotRetryable_nullErrorCode() {
        assertFalse(FirebirdErrors.isRetryable(-1));
    }

    @Test
    void businessException_hasMessage() {
        BusinessException ex = new BusinessException("Материала не хватает");
        assertEquals("Материала не хватает", ex.getMessage());
    }

    @Test
    void businessException_hasCause() {
        SQLException cause = new SQLException("DB error");
        BusinessException ex = new BusinessException("Ошибка", cause);
        assertEquals("Ошибка", ex.getMessage());
        assertEquals(cause, ex.getCause());
    }

    @Test
    void sleep_interrupted() throws InterruptedException {
        // Verify sleep throws InterruptedException when interrupted
        assertThrows(InterruptedException.class, () -> {
            Thread.currentThread().interrupt();
            Thread.sleep(1000);
        });
    }
}
