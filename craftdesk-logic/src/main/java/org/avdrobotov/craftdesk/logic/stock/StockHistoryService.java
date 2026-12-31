package org.avdrobotov.craftdesk.logic.stock;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис истории складских движений.
 */
public class StockHistoryService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    /**
     * Строка истории складских движений.
     */
    public record StockMoveRow(String timestamp, String material, String qty,
                                String moveType, String orderId, String employee) {}

    /**
     * Получить историю складских движений.
     */
    public List<StockMoveRow> loadHistory() throws SQLException {
        String sql = """
            SELECT sm.MOVED_AT, m.NAME AS MAT_NAME, sm.QTY, sm.MOVE_TYPE,
                   sm.ORDER_ID, e.FULL_NAME AS EMPLOYEE_NAME
            FROM STOCK_MOVE sm
            JOIN MATERIAL m ON sm.MATERIAL_ID = m.ID
            LEFT JOIN EMPLOYEE e ON sm.EMPLOYEE_ID = e.ID
            ORDER BY sm.MOVED_AT DESC
            """;

        List<StockMoveRow> result = new ArrayList<>();

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            while (rs.next()) {
                int orderId = rs.getObject("ORDER_ID", Integer.class) != null
                    ? rs.getInt("ORDER_ID") : 0;

                result.add(new StockMoveRow(
                    rs.getTimestamp("MOVED_AT") != null
                        ? rs.getTimestamp("MOVED_AT").toLocalDateTime().format(DT_FMT)
                        : "—",
                    rs.getString("MAT_NAME"),
                    rs.getBigDecimal("QTY") != null
                        ? rs.getBigDecimal("QTY").toPlainString()
                        : "0",
                    rs.getString("MOVE_TYPE"),
                    orderId > 0 ? "#" + orderId : "—",
                    rs.getString("EMPLOYEE_NAME") != null
                        ? rs.getString("EMPLOYEE_NAME")
                        : "—"
                ));
            }
        }
        return result;
    }

    /**
     * Отфильтровать историю по поисковому запросу.
     */
    public List<StockMoveRow> filterByQuery(List<StockMoveRow> allRows, String query) {
        if (query == null || query.isBlank()) {
            return allRows;
        }
        String lowerQuery = query.toLowerCase();
        List<StockMoveRow> result = new ArrayList<>();
        for (StockMoveRow row : allRows) {
            if (row.material().toLowerCase().contains(lowerQuery)
                || row.orderId().toLowerCase().contains(lowerQuery)
                || row.employee().toLowerCase().contains(lowerQuery)) {
                result.add(row);
            }
        }
        return result;
    }
}
