package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.auth.Session;
import org.avdrobotov.craftdesk.data.dao.ClientDao;
import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Client;
import org.avdrobotov.craftdesk.data.model.Material;
import org.avdrobotov.craftdesk.data.model.Order;
import org.avdrobotov.craftdesk.data.service.BusinessException;
import org.avdrobotov.craftdesk.data.service.OrderService;
import org.avdrobotov.craftdesk.data.service.StockService;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.event.EventHandler;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Контроллер экрана заказов.
 */
public class OrdersController {

    @FXML private TableView<OrderItem> ordersTable;
    @FXML private TableColumn<OrderItem, Integer> colNo;
    @FXML private TableColumn<OrderItem, String> colClient;
    @FXML private TableColumn<OrderItem, String> colStatus;
    @FXML private TableColumn<OrderItem, String> colDeadline;
    @FXML private TableColumn<OrderItem, String> colTotal;
    @FXML private TableColumn<OrderItem, String> colNote;
    @FXML private Label statusLabel;

    private Session session;
    private OrderService orderService;
    private ClientDao clientDao;
    private MaterialDao materialDao;
    private final ObservableList<OrderItem> orders = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(OrdersController.class);

    public static class OrderItem {
        private final int id;
        private final int orderNo;
        private final String clientName;
        private final String status;
        private final String deadline;
        private final String total;
        private final String note;

        public OrderItem(int id, int orderNo, String clientName, String status,
                         String deadline, String total, String note) {
            this.id = id;
            this.orderNo = orderNo;
            this.clientName = clientName;
            this.status = status;
            this.deadline = deadline;
            this.total = total;
            this.note = note;
        }

        public int getId() { return id; }
        public int getOrderNo() { return orderNo; }
        public String getClientName() { return clientName; }
        public String getStatus() { return status; }
        public String getDeadline() { return deadline; }
        public String getTotal() { return total; }
        public String getNote() { return note; }
    }

    public void initSession(Session session) {
        this.session = session;
    }

    private OrderService orderService() {
        if (orderService == null) orderService = new OrderService();
        return orderService;
    }
    private ClientDao clientDao() {
        if (clientDao == null) clientDao = new ClientDao();
        return clientDao;
    }
    private MaterialDao materialDao() {
        if (materialDao == null) materialDao = new MaterialDao();
        return materialDao;
    }

    @FXML
    public void initialize() {
        colNo.setCellValueFactory(new PropertyValueFactory<>("orderNo"));
        colClient.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colDeadline.setCellValueFactory(new PropertyValueFactory<>("deadline"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colNote.setCellValueFactory(new PropertyValueFactory<>("note"));

        ordersTable.setItems(orders);
        onRefresh();
        setupKeyBindings();
    }

    private void setupKeyBindings() {
        EventHandler<KeyEvent> handler = new EventHandler<KeyEvent>() {
            @Override
            public void handle(KeyEvent e) {
                if (new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN).match(e)) {
                    onNewOrder();
                    e.consume();
                } else if (new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN).match(e)) {
                    onRefresh();
                    e.consume();
                }
            }
        };
        ordersTable.getScene().getRoot().addEventFilter(KeyEvent.KEY_PRESSED, handler);
    }

    @FXML
    private void onRefresh() {
        statusLabel.setText("Обновление...");
        try {
            orders.clear();
            orderService().listOpen().forEach(o -> {
                orders.add(new OrderItem(
                    o.id(), o.orderNo(), o.clientName() != null ? o.clientName() : "",
                    o.status(), o.deadline() != null ? o.deadline().toString() : "",
                    o.total() != null ? o.total().toPlainString() : "0",
                    o.note() != null ? o.note() : ""
                ));
            });
            statusLabel.setText("Загружено: " + orders.size());
        } catch (SQLException e) {
            log.error("Failed to load orders", e);
            AlertFx.error("Ошибка", "Загрузка", e.getMessage());
            statusLabel.setText("Ошибка");
        }
    }

    @FXML
    private void onNewOrder() {
        try {
            var resource = getClass().getResource("/view/new_order.fxml");
            if (resource == null) {
                AlertFx.error("Ошибка", "Загрузка", "new_order.fxml not found in classpath");
                return;
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();

            NewOrderController controller = loader.getController();
            controller.initSession(session);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.setTitle("CraftDesk — Новый заказ");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            log.error("Failed to load new_order.fxml", e);
            String msg = e.getMessage();
            if (msg == null && e.getCause() != null) {
                msg = e.getCause().getMessage();
            }
            AlertFx.error("Ошибка", "Загрузка", msg != null ? msg : e.getClass().getSimpleName());
        }
    }

    @FXML
    private void onClients() {
        ClientsController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onMaterials() {
        MaterialsController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onStock() {
        StockController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onStockHistory() {
        StockHistoryController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onAuditLog() {
        AuditLogController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onDashboard() {
        DashboardController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onOrderReport() {
        OrderReportController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onStockReport() {
        StockReportController.openScreen((Stage) ordersTable.getScene().getWindow());
    }

    @FXML
    private void onExit() {
        AlertFx.closeWindow(ordersTable.getScene());
    }

    @FXML
    private void onOpenDetail() {
        OrderItem selected = ordersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openOrderDetail(selected.getId());
        } else {
            AlertFx.info("Выбор заказа", "Карточка", "Выберите заказ из списка");
        }
    }

    private void openOrderDetail(int orderId) {
        try {
            Order order = orderService().findById(orderId);
            if (order != null) {
                OrderDetailController.openDetail((Stage) ordersTable.getScene().getWindow(), order);
            }
        } catch (SQLException e) {
            log.error("Failed to load order detail", e);
            AlertFx.error("Ошибка", "Карточка", e.getMessage());
        }
    }
}
