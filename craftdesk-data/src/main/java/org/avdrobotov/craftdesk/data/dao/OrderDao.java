package org.avdrobotov.craftdesk.data.dao;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.model.Order;

import java.math.BigDecimal;
import java.sql.*;
import javax.sql.DataSource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с заказами.
 * Вызывает хранимую процедуру CREATE_ORDER.
 */
public class OrderDao {

    private final DataSource ds = DataSourceProvider.get();

    public record CreatedOrder(int id, int orderNo) {}

    /**
     * Создать заказ через хранимую процедуру.
     * CREATE_ORDER возвращает результат-сет (RETURNS ORDER_ID, ORDER_NO),
     * поэтому читаем значения из ResultSet, а не из параметров вызова.
     */
    public CreatedOrder createOrder(int clientId, Integer managerId,
                                      LocalDate deadline, String note) throws SQLException {
        try (var conn = ds.getConnection();
             var cs = conn.prepareCall("{call CREATE_ORDER(?, ?, ?, ?)}")) {

            cs.setInt(1, clientId);
            if (managerId != null) cs.setInt(2, managerId);
            else cs.setNull(2, Types.INTEGER);
            if (deadline != null) cs.setDate(3, Date.valueOf(deadline));
            else cs.setNull(3, Types.DATE);
            cs.setString(4, note);

            try (var rs = cs.executeQuery()) {
                if (rs.next()) {
                    return new CreatedOrder(rs.getInt("ORDER_ID"), rs.getInt("ORDER_NO"));
                }
            }
        }
        throw new SQLException("Процедура CREATE_ORDER не вернула результат");
    }

    /**
     * Создать заказ в рамках переданной транзакции.
     */
    public CreatedOrder createOrderInTransaction(Connection conn, int clientId, Integer managerId,
                                                  LocalDate deadline, String note) throws SQLException {
        try (var cs = conn.prepareCall("{call CREATE_ORDER(?, ?, ?, ?)}")) {

            cs.setInt(1, clientId);
            if (managerId != null) cs.setInt(2, managerId);
            else cs.setNull(2, Types.INTEGER);
            if (deadline != null) cs.setDate(3, Date.valueOf(deadline));
            else cs.setNull(3, Types.DATE);
            cs.setString(4, note);

            try (var rs = cs.executeQuery()) {
                if (rs.next()) {
                    return new CreatedOrder(rs.getInt("ORDER_ID"), rs.getInt("ORDER_NO"));
                }
            }
        }
        throw new SQLException("Процедура CREATE_ORDER не вернула результат");
    }

    /**
     * Получить все заказы.
     */
    public List<Order> findAll() throws SQLException {
        String sql = """
            SELECT o.ID, o.ORDER_NO, o.CLIENT_ID, c.NAME AS CLIENT_NAME,
                   o.MANAGER_ID, e.FULL_NAME AS MANAGER_NAME,
                   o.STATUS, o.DEADLINE, o.TOTAL, o.NOTE, o.CREATED_AT
            FROM ORDERS o
            JOIN CLIENT c ON o.CLIENT_ID = c.ID
            LEFT JOIN EMPLOYEE e ON o.MANAGER_ID = e.ID
            ORDER BY o.ORDER_NO DESC
            """;

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            return mapOrders(rs);
        }
    }

    /**
     * Получить открытые заказы (не DONE и не CANCELLED).
     */
    public List<Order> findOpen() throws SQLException {
        String sql = """
            SELECT o.ID, o.ORDER_NO, o.CLIENT_ID, c.NAME AS CLIENT_NAME,
                   o.MANAGER_ID, e.FULL_NAME AS MANAGER_NAME,
                   o.STATUS, o.DEADLINE, o.TOTAL, o.NOTE, o.CREATED_AT
            FROM ORDERS o
            JOIN CLIENT c ON o.CLIENT_ID = c.ID
            LEFT JOIN EMPLOYEE e ON o.MANAGER_ID = e.ID
            WHERE o.STATUS NOT IN ('DONE', 'CANCELLED')
            ORDER BY o.ORDER_NO DESC
            """;

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            return mapOrders(rs);
        }
    }

    /**
     * Получить заказ по ID.
     */
    public Order findById(int id) throws SQLException {
        String sql = """
            SELECT o.ID, o.ORDER_NO, o.CLIENT_ID, c.NAME AS CLIENT_NAME,
                   o.MANAGER_ID, e.FULL_NAME AS MANAGER_NAME,
                   o.STATUS, o.DEADLINE, o.TOTAL, o.NOTE, o.CREATED_AT
            FROM ORDERS o
            JOIN CLIENT c ON o.CLIENT_ID = c.ID
            LEFT JOIN EMPLOYEE e ON o.MANAGER_ID = e.ID
            WHERE o.ID = ?
            """;

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            List<Order> result = mapOrders(stmt.executeQuery());
            return result.isEmpty() ? null : result.get(0);
        }
    }

    /**
     * Обновить статус заказа.
     */
    public void updateStatus(int orderId, String status) throws SQLException {
        String sql = "UPDATE ORDERS SET STATUS = ? WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);
            stmt.setInt(2, orderId);
            stmt.executeUpdate();
        }
    }

    /**
     * Обновить заметку заказа.
     */
    public void updateNote(int orderId, String note) throws SQLException {
        String sql = "UPDATE ORDERS SET NOTE = ? WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, note);
            stmt.setInt(2, orderId);
            stmt.executeUpdate();
        }
    }

    /**
     * Данные материалов заказа.
     */
    public record MaterialCost(String matName, String matSku, String matQty, String matPrice, java.math.BigDecimal lineSum) {}

    /**
     * Получить материалы заказа через COST_OF_ORDER.
     */
    public List<MaterialCost> getMaterialCosts(int orderId) throws SQLException {
        String sql = "{call COST_OF_ORDER(?)}";
        List<MaterialCost> result = new ArrayList<>();

        try (var conn = ds.getConnection();
             var cs = conn.prepareCall(sql)) {

            cs.setInt(1, orderId);
            try (var rs = cs.executeQuery()) {
                while (rs.next()) {
                    result.add(new MaterialCost(
                        rs.getString("MAT_NAME"),
                        rs.getString("MAT_SKU"),
                        rs.getBigDecimal("MAT_QTY") != null ? rs.getBigDecimal("MAT_QTY").toPlainString() : "0",
                        rs.getBigDecimal("MAT_PRICE") != null ? rs.getBigDecimal("MAT_PRICE").toPlainString() : "0",
                        rs.getBigDecimal("LINE_SUM")
                    ));
                }
            }
        }
        return result;
    }

    /**
     * Получить общую себестоимость заказа.
     */
    public BigDecimal getOrderCost(int orderId) throws SQLException {
        String sql = "{call COST_OF_ORDER(?)}";

        try (var conn = ds.getConnection();
             var cs = conn.prepareCall(sql)) {

            cs.setInt(1, orderId);
            try (var rs = cs.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("TOTAL");
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private List<Order> mapOrders(ResultSet rs) throws SQLException {
        List<Order> result = new ArrayList<>();
        while (rs.next()) {
            result.add(mapOrder(rs));
        }
        return result;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        return new Order(
            rs.getInt("ID"),
            rs.getInt("ORDER_NO"),
            rs.getInt("CLIENT_ID"),
            rs.getString("CLIENT_NAME"),
            rs.getObject("MANAGER_ID", Integer.class),
            rs.getString("MANAGER_NAME"),
            rs.getString("STATUS"),
            rs.getDate("DEADLINE") != null ? rs.getDate("DEADLINE").toLocalDate() : null,
            rs.getBigDecimal("TOTAL") != null ? rs.getBigDecimal("TOTAL") : BigDecimal.ZERO,
            rs.getString("NOTE"),
            rs.getTimestamp("CREATED_AT") != null ? rs.getTimestamp("CREATED_AT").toLocalDateTime() : null
        );
    }
}
