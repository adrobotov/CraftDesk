package org.avdrobotov.craftdesk.logic.report;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис генерации отчёта по заказам.
 */
public class OrderReportService {

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    /**
     * Строка отчёта.
     */
    public record OrderReportRow(int orderNo, String clientName, String status,
                                  String deadline, String total, String createdAt) {}

    /**
     * Данные отчёта.
     */
    public record ReportData(List<OrderReportRow> rows, int count, BigDecimal grandTotal) {}

    /**
     * Сгенерировать отчёт по заказам с фильтрацией по дате.
     */
    public ReportData generateReport(LocalDate dateFrom, LocalDate dateTo) throws SQLException {
        String sql = """
            SELECT o.ORDER_NO, c.NAME AS CLIENT_NAME, o.STATUS,
                   o.DEADLINE, o.TOTAL, o.CREATED_AT
            FROM ORDERS o
            JOIN CLIENT c ON o.CLIENT_ID = c.ID
            """;

        boolean hasFilter = false;
        if (dateFrom != null) {
            sql += " WHERE o.CREATED_AT >= ?";
            hasFilter = true;
        }
        if (dateTo != null) {
            if (hasFilter) sql += " AND ";
            else sql += " WHERE ";
            sql += "o.CREATED_AT <= ?";
        }
        sql += " ORDER BY o.ORDER_NO DESC";

        List<OrderReportRow> rows = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;
        int count = 0;

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql)) {

            int paramIndex = 1;
            if (dateFrom != null) {
                stmt.setDate(paramIndex++, Date.valueOf(dateFrom));
            }
            if (dateTo != null) {
                stmt.setDate(paramIndex++, Date.valueOf(dateTo.plusDays(1).minusDays(1)));
            }

            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String totalStr = rs.getBigDecimal("TOTAL") != null
                        ? rs.getBigDecimal("TOTAL").toPlainString() : "0";
                    String createdStr = rs.getTimestamp("CREATED_AT") != null
                        ? rs.getTimestamp("CREATED_AT").toLocalDateTime().format(DT_FMT)
                        : "—";

                    rows.add(new OrderReportRow(
                        rs.getInt("ORDER_NO"),
                        rs.getString("CLIENT_NAME"),
                        rs.getString("STATUS"),
                        rs.getDate("DEADLINE") != null
                            ? rs.getDate("DEADLINE").toLocalDate().format(DF)
                            : "—",
                        totalStr,
                        createdStr
                    ));

                    grandTotal = grandTotal.add(
                        rs.getBigDecimal("TOTAL") != null ? rs.getBigDecimal("TOTAL") : BigDecimal.ZERO);
                    count++;
                }
            }
        }

        return new ReportData(rows, count, grandTotal);
    }
}
