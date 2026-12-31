package org.avdrobotov.craftdesk.logic.stage;

/**
 * Машина состояний для стадий заказа.
 */
public final class StageStatusMachine {

    public static final String STATUS_WAITING = "WAITING";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DONE = "DONE";

    private StageStatusMachine() {}

    /**
     * Проверить, можно ли перевести стадию в новый статус.
     */
    public static boolean canTransition(String currentStatus, String targetStatus) {
        if (currentStatus == null || currentStatus.isBlank()) {
            return false;
        }
        if (targetStatus == null || targetStatus.isBlank()) {
            return false;
        }

        return switch (targetStatus) {
            case STATUS_ACTIVE -> STATUS_WAITING.equals(currentStatus);
            case STATUS_DONE -> STATUS_ACTIVE.equals(currentStatus);
            default -> false;
        };
    }

    /**
     * Получить допустимые переходы из текущего статуса.
     */
    public static String[] getAvailableTransitions(String currentStatus) {
        if (currentStatus == null || currentStatus.isBlank()) {
            return new String[0];
        }

        return switch (currentStatus) {
            case STATUS_WAITING -> new String[]{STATUS_ACTIVE};
            case STATUS_ACTIVE -> new String[]{STATUS_DONE};
            case STATUS_DONE -> new String[0];
            default -> new String[0];
        };
    }

    /**
     * Получить статус начала стадии.
     */
    public static String start() {
        return STATUS_ACTIVE;
    }

    /**
     * Получить статус завершения стадии.
     */
    public static String complete() {
        return STATUS_DONE;
    }
}
