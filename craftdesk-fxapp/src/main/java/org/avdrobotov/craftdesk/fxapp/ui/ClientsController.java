package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.client.ClientListService;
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
 * Контроллер списка клиентов.
 */
public class ClientsController {

    @FXML private TableView<ClientListService.ClientListItem> clientsTable;
    @FXML private TableColumn<ClientListService.ClientListItem, String> colName;
    @FXML private TableColumn<ClientListService.ClientListItem, String> colPhone;
    @FXML private TableColumn<ClientListService.ClientListItem, String> colEmail;
    @FXML private TableColumn<ClientListService.ClientListItem, String> colNote;
    @FXML private TextField searchField;

    private final ObservableList<ClientListService.ClientListItem> allClients = FXCollections.observableArrayList();
    private final ObservableList<ClientListService.ClientListItem> filteredClients = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(ClientsController.class);
    private ClientListService clientListService;

    @FXML
    public void initialize() {
        colName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().name()));
        colPhone.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().phone()));
        colEmail.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().email()));
        colNote.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().note()));

        clientsTable.setItems(filteredClients);
        loadClients();
        setupSearch();
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterClients(newVal));
    }

    private void filterClients(String query) {
        try {
            var filtered = clientListService().filterByQuery(allClients, query);
            filteredClients.setAll(filtered);
        } catch (Exception e) {
            log.error("Failed to filter clients", e);
        }
    }

    private void loadClients() {
        try {
            allClients.setAll(clientListService().findAll());
            filterClients(searchField.getText());
            log.info("Clients loaded: {} items", allClients.size());
        } catch (Exception e) {
            log.error("Failed to load clients", e);
            AlertFx.error("Ошибка", "Клиенты", e.getMessage());
        }
    }

    private ClientListService clientListService() {
        if (clientListService == null) clientListService = new ClientListService();
        return clientListService;
    }

    @FXML
    private void onAdd() {
        openEditDialog(null);
    }

    @FXML
    private void onEdit() {
        ClientListService.ClientListItem selected = clientsTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openEditDialog(selected);
        } else {
            AlertFx.info("Выбор клиента", "Редактирование", "Выберите клиента для редактирования");
        }
    }

    @FXML
    private void onDelete() {
        ClientListService.ClientListItem selected = clientsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertFx.info("Выбор клиента", "Удаление", "Выберите клиента для удаления");
            return;
        }

        var alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление клиента");
        alert.setHeaderText("Удалить клиента '" + selected.name() + "'?");
        alert.setContentText("Это действие нельзя отменить.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    clientListService().delete(selected.id());
                    loadClients();
                    log.info("Client deleted: id={}", selected.id());
                } catch (Exception e) {
                    log.error("Failed to delete client", e);
                    AlertFx.error("Ошибка", "Удаление", e.getMessage());
                }
            }
        });
    }

    private void openEditDialog(ClientListService.ClientListItem client) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/client_edit.fxml"));
            Parent root = loader.load();

            ClientEditController controller = loader.getController();
            controller.initClientDTO(client);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(searchField.getScene().getWindow());
            stage.setTitle(client != null ? "Редактировать клиента" : "Добавить клиента");
            stage.setScene(scene);
            stage.setMinWidth(400);
            stage.showAndWait();

            loadClients();
        } catch (Exception e) {
            log.error("Failed to open client edit dialog", e);
            AlertFx.error("Ошибка", "Диалог", "Не удалось открыть: " + e.getMessage());
        }
    }

    @FXML
    private void onRefresh() {
        loadClients();
    }

    @FXML
    private void onClose() {
        AlertFx.closeWindow(searchField.getScene());
    }

    /**
     * Открыть экран клиентов.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(ClientsController.class.getResource("/view/clients.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(ClientsController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Клиенты");
            stage.setScene(scene);
            stage.setMinWidth(700);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open clients screen", e);
            AlertFx.error("Ошибка", "Клиенты", "Не удалось открыть: " + e.getMessage());
        }
    }
}
