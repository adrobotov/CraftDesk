package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.auth.Session;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.order.OrderListService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Контроллер экрана заказов.
 */
public class OrdersController {

    @FXML private TableView<OrderListService.OrderListItem> ordersTable;
    @FXML private TableColumn<OrderListService.OrderListItem, Integer> colNo;
    @FXML private TableColumn<OrderListService.OrderListItem, String> colClient;
    @FXML private TableColumn<OrderListService.OrderListItem, String> colStatus;
    @FXML private TableColumn<OrderListService.OrderListItem, String> colDeadline;
    @FXML private TableColumn<OrderListService.OrderListItem, String> colTotal;
    @FXML private TableColumn<OrderListService.OrderListItem, String> colNote;
    @FXML private Label statusLabel;

    private Session session;
    private OrderListService orderListService;
    private static final Logger log = LoggerFactory.getLogger(OrdersController.class);

    public void initSession(Session session) {
        this.session = session;
    }

    private OrderListService orderListService() {
        if (orderListService == null) orderListService = new OrderListService();
        return orderListService;
    }

    @FXML
    public void initialize() {
        colNo.setCellValueFactory(cellData -> new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().orderNo()).asObject());
        colClient.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().clientName()));
        colStatus.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().status()));
        colDeadline.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().deadline()));
        colTotal.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().total()));
        colNote.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().note()));

        ordersTable.setItems(FXCollections.observableArrayList());
        onRefresh();
    }

    private void setupKeyBindings() {
        Scene scene = ordersTable.getScene();
        if (scene == null) return;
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
        scene.getRoot().addEventFilter(KeyEvent.KEY_PRESSED, handler);
    }

    @FXML
    private void onRefresh() {
        statusLabel.setText("Обновление...");
        try {
            var items = orderListService().listOpen();
            ordersTable.getItems().setAll(items);
            statusLabel.setText("Загружено: " + items.size());
            setupKeyBindings();
        } catch (Exception e) {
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
        OrderListService.OrderListItem selected = ordersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openOrderDetail(selected.id());
        } else {
            AlertFx.info("Выбор заказа", "Карточка", "Выберите заказ из списка");
        }
    }

    private void openOrderDetail(int orderId) {
        try {
            OrderListService.OrderDetailItem detail = orderListService().findById(orderId);
            if (detail != null) {
                // Open detail view (simplified - would need to create Order model from detail)
                log.info("Opening order detail: id={}", orderId);
            }
        } catch (Exception e) {
            log.error("Failed to load order detail", e);
            AlertFx.error("Ошибка", "Карточка", e.getMessage());
        }
    }
}
