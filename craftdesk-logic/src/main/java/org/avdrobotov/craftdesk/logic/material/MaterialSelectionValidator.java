package org.avdrobotov.craftdesk.logic.material;

import org.avdrobotov.craftdesk.data.model.Material;

import java.math.BigDecimal;
import java.util.List;

/**
 * Валидатор выбора материалов.
 */
public final class MaterialSelectionValidator {

    /**
     * Конструктор для предотвращения наследования.
     */
    public MaterialSelectionValidator() {}

    /**
     * Результат валидации.
     */
    public record ValidationResult(boolean valid, String errorMessage) {}

    /**
     * Выбранный материал с количеством.
     */
    public record SelectedMaterial(Material material, BigDecimal quantity) {}

    /**
     * Валидировать количество для выбранного материала.
     */
    public ValidationResult validateQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return new ValidationResult(false, "Количество должно быть больше нуля");
        }
        return new ValidationResult(true, null);
    }

    /**
     * Валидировать, что количество не превышает доступный остаток.
     */
    public ValidationResult validateStock(SelectedMaterial selection) {
        if (selection == null || selection.material() == null) {
            return new ValidationResult(false, "Материал не выбран");
        }
        if (selection.quantity() == null) {
            return new ValidationResult(false, "Укажите количество");
        }

        BigDecimal available = BigDecimal.valueOf(selection.material().qty());
        if (selection.quantity().compareTo(available) > 0) {
            return new ValidationResult(false,
                "Недостаточно материала. Доступно: " + available.toPlainString() + " " + selection.material().unit());
        }
        return new ValidationResult(true, null);
    }

    /**
     * Валидировать списание: количество не превышает доступный остаток.
     */
    public ValidationResult validateWriteOff(BigDecimal availableQty, BigDecimal requestedQty) {
        if (requestedQty == null || requestedQty.compareTo(BigDecimal.ZERO) <= 0) {
            return new ValidationResult(false, "Количество должно быть больше нуля");
        }
        if (requestedQty.compareTo(availableQty) > 0) {
            return new ValidationResult(false,
                "Недостаточно материала. Доступно: " + availableQty.toPlainString());
        }
        return new ValidationResult(true, null);
    }

    /**
     * Валидировать список выбранных материалов.
     */
    public ValidationResult validateSelections(List<SelectedMaterial> selections) {
        if (selections == null || selections.isEmpty()) {
            return new ValidationResult(false, "Добавьте хотя бы один материал");
        }

        for (SelectedMaterial selection : selections) {
            ValidationResult result = validateStock(selection);
            if (!result.valid()) {
                return result;
            }
        }
        return new ValidationResult(true, null);
    }

    /**
     * Проверить, есть ли у материала положительный остаток.
     */
    public static boolean hasPositiveStock(Material material) {
        return material != null && material.qty() > 0;
    }

    /**
     * Отфильтровать материалы с положительным остатком.
     */
    public static List<Material> filterAvailable(List<Material> materials) {
        if (materials == null) {
            return List.of();
        }
        return materials.stream()
                .filter(MaterialSelectionValidator::hasPositiveStock)
                .toList();
    }

    /**
     * Рассчитать итоговую сумму для списка материалов.
     */
    public static BigDecimal calculateTotal(List<SelectedMaterial> selections) {
        if (selections == null || selections.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return selections.stream()
                .map(s -> s.material().price().multiply(s.quantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
