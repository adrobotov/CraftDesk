package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.OrderDao;
import org.avdrobotov.craftdesk.data.dao.StageDao;
import org.avdrobotov.craftdesk.data.model.Order;
import org.avdrobotov.craftdesk.data.service.OrderService;
import org.avdrobotov.craftdesk.data.service.StockService;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.order.OrderCreationService;
import org.avdrobotov.craftdesk.logic.order.OrderStatusMachine;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Контроллер детальной карточки заказа.
 */
public class OrderDetailController {

    @FXML private Label orderNoLabel;
    @FXML private Label statusLabel;
    @FXML private Label clientLabel;
    @FXML private Label managerLabel;
    @FXML private Label deadlineLabel;
    @FXML private Label totalLabel;
    @FXML private TextArea noteField;
    @FXML private TableView<MaterialRow> materialsTable;
    @FXML private TableColumn<MaterialRow, String> colMaterialName;
    @FXML private TableColumn<MaterialRow, String> colMaterialSku;
    @FXML private TableColumn<MaterialRow, String> colMaterialQty;
    @FXML private TableColumn<MaterialRow, String> colMaterialPrice;
    @FXML private TableColumn<MaterialRow, String> colMaterialTotal;
    @FXML private Label costLabel;

    private Order order;
    private OrderService orderService;
    private OrderDao orderDao;
    private StageDao stageDao;
    private StockService stockService;
    private final ObservableList<MaterialRow> materialRows = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(OrderDetailController.class);
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static class MaterialRow {
        private final String name;
        private final String sku;
        private final String qty;
        private final String price;
        private final String total;

        public MaterialRow(String name, String sku, String qty, String price, String total) {
            this.name = name;
            this.sku = sku;
            this.qty = qty;
            this.price = price;
            this.total = total;
        }

        public String getName() { return name; }
        public String getSku() { return sku; }
        public String getQty() { return qty; }
        public String getPrice() { return price; }
        public String getTotal() { return total; }
    }

    @FXML
    public void initialize() {
        colMaterialName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        colMaterialSku.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getSku()));
        colMaterialQty.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getQty()));
        colMaterialPrice.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getPrice()));
        colMaterialTotal.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTotal()));
        materialsTable.setItems(materialRows);
    }

    public void initOrder(Order order) {
        this.order = order;
        orderNoLabel.setText("#" + order.orderNo());
        statusLabel.setText(order.status());
        clientLabel.setText(order.clientName() != null ? order.clientName() : "");
        managerLabel.setText(order.managerName() != null ? order.managerName() : "");
        deadlineLabel.setText(order.deadline() != null ? order.deadline().format(DF) : "—");
        totalLabel.setText(order.total().toPlainString());
        noteField.setText(order.note() != null ? order.note() : "");
        loadMaterials();
        updateCost();
    }

    private OrderDao orderDao() {
        if (orderDao == null) orderDao = new OrderDao();
        return orderDao;
    }

    private void loadMaterials() {
        materialRows.clear();
        try {
            List<OrderDao.MaterialCost> costs = orderDao().getMaterialCosts(order.id());
            for (OrderDao.MaterialCost mc : costs) {
                materialRows.add(new MaterialRow(
                    mc.matName(), mc.matSku(),
                    mc.matQty(), mc.matPrice(), mc.lineSum().toPlainString()
                ));
            }
            log.info("Loaded {} materials for order: {}", costs.size(), order.id());
        } catch (SQLException e) {
            log.error("Failed to load materials for order", e);
        }
    }

    private void updateCost() {
        try {
            BigDecimal total = orderDao().getOrderCost(order.id());
            costLabel.setText(total != null ? total.toPlainString() : "0.00");
            log.info("Order cost: {}", costLabel.getText());
        } catch (SQLException e) {
            log.error("Failed to calculate order cost", e);
            costLabel.setText("0.00");
        }
    }

    @FXML
    private void onSaveNote() {
        try {
            orderService().updateNote(order.id(), noteField.getText());
            AlertFx.info("Успех", "Заметка", "Заметка сохранена");
        } catch (SQLException e) {
            log.error("Failed to update note", e);
            AlertFx.error("Ошибка", "Заметка", e.getMessage());
        }
    }

    @FXML
    private void onRefreshCost() {
        updateCost();
    }

    @FXML
    private void onOpenStages() {
        OrderStagesController.openStages((Stage) orderNoLabel.getScene().getWindow(), order.id(), order.orderNo());
    }

    @FXML
    private void onStartWork() {
        if (!OrderStatusMachine.canTransition(order.status(), OrderStatusMachine.STATUS_IN_PROGRESS)) {
            AlertFx.info("Ошибка", "Статус", "Можно начать работу только из статуса NEW");
            return;
        }
        try {
            orderService().updateStatus(order.id(), OrderStatusMachine.STATUS_IN_PROGRESS);
            statusLabel.setText(OrderStatusMachine.STATUS_IN_PROGRESS);
            AlertFx.info("Успех", "Статус", "Заказ переведён в статус 'В работе'");
        } catch (SQLException e) {
            log.error("Failed to update status", e);
            AlertFx.error("Ошибка", "Статус", e.getMessage());
        }
    }

    @FXML
    private void onMarkReady() {
        if (!OrderStatusMachine.canTransition(order.status(), OrderStatusMachine.STATUS_READY)) {
            AlertFx.info("Ошибка", "Статус", "Можно отметить готовым только из статуса 'В работе'");
            return;
        }
        try {
            orderService().updateStatus(order.id(), OrderStatusMachine.STATUS_READY);
            statusLabel.setText(OrderStatusMachine.STATUS_READY);
            AlertFx.info("Успех", "Статус", "Заказ переведён в статус 'Готов'");
        } catch (SQLException e) {
            log.error("Failed to update status", e);
            AlertFx.error("Ошибка", "Статус", e.getMessage());
        }
    }

    @FXML
    private void onMarkDone() {
        if (!OrderStatusMachine.canTransition(order.status(), OrderStatusMachine.STATUS_DONE)) {
            AlertFx.info("Ошибка", "Статус", "Можно выполнить только из статуса 'Готов'");
            return;
        }
        try {
            orderService().updateStatus(order.id(), OrderStatusMachine.STATUS_DONE);
            statusLabel.setText(OrderStatusMachine.STATUS_DONE);
            AlertFx.info("Успех", "Статус", "Заказ выполнен");
        } catch (SQLException e) {
            log.error("Failed to update status", e);
            AlertFx.error("Ошибка", "Статус", e.getMessage());
        }
    }

    @FXML
    private void onCancelOrder() {
        var alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Отмена заказа");
        alert.setHeaderText("Отменить заказ #" + order.orderNo() + "?");
        alert.setContentText("Резервы материалов будут возвращены на склад.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    stockService().releaseReserve(order.id());
                    orderService().updateStatus(order.id(), OrderStatusMachine.STATUS_CANCELLED);
                    statusLabel.setText(OrderStatusMachine.STATUS_CANCELLED);
                    AlertFx.info("Успех", "Отмена", "Заказ отменён, резервы возвращены");
                } catch (SQLException e) {
                    log.error("Failed to cancel order", e);
                    AlertFx.error("Ошибка", "Отмена", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void onClose() {
        javafx.application.Platform.runLater(() -> {
            Stage stage = (Stage) orderNoLabel.getScene().getWindow();
            stage.close();
        });
    }

    private OrderService orderService() {
        if (orderService == null) orderService = new OrderService();
        return orderService;
    }

    private StageDao stageDao() {
        if (stageDao == null) stageDao = new StageDao();
        return stageDao;
    }

    private StockService stockService() {
        if (stockService == null) stockService = new StockService();
        return stockService;
    }

    /**
     * Открыть карточку заказа.
     */
    public static void openDetail(Stage ownerStage, Order order) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                OrderDetailController.class.getResource("/view/order_detail.fxml"));
            Parent root = loader.load();

            OrderDetailController controller = loader.getController();
            controller.initOrder(order);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(OrderDetailController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Заказ #" + order.orderNo());
            stage.setScene(scene);
            stage.setMinWidth(700);
            stage.setMinHeight(500);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open order detail", e);
            AlertFx.error("Ошибка", "Карточка заказа", "Не удалось открыть: " + e.getMessage());
        }
    }
}
