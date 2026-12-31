package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Material;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Контроллер диалога прихода/списания материала.
 */
public class StockEditController {

    @FXML private Label titleLabel;
    @FXML private Label materialLabel;
    @FXML private TextField quantityField;
    @FXML private Label unitLabel;

    private Material material;
    private StockController.MaterialMoveType moveType;
    private MaterialDao materialDao;
    private boolean confirmed = false;
    private static final Logger log = LoggerFactory.getLogger(StockEditController.class);

    public void initStock(Material material, StockController.MaterialMoveType moveType) {
        this.material = material;
        this.moveType = moveType;

        if (moveType == StockController.MaterialMoveType.INCOME) {
            titleLabel.setText("Приход материала");
        } else {
            titleLabel.setText("Списание материала");
        }
        materialLabel.setText(material.name() + " (артикул: " + material.sku() + ")");
        unitLabel.setText(material.unit());
        quantityField.requestFocus();
    }

    private MaterialDao materialDao() {
        if (materialDao == null) materialDao = new MaterialDao();
        return materialDao;
    }

    @FXML
    private void onConfirm() {
        String qtyText = quantityField.getText().trim();
        if (qtyText.isBlank()) {
            AlertFx.info("Ошибка", "Валидация", "Введите количество");
            return;
        }

        BigDecimal qty;
        try {
            qty = new BigDecimal(qtyText);
        } catch (NumberFormatException e) {
            AlertFx.info("Ошибка", "Валидация", "Введите корректное число");
            return;
        }

        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            AlertFx.info("Ошибка", "Валидация", "Количество должно быть больше нуля");
            return;
        }

        if (moveType == StockController.MaterialMoveType.WRITE_OFF && qty.compareTo(BigDecimal.valueOf(material.qty())) > 0) {
            AlertFx.info("Ошибка", "Количество",
                "Доступно: " + material.qty() + " " + material.unit());
            return;
        }

        BigDecimal newQty = moveType == StockController.MaterialMoveType.INCOME
            ? BigDecimal.valueOf(material.qty()).add(qty)
            : BigDecimal.valueOf(material.qty()).subtract(qty);

        try (Connection conn = DataSourceProvider.get().getConnection()) {
            conn.setAutoCommit(false);
            try {
                materialDao().update(material.id(), material.sku(), material.name(),
                    material.unit(), material.price(), newQty.doubleValue());

                log.info("Stock {} material: id={}, qty={}, type={}",
                    moveType == StockController.MaterialMoveType.INCOME ? "increased" : "decreased",
                    material.id(), qty, moveType);

                conn.commit();
                confirmed = true;
                close();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            log.error("Failed to update stock", e);
            AlertFx.error("Ошибка", "Обновление", e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        javafx.application.Platform.runLater(() -> {
            Stage stage = (Stage) quantityField.getScene().getWindow();
            stage.close();
        });
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
