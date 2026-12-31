package org.avdrobotov.craftdesk.data.dao;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.model.OrderStage;

import java.sql.*;
import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы со стадиями заказов.
 */
public class StageDao {

    private final DataSource ds = DataSourceProvider.get();

    /**
     * Получить стадии заказа.
     */
    public List<OrderStage> findByOrderId(int orderId) throws SQLException {
        String sql = "SELECT ID, ORDER_ID, NAME, POSITION_, STATUS, STARTED_AT, FINISHED_AT " +
                     "FROM ORDER_STAGE WHERE ORDER_ID = ? ORDER BY POSITION_";
        List<OrderStage> result = new ArrayList<>();

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderId);
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapStage(rs));
                }
            }
        }
        return result;
    }

    /**
     * Создать стадию заказа.
     */
    public int create(int orderId, String name, int position) throws SQLException {
        String sql = "INSERT INTO ORDER_STAGE (ORDER_ID, NAME, POSITION_, STATUS) VALUES (?, ?, ?, 'WAITING') RETURNING ID";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderId);
            stmt.setString(2, name);
            stmt.setInt(3, position);

            try (var rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    /**
     * Обновить статус стадии.
     */
    public void updateStatus(int stageId, String status) throws SQLException {
        if (stageId <= 0) {
            throw new SQLException("ID стадии должен быть положительным");
        }
        if (status == null || status.isBlank()) {
            throw new SQLException("Статус стадии не может быть пустым");
        }
        if (!"WAITING".equals(status) && !"ACTIVE".equals(status) && !"DONE".equals(status)) {
            throw new SQLException("Недопустимый статус стадии: " + status + ". Допустимые: WAITING, ACTIVE, DONE");
        }

        try (var conn = ds.getConnection()) {
            if ("ACTIVE".equals(status)) {
                try (var stmt = conn.prepareStatement(
                    "UPDATE ORDER_STAGE SET STATUS = ?, STARTED_AT = CURRENT_TIMESTAMP WHERE ID = ?")) {
                    stmt.setString(1, status);
                    stmt.setInt(2, stageId);
                    stmt.executeUpdate();
                }
            } else if ("DONE".equals(status)) {
                try (var stmt = conn.prepareStatement(
                    "UPDATE ORDER_STAGE SET STATUS = ?, FINISHED_AT = CURRENT_TIMESTAMP WHERE ID = ?")) {
                    stmt.setString(1, status);
                    stmt.setInt(2, stageId);
                    stmt.executeUpdate();
                }
            } else {
                try (var stmt = conn.prepareStatement("UPDATE ORDER_STAGE SET STATUS = ? WHERE ID = ?")) {
                    stmt.setString(1, status);
                    stmt.setInt(2, stageId);
                    stmt.executeUpdate();
                }
            }
        }
    }

    /**
     * Найти стадию по ID.
     */
    public OrderStage findById(int stageId) throws SQLException {
        String sql = "SELECT ID, ORDER_ID, NAME, POSITION_, STATUS, STARTED_AT, FINISHED_AT " +
                     "FROM ORDER_STAGE WHERE ID = ?";
        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, stageId);
            try (var rs = stmt.executeQuery()) {
                return rs.next() ? mapStage(rs) : null;
            }
        }
    }

    /**
     * Обновить стадию (name, position).
     */
    public void update(int stageId, String name, int position) throws SQLException {
        if (stageId <= 0) {
            throw new SQLException("ID стадии должен быть положительным");
        }
        if (name == null || name.isBlank()) {
            throw new SQLException("Название стадии не может быть пустым");
        }
        String sql = "UPDATE ORDER_STAGE SET NAME = ?, POSITION_ = ? WHERE ID = ?";
        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, name);
            stmt.setInt(2, position);
            stmt.setInt(3, stageId);
            stmt.executeUpdate();
        }
    }

    /**
     * Удалить стадию.
     */
    public void delete(int stageId) throws SQLException {
        if (stageId <= 0) {
            throw new SQLException("ID стадии должен быть положительным");
        }
        String sql = "DELETE FROM ORDER_STAGE WHERE ID = ?";
        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, stageId);
            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Стадия с ID " + stageId + " не найдена");
            }
        }
    }

    /**
     * Найти стадии по статусу.
     */
    public List<OrderStage> findByStatus(String status) throws SQLException {
        String sql = "SELECT ID, ORDER_ID, NAME, POSITION_, STATUS, STARTED_AT, FINISHED_AT " +
                     "FROM ORDER_STAGE WHERE STATUS = ? ORDER BY POSITION_";
        List<OrderStage> result = new ArrayList<>();
        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapStage(rs));
                }
            }
        }
        return result;
    }

    private OrderStage mapStage(ResultSet rs) throws SQLException {
        return new OrderStage(
            rs.getInt("ID"),
            rs.getInt("ORDER_ID"),
            rs.getString("NAME"),
            rs.getInt("POSITION_"),
            rs.getString("STATUS"),
            rs.getTimestamp("STARTED_AT") != null ? rs.getTimestamp("STARTED_AT").toLocalDateTime() : null,
            rs.getTimestamp("FINISHED_AT") != null ? rs.getTimestamp("FINISHED_AT").toLocalDateTime() : null
        );
    }
}
