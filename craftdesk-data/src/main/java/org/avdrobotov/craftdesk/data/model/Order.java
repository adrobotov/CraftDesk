package org.avdrobotov.craftdesk.data.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Заказ.
 */
public record Order(
    int id,
    int orderNo,
    int clientId,
    String clientName,
    Integer managerId,
    String managerName,
    String status,
    LocalDate deadline,
    BigDecimal total,
    String note,
    LocalDateTime createdAt
) {
    public Order {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Статус заказа не может быть пустым");
        }
    }
}
