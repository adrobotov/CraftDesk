package org.avdrobotov.craftdesk.logic.report;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис генерации отчёта по складу.
 */
public class StockReportService {

    private final BigDecimal lowStockThreshold;

    public StockReportService() {
        this(new BigDecimal("10"));
    }

    public StockReportService(BigDecimal lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }

    /**
     * Строка отчёта по складу.
     */
    public record StockReportRow(String sku, String name, String unit,
                                  String price, String qty, String value, String alert) {}

    /**
     * Данные отчёта по складу.
     */
    public record StockReportData(List<StockReportRow> rows, BigDecimal totalValue, int lowStockCount) {}

    /**
     * Сгенерировать отчёт по складу.
     */
    public StockReportData generateReport() throws SQLException {
        String sql = "SELECT SKU, NAME, UNIT, PRICE, QTY FROM MATERIAL ORDER BY NAME";

        List<StockReportRow> rows = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;
        int lowStockCount = 0;

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            while (rs.next()) {
                BigDecimal price = rs.getBigDecimal("PRICE");
                BigDecimal qty = rs.getBigDecimal("QTY");
                BigDecimal value = price != null && qty != null ? price.multiply(qty) : BigDecimal.ZERO;

                String alert = "OK";
                if (qty != null && qty.compareTo(lowStockThreshold) < 0) {
                    alert = "НИЗКИЙ";
                    lowStockCount++;
                }

                rows.add(new StockReportRow(
                    rs.getString("SKU"),
                    rs.getString("NAME"),
                    rs.getString("UNIT"),
                    price != null ? price.toPlainString() : "0",
                    qty != null ? qty.toPlainString() : "0",
                    value.toPlainString(),
                    alert
                ));

                grandTotal = grandTotal.add(value);
            }
        }

        return new StockReportData(rows, grandTotal, lowStockCount);
    }

    /**
     * Получить порог низкого остатка.
     */
    public BigDecimal getLowStockThreshold() {
        return lowStockThreshold;
    }
}
