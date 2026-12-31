package org.avdrobotov.craftdesk.data.model;

import java.math.BigDecimal;

/**
 * Материал.
 */
public record Material(
    int id,
    String sku,
    String name,
    String unit,
    BigDecimal price,
    double qty
) {
    public Material {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("Артикул материала не может быть пустым");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название материала не может быть пустым");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Цена должна быть больше нуля");
        }
        if (qty < 0) {
            throw new IllegalArgumentException("Количество не может быть отрицательным");
        }
    }
}
