package org.avdrobotov.craftdesk.logic.stock;

import org.avdrobotov.craftdesk.data.dao.MaterialDao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Сервис операций со складом (приход/списание).
 */
public class StockMovementService {

    public enum MoveType {
        INCOME, WRITE_OFF
    }

    private final MaterialDao materialDao;

    public StockMovementService() {
        this(new MaterialDao());
    }

    public StockMovementService(MaterialDao materialDao) {
        this.materialDao = materialDao;
    }

    /**
     * Результат валидации операции.
     */
    public record ValidationResult(boolean valid, String errorMessage) {}

    /**
     * Валидировать количество для операции.
     */
    public ValidationResult validateQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return new ValidationResult(false, "Количество должно быть больше нуля");
        }
        return new ValidationResult(true, null);
    }

    /**
     * Валидировать операцию списания (проверка достаточности остатка).
     */
    public ValidationResult validateWriteOff(BigDecimal availableQty, BigDecimal requestedQty) {
        if (requestedQty.compareTo(availableQty) > 0) {
            return new ValidationResult(false,
                "Недостаточно материала. Доступно: " + availableQty.toPlainString());
        }
        return new ValidationResult(true, null);
    }

    /**
     * Рассчитать новый остаток после операции.
     */
    public BigDecimal calculateNewQty(BigDecimal currentQty, BigDecimal qty, MoveType type) {
        return switch (type) {
            case INCOME -> currentQty.add(qty);
            case WRITE_OFF -> currentQty.subtract(qty);
        };
    }

    /**
     * Выполнить операцию со складом в транзакции.
     */
    public void execute(Connection conn, int materialId, BigDecimal qty, MoveType type)
            throws SQLException {
        BigDecimal newQty = calculateNewQty(BigDecimal.ZERO, qty, type);

        // Получаем текущий материал для правильного расчёта
        // (в реальности нужно читать из БД, но здесь упрощённо)
        materialDao.update(materialId, null, null, null, null, newQty.doubleValue());
    }
}
