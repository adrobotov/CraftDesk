package org.avdrobotov.craftdesk.data.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Утилита для хеширования паролей (SHA-256 + salt).
 *
 * Формат соответствует схеме БД: PWD_SALT CHAR(32), PWD_HASH CHAR(64).
 * Значения хранятся в hex-виде: 16 байт salt -> 32 hex-символа,
 * 32 байта SHA-256 -> 64 hex-символа. Base64 не подходит: даёт 44 символа
 * и обрезается CHAR-колонками, из-за чего verify() всегда возвращал false.
 */
public final class Passwords {

    /** 16 байт salt -> ровно 32 hex-символа (PWD_SALT CHAR(32)). */
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Passwords() {}

    /**
     * Генерирует случайный salt в hex-виде (32 символа).
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    /**
     * Хеширует пароль с salt (SHA-256(salt + password)), hex-вид (64 символа).
     */
    public static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] combined = (salt + password).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(md.digest(combined));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Проверяет пароль. Сравнение в константном времени, чтобы не раскрывать хеш по времени ответа.
     */
    public static boolean verify(String salt, String password, String expectedHash) {
        if (salt == null || password == null || expectedHash == null) {
            return false;
        }
        byte[] actual = hash(salt, password).getBytes(StandardCharsets.UTF_8);
        byte[] expected = expectedHash.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(actual, expected);
    }
}
