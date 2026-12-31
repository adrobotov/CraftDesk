package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.material.MaterialListService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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

/**
 * Контроллер списка материалов.
 */
public class MaterialsController {

    @FXML private TableView<MaterialListService.MaterialListItem> materialsTable;
    @FXML private TableColumn<MaterialListService.MaterialListItem, String> colSku;
    @FXML private TableColumn<MaterialListService.MaterialListItem, String> colName;
    @FXML private TableColumn<MaterialListService.MaterialListItem, String> colUnit;
    @FXML private TableColumn<MaterialListService.MaterialListItem, String> colPrice;
    @FXML private TableColumn<MaterialListService.MaterialListItem, String> colQty;
    @FXML private TextField searchField;

    private final ObservableList<MaterialListService.MaterialListItem> allMaterials = FXCollections.observableArrayList();
    private final ObservableList<MaterialListService.MaterialListItem> filteredMaterials = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(MaterialsController.class);
    private MaterialListService materialListService;

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().sku()));
        colName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().name()));
        colUnit.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().unit()));
        colPrice.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().price()));
        colQty.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().qty() + ""));

        materialsTable.setItems(filteredMaterials);
        loadMaterials();
        setupSearch();
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterMaterials(newVal));
    }

    private void filterMaterials(String query) {
        try {
            var filtered = materialListService().filterByQuery(allMaterials, query);
            filteredMaterials.setAll(filtered);
        } catch (Exception e) {
            log.error("Failed to filter materials", e);
        }
    }

    private void loadMaterials() {
        try {
            allMaterials.setAll(materialListService().findAll());
            filterMaterials(searchField.getText());
            log.info("Materials loaded: {} items", allMaterials.size());
        } catch (Exception e) {
            log.error("Failed to load materials", e);
            AlertFx.error("Ошибка", "Материалы", e.getMessage());
        }
    }

    private MaterialListService materialListService() {
        if (materialListService == null) materialListService = new MaterialListService();
        return materialListService;
    }

    @FXML
    private void onAdd() {
        openEditDialog(null);
    }

    @FXML
    private void onEdit() {
        MaterialListService.MaterialListItem selected = materialsTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openEditDialog(selected);
        } else {
            AlertFx.info("Выбор материала", "Редактирование", "Выберите материал для редактирования");
        }
    }

    @FXML
    private void onDelete() {
        MaterialListService.MaterialListItem selected = materialsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertFx.info("Выбор материала", "Удаление", "Выберите материал для удаления");
            return;
        }

        var alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление материала");
        alert.setHeaderText("Удалить материал '" + selected.name() + "'?");
        alert.setContentText("Это действие нельзя отменить.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    materialListService().delete(selected.id());
                    loadMaterials();
                    log.info("Material deleted: id={}", selected.id());
                } catch (Exception e) {
                    log.error("Failed to delete material", e);
                    AlertFx.error("Ошибка", "Удаление", e.getMessage());
                }
            }
        });
    }

    private void openEditDialog(MaterialListService.MaterialListItem material) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/material_edit.fxml"));
            Parent root = loader.load();

            MaterialEditController controller = loader.getController();
            controller.initMaterialDTO(material);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());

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

    @FXML
    private void onRefresh() {
        loadMaterials();
    }

    @FXML
    private void onClose() {
        AlertFx.closeWindow(searchField.getScene());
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
            AlertFx.error("Ошибка", "Материалы", "Не удалось открыть: " + e.getMessage());
        }
    }
}
