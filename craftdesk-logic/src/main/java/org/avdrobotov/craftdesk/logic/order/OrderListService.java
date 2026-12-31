package org.avdrobotov.craftdesk.logic.order;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.dao.OrderDao;
import org.avdrobotov.craftdesk.data.model.Order;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис получения списка заказов.
 */
public class OrderListService {

    private final OrderDao orderDao;
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Строка списка заказов.
     */
    public record OrderListItem(int id, int orderNo, String clientName, String status,
                                 String deadline, String total, String note) {}

    /**
     * Детальная карточка заказа.
     */
    public record OrderDetailItem(int id, int orderNo, String clientName, String managerName,
                                   String status, String deadline, String total, String note) {}

    public OrderListService() {
        this(new OrderDao());
    }

    public OrderListService(OrderDao orderDao) {
        this.orderDao = orderDao;
    }

    /**
     * Получить открытые заказы для отображения в таблице.
     */
    public List<OrderListItem> listOpen() throws SQLException {
        List<Order> orders = orderDao.findOpen();
        List<OrderListItem> result = new ArrayList<>();

        for (Order o : orders) {
            result.add(new OrderListItem(
                o.id(),
                o.orderNo(),
                o.clientName() != null ? o.clientName() : "",
                o.status(),
                o.deadline() != null ? o.deadline().format(DF) : "",
                o.total() != null ? o.total().toPlainString() : "0",
                o.note() != null ? o.note() : ""
            ));
        }
        return result;
    }

    /**
     * Обновить статус заказа.
     */
    public void updateStatus(int orderId, String status) throws SQLException {
        orderDao.updateStatus(orderId, status);
    }

    /**
     * Получить детальную информацию о заказе.
     */
    public OrderDetailItem findById(int orderId) throws SQLException {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            return null;
        }
        return new OrderDetailItem(
            order.id(),
            order.orderNo(),
            order.clientName() != null ? order.clientName() : "",
            order.managerName() != null ? order.managerName() : "",
            order.status(),
            order.deadline() != null ? order.deadline().format(DF) : "",
            order.total() != null ? order.total().toPlainString() : "0",
            order.note() != null ? order.note() : ""
        );
    }
}
