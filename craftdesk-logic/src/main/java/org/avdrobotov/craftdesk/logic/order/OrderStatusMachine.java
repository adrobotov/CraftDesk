package org.avdrobotov.craftdesk.logic.order;

/**
 * Машина состояний для заказов.
 * Определяет допустимые переходы между статусами.
 */
public final class OrderStatusMachine {

    public static final String STATUS_NEW = "NEW";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_READY = "READY";
    public static final String STATUS_DONE = "DONE";
    public static final String STATUS_CANCELLED = "CANCELLED";

    private OrderStatusMachine() {}

    /**
     * Проверить, можно ли перевести заказ в новый статус.
     */
    public static boolean canTransition(String currentStatus, String targetStatus) {
        if (currentStatus == null || currentStatus.isBlank()) {
            return false;
        }
        if (targetStatus == null || targetStatus.isBlank()) {
            return false;
        }

        return switch (targetStatus) {
            case STATUS_IN_PROGRESS -> STATUS_NEW.equals(currentStatus);
            case STATUS_READY -> STATUS_IN_PROGRESS.equals(currentStatus);
            case STATUS_DONE -> STATUS_READY.equals(currentStatus);
            case STATUS_CANCELLED -> true; // можно отменить любой статус
            default -> false;
        };
    }

    /**
     * Получить описание допустимых переходов из текущего статуса.
     */
    public static String[] getAvailableTransitions(String currentStatus) {
        if (currentStatus == null || currentStatus.isBlank()) {
            return new String[0];
        }

        return switch (currentStatus) {
            case STATUS_NEW -> new String[]{STATUS_IN_PROGRESS, STATUS_CANCELLED};
            case STATUS_IN_PROGRESS -> new String[]{STATUS_READY, STATUS_CANCELLED};
            case STATUS_READY -> new String[]{STATUS_DONE, STATUS_CANCELLED};
            case STATUS_DONE -> new String[0];
            case STATUS_CANCELLED -> new String[0];
            default -> new String[]{STATUS_CANCELLED};
        };
    }

    /**
     * Получить следующее состояние после отмены.
     */
    public static String cancel() {
        return STATUS_CANCELLED;
    }

    /**
     * Получить статус начала работы.
     */
    public static String startWork() {
        return STATUS_IN_PROGRESS;
    }

    /**
     * Получить статус готовности.
     */
    public static String markReady() {
        return STATUS_READY;
    }

    /**
     * Получить статус выполнения.
     */
    public static String markDone() {
        return STATUS_DONE;
    }
}
