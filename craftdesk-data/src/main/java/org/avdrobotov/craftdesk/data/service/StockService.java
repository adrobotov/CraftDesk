package org.avdrobotov.craftdesk.data.service;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.util.FirebirdErrors;

import java.math.BigDecimal;
import java.sql.*;

/**
 * Сервис для работы со складом.
 * Обрабатывает конфликты блокировок при резервировании материалов.
 */
public class StockService {

    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_DELAY_MS = 50;

    /**
     * Резервировать материал под заказ.
     * При конфликте блокировок повторяет попытку.
     *
     * @param orderId    ID заказа
     * @param materialId ID материала
     * @param qty        количество
     * @param employeeId ID сотрудника
     * @throws BusinessException если материала не хватает или превышено число попыток
     */
    public void reserve(int orderId, int materialId, BigDecimal qty, int employeeId) throws SQLException, BusinessException {
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                doReserve(orderId, materialId, qty, employeeId);
                return;
            } catch (SQLException e) {
                if (FirebirdErrors.isRetryable(e.getErrorCode()) && attempt < MAX_RETRIES - 1) {
                    sleep(INITIAL_DELAY_MS + attempt * 100);
                    continue;
                }
                if (e.getMessage() != null && e.getMessage().contains("EX_NO_STOCK")) {
                    throw new BusinessException("Материала не хватает: заказ ждёт пополнения склада");
                }
                throw e;
            }
        }
        throw new SQLException("Не удалось зарезервировать материал после " + MAX_RETRIES + " попыток");
    }

    /**
     * Резервировать материал в рамках переданной транзакции.
     */
    public void reserveInTransaction(Connection conn, int orderId, int materialId,
                                      BigDecimal qty, int employeeId) throws SQLException, BusinessException {
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                doReserveInTransaction(conn, orderId, materialId, qty, employeeId);
                return;
            } catch (SQLException e) {
                if (FirebirdErrors.isRetryable(e.getErrorCode()) && attempt < MAX_RETRIES - 1) {
                    sleep(INITIAL_DELAY_MS + attempt * 100);
                    continue;
                }
                if (e.getMessage() != null && e.getMessage().contains("EX_NO_STOCK")) {
                    throw new BusinessException("Материала не хватает: заказ ждёт пополнения склада");
                }
                throw e;
            }
        }
        throw new SQLException("Не удалось зарезервировать материал после " + MAX_RETRIES + " попыток");
    }

    /**
     * Вернуть резерв на склад (отмена заказа).
     */
    public void releaseReserve(int orderId) throws SQLException {
        String sql = "{call RELEASE_RESERVE(?)}";

        try (var conn = DataSourceProvider.get().getConnection();
             var cs = conn.prepareCall(sql)) {

            cs.setInt(1, orderId);
            cs.execute();
        }
    }

    private void doReserve(int orderId, int materialId, BigDecimal qty, int employeeId) throws SQLException {
        String sql = "{call RESERVE_MATERIAL(?, ?, ?, ?)}";

        try (var conn = DataSourceProvider.get().getConnection();
             var cs = conn.prepareCall(sql)) {

            cs.setInt(1, orderId);
            cs.setInt(2, materialId);
            cs.setBigDecimal(3, qty);
            cs.setInt(4, employeeId);

            boolean hasResultSet = cs.execute();
            // RESERVE_MATERIAL не возвращает ResultSet — проверяем, что выполнилась без ошибок
            // Проверка ROW_COUNT происходит на уровне БД: если UPDATE не обновил строки,
            // процедура выбрасывает EX_NO_STOCK
            if (!hasResultSet) {
                int updateCount = cs.getUpdateCount();
                if (updateCount == -1) {
                    // -1 означает, что количество обновлений неизвестно (procedure)
                    // Это нормально — процедура выполнилась успешно
                }
            }
        }
    }

    private void doReserveInTransaction(Connection conn, int orderId, int materialId,
                                         BigDecimal qty, int employeeId) throws SQLException {
        String sql = "{call RESERVE_MATERIAL(?, ?, ?, ?)}";

        try (var cs = conn.prepareCall(sql)) {

            cs.setInt(1, orderId);
            cs.setInt(2, materialId);
            cs.setBigDecimal(3, qty);
            cs.setInt(4, employeeId);

            boolean hasResultSet = cs.execute();
            if (!hasResultSet) {
                int updateCount = cs.getUpdateCount();
                if (updateCount == -1) {
                    // -1 означает, что количество обновлений неизвестно (procedure)
                    // Это нормально — процедура выполнилась успешно
                }
            }
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
