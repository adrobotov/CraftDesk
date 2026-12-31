package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.ClientDao;
import org.avdrobotov.craftdesk.data.model.Client;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.client.ClientListService;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;

/**
 * Контроллер диалога добавления/редактирования клиента.
 */
public class ClientEditController {

    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField noteField;

    private Client client;
    private ClientDao clientDao;
    private boolean saved = false;
    private static final Logger log = LoggerFactory.getLogger(ClientEditController.class);

    public void initClient(Client client) {
        this.client = client;
        if (client != null) {
            nameField.setText(client.name());
            phoneField.setText(client.phone() != null ? client.phone() : "");
            emailField.setText(client.email() != null ? client.email() : "");
            noteField.setText(client.note() != null ? client.note() : "");
        }
    }

    public void initClientDTO(ClientListService.ClientListItem client) {
        if (client != null) {
            // For DTO, we need to fetch the full Client from DAO
            try {
                this.client = clientDao().findById(client.id());
                if (this.client != null) {
                    nameField.setText(this.client.name());
                    phoneField.setText(this.client.phone() != null ? this.client.phone() : "");
                    emailField.setText(this.client.email() != null ? this.client.email() : "");
                    noteField.setText(this.client.note() != null ? this.client.note() : "");
                }
            } catch (SQLException e) {
                log.error("Failed to load client for editing", e);
            }
        }
    }

    private ClientDao clientDao() {
        if (clientDao == null) clientDao = new ClientDao();
        return clientDao;
    }

    @FXML
    private void onSave() {
        String name = nameField.getText().trim();
        if (name.isBlank()) {
            AlertFx.info("Ошибка", "Валидация", "Имя клиента обязательно");
            return;
        }

        try {
            String phone = phoneField.getText().trim();
            String email = emailField.getText().trim();
            String note = noteField.getText().trim();

            if (client == null) {
                // Create new
                clientDao().create(name, phone.isEmpty() ? null : phone,
                    email.isEmpty() ? null : email, note.isEmpty() ? null : note);
                log.info("Client created: {}", name);
            } else {
                // Update existing
                clientDao().update(client.id(), name,
                    phone.isEmpty() ? null : phone,
                    email.isEmpty() ? null : email,
                    note.isEmpty() ? null : note);
                log.info("Client updated: id={}, name={}", client.id(), name);
            }
            saved = true;
            close();
        } catch (SQLException e) {
            log.error("Failed to save client", e);
            AlertFx.error("Ошибка", "Сохранение", e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        AlertFx.closeWindow(nameField.getScene());
    }

    public boolean isSaved() {
        return saved;
    }
}
