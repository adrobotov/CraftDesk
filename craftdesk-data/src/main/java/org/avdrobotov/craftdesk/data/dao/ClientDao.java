package org.avdrobotov.craftdesk.data.dao;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.model.Client;

import java.sql.*;
import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с клиентами.
 */
public class ClientDao {

    private final DataSource ds = DataSourceProvider.get();
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ClientDao.class);

    /**
     * Получить всех клиентов.
     */
    public List<Client> findAll() throws SQLException {
        String sql = "SELECT ID, NAME, PHONE, EMAIL, NOTE, CREATED_AT FROM CLIENT ORDER BY NAME";
        List<Client> result = new ArrayList<>();

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            while (rs.next()) {
                result.add(mapClient(rs));
            }
        }
        log.debug("Found {} clients", result.size());
        return result;
    }

    /**
     * Получить клиента по ID.
     */
    public Client findById(int id) throws SQLException {
        String sql = "SELECT ID, NAME, PHONE, EMAIL, NOTE, CREATED_AT FROM CLIENT WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (var rs = stmt.executeQuery()) {
                Client client = rs.next() ? mapClient(rs) : null;
                log.debug("findById({}): {}", id, client != null ? client.name() : "not found");
                return client;
            }
        }
    }

    /**
     * Создать клиента.
     */
    public int create(String name, String phone, String email, String note) throws SQLException {
        String sql = "INSERT INTO CLIENT (NAME, PHONE, EMAIL, NOTE) VALUES (?, ?, ?, ?)";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, name);
            stmt.setString(2, phone);
            stmt.setString(3, email);
            stmt.setString(4, note);
            stmt.executeUpdate();

            try (var rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    log.info("Created client: id={}, name={}", id, name);
                    return id;
                }
            }
        }
        throw new SQLException("Не удалось создать клиента");
    }

    /**
     * Обновить клиента.
     */
    public void update(int id, String name, String phone, String email, String note) throws SQLException {
        String sql = "UPDATE CLIENT SET NAME = ?, PHONE = ?, EMAIL = ?, NOTE = ? WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setString(2, phone);
            stmt.setString(3, email);
            stmt.setString(4, note);
            stmt.setInt(5, id);
            stmt.executeUpdate();
        }
        log.debug("Updated client: id={}, name={}", id, name);
    }

    /**
     * Удалить клиента.
     */
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM CLIENT WHERE ID = ?";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.executeUpdate();
        }
        log.info("Deleted client: id={}", id);
    }

    private Client mapClient(ResultSet rs) throws SQLException {
        return new Client(
            rs.getInt("ID"),
            rs.getString("NAME"),
            rs.getString("PHONE"),
            rs.getString("EMAIL"),
            rs.getString("NOTE"),
            rs.getTimestamp("CREATED_AT") != null ? rs.getTimestamp("CREATED_AT").toLocalDateTime() : null
        );
    }
}
