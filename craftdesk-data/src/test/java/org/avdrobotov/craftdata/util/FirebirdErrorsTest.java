package org.avdrobotov.craftdesk.data.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для утилиты кодов ошибок Firebird.
 */
class FirebirdErrorsTest {

    @Test
    void deadlock_isRetryable() {
        assertTrue(FirebirdErrors.isRetryable(FirebirdErrors.ERR_DEADLOCK));
    }

    @Test
    void lockConflict_isRetryable() {
        assertTrue(FirebirdErrors.isRetryable(FirebirdErrors.ERR_LOCK_CONFLICT));
    }

    @Test
    void lockTimeout_isNotRetryable() {
        assertFalse(FirebirdErrors.isRetryable(FirebirdErrors.ERR_LOCK_TIMEOUT));
    }

    @Test
    void constraintViolation_isNotRetryable() {
        assertFalse(FirebirdErrors.isRetryable(FirebirdErrors.ERR_CONSTRAINT_VIOLATION));
    }

    @Test
    void unknownError_isNotRetryable() {
        assertFalse(FirebirdErrors.isRetryable(999999));
    }

    @Test
    void deadlock_category() {
        assertEquals(FirebirdErrors.ErrorCategory.CONCURRENCY,
            FirebirdErrors.getCategory(FirebirdErrors.ERR_DEADLOCK));
    }

    @Test
    void lockConflict_category() {
        assertEquals(FirebirdErrors.ErrorCategory.CONCURRENCY,
            FirebirdErrors.getCategory(FirebirdErrors.ERR_LOCK_CONFLICT));
    }

    @Test
    void lockTimeout_category() {
        assertEquals(FirebirdErrors.ErrorCategory.TIMEOUT,
            FirebirdErrors.getCategory(FirebirdErrors.ERR_LOCK_TIMEOUT));
    }

    @Test
    void constraintViolation_category() {
        assertEquals(FirebirdErrors.ErrorCategory.CONSTRAINT,
            FirebirdErrors.getCategory(FirebirdErrors.ERR_CONSTRAINT_VIOLATION));
    }

    @Test
    void divisionByZero_category() {
        assertEquals(FirebirdErrors.ErrorCategory.DATA,
            FirebirdErrors.getCategory(FirebirdErrors.ERR_DIVISION_BY_ZERO));
    }

    @Test
    void unknownError_category() {
        assertEquals(FirebirdErrors.ErrorCategory.UNKNOWN,
            FirebirdErrors.getCategory(999999));
    }

    @Test
    void deadlock_humanMessage() {
        String msg = FirebirdErrors.getHumanMessage(FirebirdErrors.ERR_DEADLOCK, "Default");
        assertEquals("Конфликт блокировок: другой пользователь изменил данные. Попробуйте снова.", msg);
    }

    @Test
    void lockConflict_humanMessage() {
        String msg = FirebirdErrors.getHumanMessage(FirebirdErrors.ERR_LOCK_CONFLICT, "Default");
        assertEquals("Запись уже заблокирована. Попробуйте снова.", msg);
    }

    @Test
    void lockTimeout_humanMessage() {
        String msg = FirebirdErrors.getHumanMessage(FirebirdErrors.ERR_LOCK_TIMEOUT, "Default");
        assertEquals("Превышено время ожидания блокировки.", msg);
    }

    @Test
    void constraintViolation_humanMessage() {
        String msg = FirebirdErrors.getHumanMessage(FirebirdErrors.ERR_CONSTRAINT_VIOLATION, "Default");
        assertEquals("Нарушение целостности данных.", msg);
    }

    @Test
    void divisionByZero_humanMessage() {
        String msg = FirebirdErrors.getHumanMessage(FirebirdErrors.ERR_DIVISION_BY_ZERO, "Default");
        assertEquals("Ошибка: деление на ноль.", msg);
    }

    @Test
    void unknownError_humanMessage_returnsDefault() {
        String msg = FirebirdErrors.getHumanMessage(999999, "Default message");
        assertEquals("Default message", msg);
    }
}
