package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Material;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Контроллер экрана управления складом.
 */
public class StockController {

    @FXML private TableView<MaterialRow> materialsTable;
    @FXML private TableColumn<MaterialRow, String> colSku;
    @FXML private TableColumn<MaterialRow, String> colName;
    @FXML private TableColumn<MaterialRow, String> colUnit;
    @FXML private TableColumn<MaterialRow, String> colPrice;
    @FXML private TableColumn<MaterialRow, String> colQty;
    @FXML private TextField searchField;

    private final ObservableList<MaterialRow> allMaterials = FXCollections.observableArrayList();
    private final FilteredList<MaterialRow> filteredMaterials = new FilteredList<>(allMaterials, p -> true);
    private MaterialDao materialDao;
    private static final Logger log = LoggerFactory.getLogger(StockController.class);

    public static class MaterialRow {
        private final int id;
        private final String sku;
        private final String name;
        private final String unit;
        private final String price;
        private final String qty;

        public MaterialRow(Material material) {
            this.id = material.id();
            this.sku = material.sku();
            this.name = material.name();
            this.unit = material.unit();
            this.price = material.price().toPlainString();
            this.qty = String.valueOf(material.qty());
        }

        public int getId() { return id; }
        public String getSku() { return sku; }
        public String getName() { return name; }
        public String getUnit() { return unit; }
        public String getPrice() { return price; }
        public String getQty() { return qty; }
    }

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getSku()));
        colName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        colUnit.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getUnit()));
        colPrice.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getPrice()));
        colQty.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getQty()));

        materialsTable.setItems(filteredMaterials);
        loadMaterials();

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredMaterials.setPredicate(row -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String lower = newVal.toLowerCase();
                return row.getName().toLowerCase().contains(lower)
                    || row.getSku().toLowerCase().contains(lower);
            });
        });
    }

    private MaterialDao materialDao() {
        if (materialDao == null) materialDao = new MaterialDao();
        return materialDao;
    }

    private void loadMaterials() {
        try {
            List<Material> materials = materialDao().findAll();
            allMaterials.clear();
            allMaterials.addAll(materials.stream().map(MaterialRow::new).toList());
        } catch (SQLException e) {
            log.error("Failed to load materials", e);
            AlertFx.error("Ошибка", "Загрузка", e.getMessage());
        }
    }

    @FXML
    private void onIncome() {
        openStockDialog(MaterialMoveType.INCOME);
    }

    @FXML
    private void onWriteOff() {
        openStockDialog(MaterialMoveType.WRITE_OFF);
    }

    @FXML
    private void onClose() {
        AlertFx.closeWindow(searchField.getScene());
    }

    private void openStockDialog(MaterialMoveType type) {
        MaterialRow selected = materialsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertFx.info("Ошибка", "Выбор", "Выберите материал");
            return;
        }

        try {
            Material material = materialDao().findById(selected.getId());
            if (material != null) {
                FXMLLoader loader = new FXMLLoader(StockController.class.getResource("/view/stock_edit.fxml"));
                Parent root = loader.load();

                StockEditController controller = loader.getController();
                controller.initStock(material, type);

                Scene scene = new Scene(root);
                scene.getStylesheets().add(StockController.class.getResource("/css/app.css").toExternalForm());

                Stage stage = new Stage();
                stage.initModality(Modality.WINDOW_MODAL);
                stage.initOwner(searchField.getScene().getWindow());
                stage.setTitle(type == MaterialMoveType.INCOME ? "Приход" : "Списание");
                stage.setScene(scene);
                stage.setMinWidth(350);
                stage.showAndWait();

                loadMaterials();
            }
        } catch (Exception e) {
            log.error("Failed to open stock dialog", e);
            AlertFx.error("Ошибка", "Диалог", "Не удалось открыть: " + e.getMessage());
        }
    }

    /**
     * Открыть экран склада.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(StockController.class.getResource("/view/stock.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(StockController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Склад");
            stage.setScene(scene);
            stage.setMinWidth(700);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open stock screen", e);
            AlertFx.error("Ошибка", "Экран", "Не удалось открыть: " + e.getMessage());
        }
    }

    public enum MaterialMoveType {
        INCOME, WRITE_OFF
    }
}
