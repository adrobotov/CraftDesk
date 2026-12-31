package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Material;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.material.MaterialListService;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.SQLException;

/**
 * Контроллер диалога добавления/редактирования материала.
 */
public class MaterialEditController {

    @FXML private TextField skuField;
    @FXML private TextField nameField;
    @FXML private TextField unitField;
    @FXML private TextField priceField;
    @FXML private TextField qtyField;

    private Material material;
    private MaterialDao materialDao;
    private boolean saved = false;
    private static final Logger log = LoggerFactory.getLogger(MaterialEditController.class);

    public void initMaterial(Material material) {
        this.material = material;
        if (material != null) {
            skuField.setText(material.sku());
            nameField.setText(material.name());
            unitField.setText(material.unit());
            priceField.setText(material.price().toPlainString());
            qtyField.setText(String.valueOf(material.qty()));
        }
    }

    public void initMaterialDTO(MaterialListService.MaterialListItem material) {
        if (material != null) {
            // For DTO, we need to fetch the full Material from DAO
            try {
                this.material = materialDao().findById(material.id());
                if (this.material != null) {
                    skuField.setText(this.material.sku());
                    nameField.setText(this.material.name());
                    unitField.setText(this.material.unit());
                    priceField.setText(this.material.price().toPlainString());
                    qtyField.setText(String.valueOf(this.material.qty()));
                }
            } catch (SQLException e) {
                log.error("Failed to load material for editing", e);
            }
        }
    }

    private MaterialDao materialDao() {
        if (materialDao == null) materialDao = new MaterialDao();
        return materialDao;
    }

    @FXML
    private void onSave() {
        String sku = skuField.getText().trim();
        String name = nameField.getText().trim();
        String unit = unitField.getText().trim();
        String priceText = priceField.getText().trim();
        String qtyText = qtyField.getText().trim();

        if (sku.isBlank()) {
            AlertFx.info("Ошибка", "Валидация", "Артикул обязателен");
            return;
        }
        if (name.isBlank()) {
            AlertFx.info("Ошибка", "Валидация", "Название обязательно");
            return;
        }
        if (unit.isBlank()) {
            AlertFx.info("Ошибка", "Валидация", "Единица измерения обязательна");
            return;
        }

        try {
            BigDecimal price = new BigDecimal(priceText);
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                AlertFx.info("Ошибка", "Валидация", "Цена должна быть больше нуля");
                return;
            }
            double qty = Double.parseDouble(qtyText);

            if (material == null) {
                materialDao().create(sku, name, unit, price, qty);
                log.info("Material created: {} {}", sku, name);
            } else {
                materialDao().update(material.id(), sku, name, unit, price, qty);
                log.info("Material updated: id={}, sku={}", material.id(), sku);
            }
            saved = true;
            close();
        } catch (NumberFormatException e) {
            AlertFx.info("Ошибка", "Валидация", "Введите корректные числа для цены и остатка");
        } catch (SQLException e) {
            log.error("Failed to save material", e);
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
