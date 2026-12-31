package org.avdrobotov.craftdesk.logic.report;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис расчёта KPI для дашборда.
 */
public class DashboardService {

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * Данные KPI.
     */
    public record KpiData(int totalOrders, int inProgress, int ready, int done,
                          int cancelled, int overdue, int clients, int materials) {}

    /**
     * Строка недавних заказов.
     */
    public record RecentOrderRow(int orderNo, String clientName, String status,
                                  String deadline, String total) {}

    /**
     * Данные дашборда.
     */
    public record DashboardData(KpiData kpis, List<RecentOrderRow> recentOrders) {}

    /**
     * Сгенерировать данные дашборда.
     */
    public DashboardData generateDashboard() throws SQLException {
        try (var conn = DataSourceProvider.get().getConnection()) {
            KpiData kpis = calculateKpis(conn);
            List<RecentOrderRow> recentOrders = loadRecentOrders(conn);
            return new DashboardData(kpis, recentOrders);
        }
    }

    private KpiData calculateKpis(Connection conn) throws SQLException {
        int totalOrders = count(conn, "SELECT COUNT(*) FROM ORDERS");
        int inProgress = count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'IN_PROGRESS'");
        int ready = count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'READY'");
        int done = count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'DONE'");
        int cancelled = count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'CANCELLED'");
        int overdue = count(conn,
            "SELECT COUNT(*) FROM ORDERS WHERE DEADLINE < CURRENT_DATE AND STATUS NOT IN ('DONE', 'CANCELLED')");
        int clients = count(conn, "SELECT COUNT(*) FROM CLIENT");
        int materials = count(conn, "SELECT COUNT(*) FROM MATERIAL");

        return new KpiData(totalOrders, inProgress, ready, done, cancelled, overdue, clients, materials);
    }

    private List<RecentOrderRow> loadRecentOrders(Connection conn) throws SQLException {
        String sql = """
            SELECT o.ORDER_NO, c.NAME AS CLIENT_NAME, o.STATUS,
                   o.DEADLINE, o.TOTAL
            FROM ORDERS o
            JOIN CLIENT c ON o.CLIENT_ID = c.ID
            ORDER BY o.ORDER_NO DESC
            LIMIT 10
            """;

        List<RecentOrderRow> result = new ArrayList<>();
        try (var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {
            while (rs.next()) {
                result.add(new RecentOrderRow(
                    rs.getInt("ORDER_NO"),
                    rs.getString("CLIENT_NAME"),
                    rs.getString("STATUS"),
                    rs.getDate("DEADLINE") != null
                        ? rs.getDate("DEADLINE").toLocalDate().format(DF)
                        : "—",
                    rs.getBigDecimal("TOTAL") != null
                        ? rs.getBigDecimal("TOTAL").toPlainString()
                        : "0"
                ));
            }
        }
        return result;
    }

    private int count(Connection conn, String sql) throws SQLException {
        try (var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
