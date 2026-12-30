package org.avdrobotov.craftdesk.data.auth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для утилиты хеширования паролей.
 */
class PasswordsTest {

    @Test
    void generateSalt_returns32HexChars() {
        String salt = Passwords.generateSalt();
        assertNotNull(salt);
        assertEquals(32, salt.length());
        assertTrue(salt.matches("[0-9a-f]{32}"), "Salt должен быть 32 hex-символами");
    }

    @Test
    void generateSalt_producesDifferentValues() {
        String salt1 = Passwords.generateSalt();
        String salt2 = Passwords.generateSalt();
        assertNotEquals(salt1, salt2, "Генератор должен создавать разные соли");
    }

    @Test
    void hash_produces64HexChars() {
        String salt = "00000000000000000000000000000001";
        String hash = Passwords.hash(salt, "test");
        assertNotNull(hash);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"), "Хеш должен быть 64 hex-символами");
    }

    @Test
    void hash_deterministic() {
        String salt = "00000000000000000000000000000001";
        String hash1 = Passwords.hash(salt, "password");
        String hash2 = Passwords.hash(salt, "password");
        assertEquals(hash1, hash2, "Один и тот же salt+password должен давать одинаковый хеш");
    }

    @Test
    void hash_differentPasswordsDifferentHashes() {
        String salt = "00000000000000000000000000000001";
        String hash1 = Passwords.hash(salt, "password1");
        String hash2 = Passwords.hash(salt, "password2");
        assertNotEquals(hash1, hash2, "Разные пароли должны давать разные хеши");
    }

    @Test
    void verify_correctPassword() {
        String salt = Passwords.generateSalt();
        String password = "mySecurePassword123";
        String hash = Passwords.hash(salt, password);
        assertTrue(Passwords.verify(salt, password, hash));
    }

    @Test
    void verify_incorrectPassword() {
        String salt = Passwords.generateSalt();
        String correctHash = Passwords.hash(salt, "correctPassword");
        assertFalse(Passwords.verify(salt, "wrongPassword", correctHash));
    }

    @Test
    void verify_nullInputs() {
        assertFalse(Passwords.verify(null, "pass", "hash"));
        assertFalse(Passwords.verify("salt", null, "hash"));
        assertFalse(Passwords.verify("salt", "pass", null));
    }

    @Test
    void verify_constantTimeComparison() {
        // Тестируем, что compare не бросает исключений и работает корректно
        String salt = Passwords.generateSalt();
        String hash = Passwords.hash(salt, "test");
        // Even with wrong hash, should return false without exception
        assertFalse(Passwords.verify(salt, "test", "0000000000000000000000000000000000000000000000000000000000000000"));
    }

    @Test
    void hash_matchesKnownValue() {
        // Тестируем известный хеш для admin123 с salt 00000000000000000000000000000001
        String salt = "00000000000000000000000000000001";
        String hash = Passwords.hash(salt, "admin123");
        assertEquals("630f3057a1cd66775e234964a063b58d5f6227e1239f5dddeb29ba410d100a90", hash);
    }
}
