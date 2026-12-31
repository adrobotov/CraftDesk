package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.auth.Session;
import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.dao.ClientDao;
import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Client;
import org.avdrobotov.craftdesk.data.model.Material;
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
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Контроллер создания нового заказа с резервированием материалов.
 */
public class NewOrderController {

    @FXML private ComboBox<Client> clientCombo;
    @FXML private TextField managerField;
    @FXML private DatePicker deadlinePicker;
    @FXML private TextField noteField;
    @FXML private TableView<MaterialRow> materialsTable;
    @FXML private TableColumn<MaterialRow, String> colMaterialName;
    @FXML private TableColumn<MaterialRow, String> colMaterialSku;
    @FXML private TableColumn<MaterialRow, String> colMaterialUnit;
    @FXML private TableColumn<MaterialRow, String> colMaterialPrice;
    @FXML private TableColumn<MaterialRow, String> colMaterialQty;
    @FXML private TableColumn<MaterialRow, String> colMaterialTotal;
    @FXML private TableColumn<MaterialRow, Void> colRemove;
    @FXML private Label totalLabel;

    private Session session;
    private OrderService orderService;
    private StockService stockService;
    private ClientDao clientDao;

    private final ObservableList<MaterialRow> materialRows = FXCollections.observableArrayList();
    private int selectedOrderId = -1;
    private static final Logger log = LoggerFactory.getLogger(NewOrderController.class);

    public static class MaterialRow {
        private final Material material;
        private final javafx.beans.property.DoubleProperty quantity;

        public MaterialRow(Material material, double qty) {
            this.material = material;
            this.quantity = new javafx.beans.property.SimpleDoubleProperty(qty);
        }

        public Material getMaterial() { return material; }
        public double getQuantity() { return quantity.get(); }
        public void setQuantity(double qty) { quantity.set(qty); }
        public javafx.beans.property.DoubleProperty quantityProperty() { return quantity; }

        public BigDecimal getLineTotal() {
            return BigDecimal.valueOf(quantity.get()).multiply(material.price());
        }

        public String getName() { return material.name(); }
        public String getSku() { return material.sku(); }
        public String getUnit() { return material.unit(); }
        public String getPrice() { return material.price().toPlainString(); }
        public String getQty() { return String.valueOf(quantity.get()); }
        public String getTotal() { return getLineTotal().toPlainString(); }
    }

    public void initSession(Session session) {
        this.session = session;
        managerField.setText(session.fullName());
        loadClients();
        setupMaterialTable();
        clientCombo.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(Client item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.name());
            }
        });
        clientCombo.setButtonCell(clientCombo.getCellFactory().call(null));
    }

    private OrderService orderService() {
        if (orderService == null) orderService = new OrderService();
        return orderService;
    }
    private StockService stockService() {
        if (stockService == null) stockService = new StockService();
        return stockService;
    }
    private ClientDao clientDao() {
        if (clientDao == null) clientDao = new ClientDao();
        return clientDao;
    }

    private void loadClients() {
        try {
            List<Client> clients = clientDao().findAll();
            clientCombo.getItems().addAll(clients);
        } catch (SQLException e) {
            log.error("Failed to load clients", e);
            AlertFx.error("Ошибка", "Клиенты", e.getMessage());
        }
    }

    private void setupMaterialTable() {
        colMaterialName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        colMaterialSku.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getSku()));
        colMaterialUnit.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getUnit()));
        colMaterialPrice.setCellValueFactory(c ->
            new SimpleObjectProperty<>(c.getValue().getMaterial().price().toPlainString()));
        colMaterialQty.setCellValueFactory(c -> c.getValue().quantityProperty().asString("%.3f"));
        colMaterialTotal.setCellValueFactory(c ->
            new SimpleObjectProperty<>(c.getValue().getLineTotal().toPlainString()));

        colRemove.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("\u2715");
            {
                btn.setStyle("-fx-background-color: transparent; -fx-cursor: hand;");
                btn.setOnAction(e -> {
                    getTableView().getItems().remove(getTableRow().getItem());
                    updateTotal();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        materialRows.addListener((javafx.collections.ListChangeListener) change -> {
            while (change.next()) {
                if (change.wasUpdated()) updateTotal();
            }
        });
    }

    @FXML
    private void onAddMaterial() {
        Stage stage = (Stage) totalLabel.getScene().getWindow();
        var result = MaterialSelectionController.showDialog(stage);
        result.ifPresent(r -> {
            MaterialRow row = new MaterialRow(r.material(), r.quantity());
            materialRows.add(row);
            materialsTable.setItems(materialRows);
            updateTotal();
        });
    }

    @FXML
    private void onCreate() {
        if (clientCombo.getValue() == null) {
            AlertFx.info("Ошибка", "Заказ", "Выберите клиента");
            return;
        }

        Client selected = clientCombo.getValue();
        log.info("Creating order for client: id={}, name={}", selected.id(), selected.name());

        // Transactional: create order + reserve materials in one transaction
        try (var conn = DataSourceProvider.get().getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Step 1: Create order
                var created = orderService().createOrderInTransaction(
                    conn, selected.id(), session.userId(),
                    deadlinePicker.getValue(), noteField.getText()
                );
                selectedOrderId = created.id();
                log.info("Order created: id={}, orderNo={}", created.id(), created.orderNo());

                // Step 2: Reserve materials
                for (MaterialRow row : materialRows) {
                    if (row.getQuantity() > 0) {
                        stockService().reserveInTransaction(
                            conn, created.id(),
                            row.getMaterial().id(),
                            BigDecimal.valueOf(row.getQuantity()),
                            session.userId()
                        );
                        log.info("Reserved material: id={}, qty={}",
                            row.getMaterial().id(), row.getQuantity());
                    }
                }

                // All steps succeeded — commit
                conn.commit();
                AlertFx.info("Успех", "Заказ", "Заказ #" + created.orderNo() + " создан");

                AlertFx.closeWindow(totalLabel.getScene());

            } catch (Exception e) {
                // Rollback on any error
                conn.rollback();
                log.error("Order creation failed, transaction rolled back", e);
                AlertFx.error("Ошибка", "Создание заказа", "Не удалось создать заказ: " + e.getMessage());
            }
        } catch (SQLException e) {
            log.error("Database error during order creation", e);
            AlertFx.error("Ошибка", "Создание заказа", e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        AlertFx.closeWindow(totalLabel.getScene());
    }

    private void updateTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (MaterialRow row : materialRows) {
            total = total.add(row.getLineTotal());
        }
        totalLabel.setText(total.toPlainString());
    }
}
