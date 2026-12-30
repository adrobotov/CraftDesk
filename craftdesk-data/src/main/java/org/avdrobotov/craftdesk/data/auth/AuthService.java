package org.avdrobotov.craftdesk.data.auth;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;

import java.sql.*;
import javax.sql.DataSource;
import java.util.Optional;

/**
 * Сервис аутентификации.
 */
public class AuthService {

    private final DataSource ds = DataSourceProvider.get();

    /**
     * Аутентификация пользователя по логину и паролю.
     * @return Session если успешно, иначе Optional.empty()
     */
    public Optional<Session> authenticate(String login, String password) throws SQLException {
        // Один запрос: соль и хеш читаем вместе с данными пользователя
        String sql = """
            SELECT ID, LOGIN, FULL_NAME, ROLE_NAME, PWD_SALT, PWD_HASH
            FROM APP_USER
            WHERE LOGIN = ? AND IS_ACTIVE = TRUE
            """;

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, login);
            try (var rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String salt = rs.getString("PWD_SALT");
                    String hash = rs.getString("PWD_HASH");
                    if (Passwords.verify(salt, password, hash)) {
                        return Optional.of(new Session(
                            rs.getInt("ID"),
                            rs.getString("LOGIN"),
                            rs.getString("FULL_NAME"),
                            rs.getString("ROLE_NAME")
                        ));
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Регистрация нового пользователя.
     */
    public int register(String login, String password, String fullName, String roleName) throws SQLException {
        String salt = Passwords.generateSalt();
        String hash = Passwords.hash(salt, password);

        String sql = "INSERT INTO APP_USER (LOGIN, PWD_HASH, PWD_SALT, FULL_NAME, ROLE_NAME) VALUES (?, ?, ?, ?, ?)";

        try (var conn = ds.getConnection();
             var stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, login);
            stmt.setString(2, hash);
            stmt.setString(3, salt);
            stmt.setString(4, fullName);
            stmt.setString(5, roleName);
            stmt.executeUpdate();

            try (var rs = stmt.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Не удалось создать пользователя");
    }
}
