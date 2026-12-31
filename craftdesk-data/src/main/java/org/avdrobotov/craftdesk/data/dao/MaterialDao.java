package org.avdrobotov.craftdesk.data.dao;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.model.Material;

import java.math.BigDecimal;
import java.sql.*;
import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с материалами.
 */
public class MaterialDao {

    private final DataSource ds = DataSourceProvider.get();
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MaterialDao.class);

    /**
     * Получить все материалы.
     */
    public List<Material> findAll() throws SQLException {
        String sql = "SELECT ID, SKU, NAME, UNIT, PRICE, QTY FROM MATERIAL ORDER BY NAME";
        List<Material> result = new ArrayList<>();

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            while (rs.next()) {
                result.add(mapMaterial(rs));
            }
        }
        log.debug("Found {} materials", result.size());
        return result;
    }

    /**
     * Получить материал по ID.
     */
    public Material findById(int id) throws SQLException {
        String sql = "SELECT ID, SKU, NAME, UNIT, PRICE, QTY FROM MATERIAL WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (var rs = stmt.executeQuery()) {
                Material material = rs.next() ? mapMaterial(rs) : null;
                log.debug("findById({}): {}", id, material != null ? material.name() : "not found");
                return material;
            }
        }
    }

    /**
     * Создать материал.
     */
    public int create(String sku, String name, String unit, BigDecimal price, double qty) throws SQLException {
        String sql = "INSERT INTO MATERIAL (SKU, NAME, UNIT, PRICE, QTY) VALUES (?, ?, ?, ?, ?)";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, sku);
            stmt.setString(2, name);
            stmt.setString(3, unit);
            stmt.setBigDecimal(4, price);
            stmt.setDouble(5, qty);
            stmt.executeUpdate();

            try (var rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    log.info("Created material: id={}, sku={}, name={}", id, sku, name);
                    return id;
                }
            }
        }
        throw new SQLException("Не удалось создать материал");
    }

    /**
     * Обновить материал.
     */
    public void update(int id, String sku, String name, String unit, BigDecimal price, double qty) throws SQLException {
        String sql = "UPDATE MATERIAL SET SKU = ?, NAME = ?, UNIT = ?, PRICE = ?, QTY = ? WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, sku);
            stmt.setString(2, name);
            stmt.setString(3, unit);
            stmt.setBigDecimal(4, price);
            stmt.setDouble(5, qty);
            stmt.setInt(6, id);
            stmt.executeUpdate();
        }
        log.debug("Updated material: id={}, name={}, qty={}", id, name, qty);
    }

    /**
     * Удалить материал.
     */
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM MATERIAL WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.executeUpdate();
        }
        log.info("Deleted material: id={}", id);
    }

    private Material mapMaterial(ResultSet rs) throws SQLException {
        return new Material(
            rs.getInt("ID"),
            rs.getString("SKU"),
            rs.getString("NAME"),
            rs.getString("UNIT"),
            rs.getBigDecimal("PRICE"),
            rs.getDouble("QTY")
        );
    }
}
