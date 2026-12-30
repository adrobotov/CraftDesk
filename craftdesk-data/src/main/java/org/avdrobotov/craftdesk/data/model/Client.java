package org.avdrobotov.craftdesk.data.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Клиент.
 */
public record Client(
    int id,
    String name,
    String phone,
    String email,
    String note,
    LocalDateTime createdAt
) {
    public Client {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя клиента не может быть пустым");
        }
    }
}
