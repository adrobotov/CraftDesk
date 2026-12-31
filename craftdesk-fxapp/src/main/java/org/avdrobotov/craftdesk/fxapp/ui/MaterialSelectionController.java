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

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Диалог выбора материала для добавления в заказ.
 * Возвращает выбранный материал и количество через Optional.
 */
public class MaterialSelectionController {

    @FXML private TableView<MaterialRow> materialsTable;
    @FXML private TableColumn<MaterialRow, String> colSku;
    @FXML private TableColumn<MaterialRow, String> colName;
    @FXML private TableColumn<MaterialRow, String> colUnit;
    @FXML private TableColumn<MaterialRow, String> colPrice;
    @FXML private TableColumn<MaterialRow, String> colQty;
    @FXML private TextField searchField;
    @FXML private TextField quantityField;
    @FXML private Label unitLabel;

    private final ObservableList<MaterialRow> allMaterials = FXCollections.observableArrayList();
    private final FilteredList<MaterialRow> filteredMaterials = new FilteredList<>(allMaterials, p -> true);
    private Material selectedMaterial;
    private double requestedQuantity = 0;
    private static final Logger log = LoggerFactory.getLogger(MaterialSelectionController.class);

    public static class MaterialRow {
        private final Material material;
        private final String sku;
        private final String name;
        private final String unit;
        private final String price;
        private final String qty;

        public MaterialRow(Material material) {
            this.material = material;
            this.sku = material.sku();
            this.name = material.name();
            this.unit = material.unit();
            this.price = material.price().toPlainString();
            this.qty = String.valueOf(material.qty());
        }

        public Material getMaterial() { return material; }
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
        materialsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> {
            if (newVal != null) {
                selectedMaterial = newVal.getMaterial();
                unitLabel.setText(selectedMaterial.unit());
                quantityField.clear();
                quantityField.requestFocus();
            }
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredMaterials.setPredicate(row -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String lower = newVal.toLowerCase();
                return row.getName().toLowerCase().contains(lower)
                    || row.getSku().toLowerCase().contains(lower);
            });
        });

        loadMaterials();
    }

    private void loadMaterials() {
        try {
            List<Material> materials = new MaterialDao().findAll();
            allMaterials.clear();
            allMaterials.addAll(materials.stream()
                .filter(m -> m.qty() > 0)
                .map(MaterialRow::new)
                .toList());
        } catch (SQLException e) {
            log.error("Failed to load materials for selection dialog", e);
            AlertFx.error("Ошибка", "Загрузка материалов", e.getMessage());
        }
    }

    @FXML
    private void onAdd() {
        if (selectedMaterial == null) {
            AlertFx.info("Ошибка", "Выбор", "Выберите материал из списка");
            return;
        }
        try {
            requestedQuantity = Double.parseDouble(quantityField.getText().trim());
            if (requestedQuantity <= 0) {
                AlertFx.info("Ошибка", "Количество", "Количество должно быть больше нуля");
                return;
            }
            if (requestedQuantity > selectedMaterial.qty()) {
                AlertFx.info("Ошибка", "Количество",
                    "Доступно: " + selectedMaterial.qty() + " " + selectedMaterial.unit());
                return;
            }
        } catch (NumberFormatException e) {
            AlertFx.info("Ошибка", "Количество", "Введите корректное число");
            return;
        }

        AlertFx.closeWindow(searchField.getScene());
    }

    @FXML
    private void onCancel() {
        requestedQuantity = 0;
        AlertFx.closeWindow(searchField.getScene());
    }

    /**
     * Получить результат выбора.
     * @return Optional с парой (material, quantity) если пользователь нажал "Добавить", иначе empty
     */
    public Optional<MaterialSelectionResult> getResult() {
        if (selectedMaterial != null && requestedQuantity > 0) {
            return Optional.of(new MaterialSelectionResult(selectedMaterial, requestedQuantity));
        }
        return Optional.empty();
    }

    public record MaterialSelectionResult(Material material, double quantity) {}

    /**
     * Открыть диалог выбора материала.
     * @param ownerStage родительское окно
     * @return результат выбора или empty если отменено
     */
    public static Optional<MaterialSelectionResult> showDialog(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(MaterialSelectionController.class.getResource("/view/material_selection.fxml"));
            Parent root = loader.load();

            MaterialSelectionController controller = loader.getController();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(MaterialSelectionController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Выбор материала");
            stage.setScene(scene);
            stage.setMinWidth(600);
            stage.setMinHeight(400);
            stage.showAndWait();

            return controller.getResult();
        } catch (Exception e) {
            log.error("Failed to open material selection dialog", e);
            AlertFx.error("Ошибка", "Диалог", "Не удалось открыть диалог выбора материала: " + e.getMessage());
            return Optional.empty();
        }
    }
}
