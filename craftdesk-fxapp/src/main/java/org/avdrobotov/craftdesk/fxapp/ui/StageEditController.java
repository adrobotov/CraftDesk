package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.StageDao;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;

/**
 * Контроллер диалога добавления стадии заказа.
 */
public class StageEditController {

    @FXML private TextField nameField;
    @FXML private TextField positionField;

    private int orderId;
    private int position;
    private StageDao stageDao;
    private boolean saved = false;
    private static final Logger log = LoggerFactory.getLogger(StageEditController.class);

    public void initNew(int orderId, int position) {
        this.orderId = orderId;
        this.position = position;
        positionField.setText(String.valueOf(position));
        nameField.requestFocus();
    }

    private StageDao stageDao() {
        if (stageDao == null) stageDao = new StageDao();
        return stageDao;
    }

    @FXML
    private void onSave() {
        String name = nameField.getText().trim();
        if (name.isBlank()) {
            AlertFx.info("Ошибка", "Валидация", "Название стадии обязательно");
            return;
        }

        int pos;
        try {
            pos = Integer.parseInt(positionField.getText().trim());
        } catch (NumberFormatException e) {
            AlertFx.info("Ошибка", "Валидация", "Порядок должен быть числом");
            return;
        }

        try {
            stageDao().create(orderId, name, pos);
            saved = true;
            log.info("Stage created: orderId={}, name={}, position={}", orderId, name, pos);
            close();
        } catch (SQLException e) {
            log.error("Failed to create stage", e);
            AlertFx.error("Ошибка", "Создание", e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }

    public boolean isSaved() {
        return saved;
    }
}
