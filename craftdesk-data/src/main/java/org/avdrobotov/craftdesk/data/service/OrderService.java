package org.avdrobotov.craftdesk.data.service;

import org.avdrobotov.craftdesk.data.dao.OrderDao;
import org.avdrobotov.craftdesk.data.model.Order;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Сервис для работы с заказами.
 */
public class OrderService {

    private final OrderDao orderDao;

    public OrderService() {
        this(new OrderDao());
    }

    public OrderService(OrderDao orderDao) {
        this.orderDao = orderDao;
    }

    /**
     * Получить все заказы.
     */
    public List<Order> findAll() throws SQLException {
        return orderDao.findAll();
    }

    /**
     * Получить открытые заказы.
     */
    public List<Order> listOpen() throws SQLException {
        return orderDao.findOpen();
    }

    /**
     * Получить заказ по ID.
     */
    public Order findById(int id) throws SQLException {
        return orderDao.findById(id);
    }

    /**
     * Создать новый заказ (авто-транзакция).
     */
    public OrderDao.CreatedOrder createOrder(int clientId, Integer managerId,
                                               LocalDate deadline, String note) throws SQLException {
        return orderDao.createOrder(clientId, managerId, deadline, note);
    }

    /**
     * Создать заказ в рамках переданной транзакции.
     */
    public OrderDao.CreatedOrder createOrderInTransaction(Connection conn, int clientId, Integer managerId,
                                                            LocalDate deadline, String note) throws SQLException {
        return orderDao.createOrderInTransaction(conn, clientId, managerId, deadline, note);
    }

    /**
     * Обновить статус заказа.
     */
    public void updateStatus(int orderId, String status) throws SQLException {
        orderDao.updateStatus(orderId, status);
    }

    /**
     * Обновить заметку заказа.
     */
    public void updateNote(int orderId, String note) throws SQLException {
        orderDao.updateNote(orderId, note);
    }
}
