package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Material;
import org.avdrobotov.craftdesk.data.service.StockService;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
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
    private StockService stockService;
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

    private StockService stockService() {
        if (stockService == null) stockService = new StockService();
        return stockService;
    }

    @FXML
    private void onConfirm() {
        String qtyText = quantityField.getText().trim();
        if (qtyText.isBlank()) {
            AlertFx.info("Ошибка", "Валидация", "Введите количество");
            return;
        }

        try {
            double qty = Double.parseDouble(qtyText);
            if (qty <= 0) {
                AlertFx.info("Ошибка", "Валидация", "Количество должно быть больше нуля");
                return;
            }

            if (moveType == StockController.MaterialMoveType.WRITE_OFF) {
                if (qty > material.qty()) {
                    AlertFx.info("Ошибка", "Количество",
                        "Доступно: " + material.qty() + " " + material.unit());
                    return;
                }
            }

            // Update material quantity directly
            BigDecimal newPrice = material.price();
            double newQty = moveType == StockController.MaterialMoveType.INCOME
                ? material.qty() + qty
                : material.qty() - qty;

            materialDao().update(material.id(), material.sku(), material.name(),
                material.unit(), newPrice, newQty);

            log.info("Stock {} material: id={}, qty={}, type={}",
                moveType == StockController.MaterialMoveType.INCOME ? "increased" : "decreased",
                material.id(), qty, moveType);

            confirmed = true;
            close();
        } catch (NumberFormatException e) {
            AlertFx.info("Ошибка", "Валидация", "Введите корректное число");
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
        Stage stage = (Stage) quantityField.getScene().getWindow();
        stage.close();
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
