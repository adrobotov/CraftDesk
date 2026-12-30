package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.ClientDao;
import org.avdrobotov.craftdesk.data.model.Client;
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

import java.sql.SQLException;
import java.util.List;

/**
 * Контроллер экрана управления клиентами.
 */
public class ClientsController {

    @FXML private TableView<ClientRow> clientsTable;
    @FXML private TableColumn<ClientRow, String> colName;
    @FXML private TableColumn<ClientRow, String> colPhone;
    @FXML private TableColumn<ClientRow, String> colEmail;
    @FXML private TableColumn<ClientRow, String> colNote;
    @FXML private TextField searchField;

    private final ObservableList<ClientRow> allClients = FXCollections.observableArrayList();
    private final FilteredList<ClientRow> filteredClients = new FilteredList<>(allClients, p -> true);
    private ClientDao clientDao;
    private static final Logger log = LoggerFactory.getLogger(ClientsController.class);

    public static class ClientRow {
        private final int id;
        private final String name;
        private final String phone;
        private final String email;
        private final String note;

        public ClientRow(Client client) {
            this.id = client.id();
            this.name = client.name();
            this.phone = client.phone() != null ? client.phone() : "";
            this.email = client.email() != null ? client.email() : "";
            this.note = client.note() != null ? client.note() : "";
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getPhone() { return phone; }
        public String getEmail() { return email; }
        public String getNote() { return note; }
    }

    @FXML
    public void initialize() {
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colNote.setCellValueFactory(new PropertyValueFactory<>("note"));

        clientsTable.setItems(filteredClients);
        loadClients();

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredClients.setPredicate(row -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String lower = newVal.toLowerCase();
                return row.getName().toLowerCase().contains(lower)
                    || row.getPhone().toLowerCase().contains(lower)
                    || row.getEmail().toLowerCase().contains(lower);
            });
        });
    }

    private ClientDao clientDao() {
        if (clientDao == null) clientDao = new ClientDao();
        return clientDao;
    }

    private void loadClients() {
        try {
            List<Client> clients = clientDao().findAll();
            allClients.clear();
            allClients.addAll(clients.stream().map(ClientRow::new).toList());
        } catch (SQLException e) {
            log.error("Failed to load clients", e);
            AlertFx.error("Ошибка", "Загрузка", e.getMessage());
        }
    }

    @FXML
    private void onAdd() {
        openEditDialog(null);
    }

    @FXML
    private void onEdit() {
        ClientRow selected = clientsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertFx.info("Ошибка", "Выбор", "Выберите клиента для редактирования");
            return;
        }
        try {
            Client client = clientDao().findById(selected.getId());
            if (client != null) {
                openEditDialog(client);
            }
        } catch (SQLException e) {
            log.error("Failed to load client", e);
            AlertFx.error("Ошибка", "Загрузка", e.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        ClientRow selected = clientsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertFx.info("Ошибка", "Выбор", "Выберите клиента для удаления");
            return;
        }

        var alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление клиента");
        alert.setHeaderText("Удалить клиента \"" + selected.getName() + "\"?");
        alert.setContentText("Это действие нельзя отменить.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    clientDao().delete(selected.getId());
                    loadClients();
                    AlertFx.info("Успех", "Удаление", "Клиент удалён");
                } catch (SQLException e) {
                    log.error("Failed to delete client", e);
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

    private void openEditDialog(Client client) {
        try {
            FXMLLoader loader = new FXMLLoader(ClientsController.class.getResource("/view/client_edit.fxml"));
            Parent root = loader.load();

            ClientEditController controller = loader.getController();
            controller.initClient(client);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(ClientsController.class.getResource("/css/app.css").toExternalForm());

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
            AlertFx.error("Ошибка", "Экран", "Не удалось открыть: " + e.getMessage());
        }
    }
}
