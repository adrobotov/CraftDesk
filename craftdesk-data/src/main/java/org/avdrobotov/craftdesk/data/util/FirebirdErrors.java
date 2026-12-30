package org.avdrobotov.craftdesk.data.util;

import java.sql.SQLException;

/**
 * Распознавание кодов ошибок Firebird.
 */
public final class FirebirdErrors {

    // Основные коды ошибок Firebird (isc_*)
    public static final int ERR_LOCK_TIMEOUT = 335544361;
    public static final int ERR_DEADLOCK = 335544511;
    public static final int ERR_LOCK_CONFLICT = 335544345;
    public static final int ERR_NO_RANDOM_ROWS = 335544639;
    public static final int ERR_CONSTRAINT_VIOLATION = 335544726;
    public static final int ERR_DIVISION_BY_ZERO = 335544457;
    public static final int ERR_NET_ERR_WRITE = 335544357;
    public static final int ERR_NET_ERR_READ = 335544358;
    public static final int ERR_REMOTE_PROTOCOL_VIOLATION = 335544533;

    private FirebirdErrors() {}

    /**
     * Определить тип ошибки по коду.
     */
    public static ErrorCategory getCategory(int errorCode) {
        return switch (errorCode) {
            case ERR_DEADLOCK, ERR_LOCK_CONFLICT -> ErrorCategory.CONCURRENCY;
            case ERR_LOCK_TIMEOUT -> ErrorCategory.TIMEOUT;
            case ERR_CONSTRAINT_VIOLATION -> ErrorCategory.CONSTRAINT;
            case ERR_DIVISION_BY_ZERO -> ErrorCategory.DATA;
            default -> ErrorCategory.UNKNOWN;
        };
    }

    /**
     * Проверить, является ли ошибка повторной.
     */
    public static boolean isRetryable(int errorCode) {
        return errorCode == ERR_DEADLOCK || errorCode == ERR_LOCK_CONFLICT;
    }

    /**
     * Получить человекочитаемое сообщение об ошибке.
     */
    public static String getHumanMessage(int errorCode, String defaultMsg) {
        return switch (errorCode) {
            case ERR_DEADLOCK -> "Конфликт блокировок: другой пользователь изменил данные. Попробуйте снова.";
            case ERR_LOCK_CONFLICT -> "Запись уже заблокирована. Попробуйте снова.";
            case ERR_LOCK_TIMEOUT -> "Превышено время ожидания блокировки.";
            case ERR_CONSTRAINT_VIOLATION -> "Нарушение целостности данных.";
            case ERR_DIVISION_BY_ZERO -> "Ошибка: деление на ноль.";
            default -> defaultMsg;
        };
    }

    public enum ErrorCategory {
        CONCURRENCY, TIMEOUT, CONSTRAINT, DATA, UNKNOWN
    }
}
