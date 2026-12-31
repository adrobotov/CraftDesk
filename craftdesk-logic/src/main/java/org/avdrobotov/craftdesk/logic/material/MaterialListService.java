package org.avdrobotov.craftdesk.logic.material;

import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Material;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис работы со списком материалов.
 */
public class MaterialListService {

    private final MaterialDao materialDao;

    /**
     * Строка списка материалов.
     */
    public record MaterialListItem(int id, String sku, String name, String unit,
                                    String price, double qty) {}

    public MaterialListService() {
        this(new MaterialDao());
    }

    public MaterialListService(MaterialDao materialDao) {
        this.materialDao = materialDao;
    }

    /**
     * Получить все материалы для отображения.
     */
    public List<MaterialListItem> findAll() throws SQLException {
        List<Material> materials = materialDao.findAll();
        List<MaterialListItem> result = new ArrayList<>();

        for (Material m : materials) {
            result.add(new MaterialListItem(
                m.id(),
                m.sku(),
                m.name(),
                m.unit() != null ? m.unit() : "",
                m.price().toPlainString(),
                m.qty()
            ));
        }
        return result;
    }

    /**
     * Получить материал по ID.
     */
    public Material findById(int materialId) throws SQLException {
        return materialDao.findById(materialId);
    }

    /**
     * Удалить материал.
     */
    public void delete(int materialId) throws SQLException {
        materialDao.delete(materialId);
    }

    /**
     * Сохранить материал (создание или обновление).
     */
    public MaterialListItem save(int id, String sku, String name, String unit,
                                  BigDecimal price, double qty) throws SQLException {
        if (id <= 0) {
            int newId = materialDao.create(sku, name, unit, price, qty);
            return toListItem(materialDao.findById(newId));
        } else {
            materialDao.update(id, sku, name, unit, price, qty);
            return toListItem(materialDao.findById(id));
        }
    }

    private MaterialListItem toListItem(Material m) {
        return new MaterialListItem(
            m.id(),
            m.sku(),
            m.name(),
            m.unit() != null ? m.unit() : "",
            m.price().toPlainString(),
            m.qty()
        );
    }

    /**
     * Отфильтровать материалы по поисковому запросу.
     */
    public List<MaterialListItem> filterByQuery(List<MaterialListItem> allMaterials, String query) {
        if (query == null || query.isBlank()) {
            return allMaterials;
        }
        String lowerQuery = query.toLowerCase();
        List<MaterialListItem> result = new ArrayList<>();
        for (MaterialListItem material : allMaterials) {
            if (material.name().toLowerCase().contains(lowerQuery)
                || material.sku().toLowerCase().contains(lowerQuery)) {
                result.add(material);
            }
        }
        return result;
    }
}
