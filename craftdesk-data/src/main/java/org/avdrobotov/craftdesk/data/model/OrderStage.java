package org.avdrobotov.craftdesk.data.model;

import java.time.LocalDateTime;

/**
 * Стадия заказа.
 */
public record OrderStage(
    int id,
    int orderId,
    String name,
    int position,
    String status,
    LocalDateTime startedAt,
    LocalDateTime finishedAt
) {
    public OrderStage {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название стадии не может быть пустым");
        }
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Статус стадии не может быть пустым");
        }
    }
}
