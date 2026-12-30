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
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Контроллер экрана управления материалами.
 */
public class MaterialsController {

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
    private static final Logger log = LoggerFactory.getLogger(MaterialsController.class);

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
        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colUnit.setCellValueFactory(new PropertyValueFactory<>("unit"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));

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
    private void onAdd() {
        openEditDialog(null);
    }

    @FXML
    private void onEdit() {
        MaterialRow selected = materialsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertFx.info("Ошибка", "Выбор", "Выберите материал для редактирования");
            return;
        }
        try {
            Material material = materialDao().findById(selected.getId());
            if (material != null) {
                openEditDialog(material);
            }
        } catch (SQLException e) {
            log.error("Failed to load material", e);
            AlertFx.error("Ошибка", "Загрузка", e.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        MaterialRow selected = materialsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertFx.info("Ошибка", "Выбор", "Выберите материал для удаления");
            return;
        }

        var alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление материала");
        alert.setHeaderText("Удалить материал \"" + selected.getName() + "\"?");
        alert.setContentText("Это действие нельзя отменить.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    materialDao().delete(selected.getId());
                    loadMaterials();
                    AlertFx.info("Успех", "Удаление", "Материал удалён");
                } catch (SQLException e) {
                    log.error("Failed to delete material", e);
                    AlertFx.error("Ошибка", "Удаление", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void onClose() {
        Stage stage = (Stage) searchField.getScene().getWindow();
        stage.close();
    }

    private void openEditDialog(Material material) {
        try {
            FXMLLoader loader = new FXMLLoader(MaterialsController.class.getResource("/view/material_edit.fxml"));
            Parent root = loader.load();

            MaterialEditController controller = loader.getController();
            controller.initMaterial(material);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(MaterialsController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(searchField.getScene().getWindow());
            stage.setTitle(material != null ? "Редактировать материал" : "Добавить материал");
            stage.setScene(scene);
            stage.setMinWidth(400);
            stage.showAndWait();

            loadMaterials();
        } catch (Exception e) {
            log.error("Failed to open material edit dialog", e);
            AlertFx.error("Ошибка", "Диалог", "Не удалось открыть: " + e.getMessage());
        }
    }

    /**
     * Открыть экран материалов.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(MaterialsController.class.getResource("/view/materials.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(MaterialsController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Материалы");
            stage.setScene(scene);
            stage.setMinWidth(700);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open materials screen", e);
            AlertFx.error("Ошибка", "Экран", "Не удалось открыть: " + e.getMessage());
        }
    }
}
