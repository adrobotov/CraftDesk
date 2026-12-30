package org.avdrobotov.craftdesk.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Форматирование денежных и количественных значений для табличных ячеек.
 */
public final class Money {

    private Money() {}

    /**
     * Цена/сумма: два знака после запятой (NUMERIC(12,2) в схеме БД).
     */
    public static String format(BigDecimal value) {
        if (value == null) {
            return "0.00";
        }
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Количество: до трёх знаков без хвостовых нулей (NUMERIC(12,3) в схеме БД).
     */
    public static String quantity(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}