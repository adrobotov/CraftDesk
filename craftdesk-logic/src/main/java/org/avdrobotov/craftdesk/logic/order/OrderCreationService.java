package org.avdrobotov.craftdesk.logic.order;

import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.dao.OrderDao;
import org.avdrobotov.craftdesk.data.service.BusinessException;
import org.avdrobotov.craftdesk.data.service.StockService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Сервис создания заказа с резервированием материалов.
 */
public class OrderCreationService {

    private final OrderDao orderDao;
    private final StockService stockService;

    public OrderCreationService() {
        this(new OrderDao(), new StockService());
    }

    public OrderCreationService(OrderDao orderDao, StockService stockService) {
        this.orderDao = orderDao;
        this.stockService = stockService;
    }

    /**
     * Резерв материала под заказ.
     */
    public record MaterialReservation(int materialId, BigDecimal quantity) {}

    /**
     * Результат создания заказа.
     */
    public record CreatedOrder(int id, int orderNo) {}

    /**
     * Создать заказ с резервированием материалов (авто-транзакция).
     */
    public CreatedOrder create(int clientId, Integer managerId,
                                LocalDate deadline, String note,
                                List<MaterialReservation> reservations)
            throws SQLException, BusinessException, InterruptedException {
        try (var conn = org.avdrobotov.craftdesk.data.config.DataSourceProvider.get().getConnection()) {
            conn.setAutoCommit(false);
            try {
                CreatedOrder result = create(conn, clientId, managerId, deadline, note, reservations);
                conn.commit();
                return result;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Создать заказ с резервированием материалов в одной транзакции.
     */
    public CreatedOrder create(Connection conn, int clientId, Integer managerId,
                                LocalDate deadline, String note,
                                List<MaterialReservation> reservations)
            throws SQLException, BusinessException, InterruptedException {
        // 1. Создать заказ
        OrderDao.CreatedOrder created = orderDao.createOrderInTransaction(
                conn, clientId, managerId, deadline, note);

        // 2. Зарезервировать материалы
        for (MaterialReservation reservation : reservations) {
            stockService.reserveInTransaction(conn, created.id(),
                    reservation.materialId(), reservation.quantity(), 0);
        }

        return new CreatedOrder(created.id(), created.orderNo());
    }

    /**
     * Отменить заказ и освободить резервы.
     */
    public void cancel(Connection conn, int orderId) throws SQLException {
        stockService.releaseReserve(orderId);
        orderDao.updateStatus(orderId, OrderStatusMachine.STATUS_CANCELLED);
    }
}
