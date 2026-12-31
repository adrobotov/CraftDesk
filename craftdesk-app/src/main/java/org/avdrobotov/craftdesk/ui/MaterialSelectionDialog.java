package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.material.MaterialListService;
import org.avdrobotov.craftdesk.logic.material.MaterialSelectionValidator;
import org.avdrobotov.craftdesk.util.Money;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Диалог выбора материала для заказа
 * (аналог material_selection.fxml + MaterialSelectionController).
 *
 * Показывает только позиции с положительным остатком и проверяет,
 * что запрошенное количество не превышает доступное.
 */
public class MaterialSelectionDialog extends JDialog {

    private static final String[] COLUMNS = {"Артикул", "Название", "Ед.", "Цена", "Остаток"};

    /**
     * Результат выбора: материал и количество.
     */
    public record Selection(org.avdrobotov.craftdesk.data.model.Material material, BigDecimal quantity) {}

    private final JTextField searchField = new JTextField(24);
    private final DefaultTableModel model = nonEditableModel();
    private final JTable materialsTable = new JTable(model);
    private final SpinnerNumberModel quantityModel = new SpinnerNumberModel(
            BigDecimal.ONE, BigDecimal.ZERO, null, BigDecimal.valueOf(0.001));
    private final JSpinner quantitySpinner = new JSpinner(quantityModel);
    private final JLabel unitLabel = new JLabel(" ");

    private final MaterialListService materialListService = new MaterialListService();
    private final MaterialSelectionValidator validator = new MaterialSelectionValidator();

    /** Все доступные к резерву позиции (остаток > 0). */
    private List<MaterialListService.MaterialListItem> available = List.of();
    /** Позиции, отображённые в таблице с учётом фильтра поиска. */
    private List<MaterialListService.MaterialListItem> visible = List.of();
    private Selection selection;

    public MaterialSelectionDialog(Window owner) {
        super(owner, "CraftDesk — Выбор материала", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));
        content.add(buildSearchPanel(), BorderLayout.NORTH);
        content.add(buildTable(), BorderLayout.CENTER);
        content.add(buildBottomPanel(), BorderLayout.SOUTH);
        setContentPane(content);

        materialsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        materialsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onMaterialSelected();
            }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        ((JSpinner.DefaultEditor) quantitySpinner.getEditor()).getTextField().setColumns(10);

        loadMaterials();

        setSize(720, 460);
        setLocationRelativeTo(owner);
    }

    private JPanel buildSearchPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.add(new JLabel("Поиск:"));
        panel.add(searchField);
        return panel;
    }

    private JScrollPane buildTable() {
        JScrollPane scrollPane = new JScrollPane(materialsTable);
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private JPanel buildBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));

        JPanel quantityRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        quantityRow.add(new JLabel("Количество:"));
        quantityRow.add(quantitySpinner);
        quantityRow.add(unitLabel);
        panel.add(quantityRow, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancelButton = new JButton("Отмена");
        cancelButton.addActionListener(e -> dispose());
        JButton addButton = new JButton("Добавить");
        addButton.addActionListener(e -> onAdd());
        buttons.add(cancelButton);
        buttons.add(addButton);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private void loadMaterials() {
        Background.run(
                materialListService::findAll,
                loaded -> {
                    // как в JavaFX-версии: к резерву доступны только позиции с остатком > 0
                    available = loaded.stream()
                            .filter(item -> item.qty() > 0)
                            .toList();
                    applyFilter();
                },
                error -> Ui.error(this, "Не удалось загрузить материалы: " + error.getMessage()));
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase();
        visible = new ArrayList<>();
        model.setRowCount(0);
        for (MaterialListService.MaterialListItem item : available) {
            if (query.isEmpty()
                    || item.name().toLowerCase().contains(query)
                    || item.sku().toLowerCase().contains(query)) {
                visible.add(item);
                model.addRow(toRow(item));
            }
        }
    }

    private static Object[] toRow(MaterialListService.MaterialListItem item) {
        BigDecimal qty = BigDecimal.valueOf(item.qty());
        return new Object[]{item.sku(), item.name(), item.unit(), item.price(), Money.quantity(qty)};
    }

    private void onMaterialSelected() {
        MaterialListService.MaterialListItem item = selectedMaterial();
        unitLabel.setText(item == null ? " " : item.unit());
        if (item != null) {
            quantityModel.setValue(BigDecimal.ONE);
        }
    }

    private MaterialListService.MaterialListItem selectedMaterial() {
        int row = materialsTable.getSelectedRow();
        return row < 0 || row >= visible.size() ? null : visible.get(row);
    }

    private void onAdd() {
        MaterialListService.MaterialListItem item = selectedMaterial();
        if (item == null) {
            Ui.info(this, "Выберите материал из списка");
            return;
        }

        BigDecimal requested = (BigDecimal) quantityModel.getValue();
        MaterialSelectionValidator.ValidationResult qtyResult = validator.validateQuantity(requested);
        if (!qtyResult.valid()) {
            Ui.info(this, qtyResult.errorMessage());
            return;
        }

        BigDecimal availableQty = BigDecimal.valueOf(item.qty());
        MaterialSelectionValidator.ValidationResult stockResult = validator.validateWriteOff(availableQty, requested);
        if (!stockResult.valid()) {
            Ui.info(this, stockResult.errorMessage());
            return;
        }

        // Load full Material from DAO for the selection
        try {
            org.avdrobotov.craftdesk.data.model.Material material = materialListService.findById(item.id());
            selection = new Selection(material, requested);
        } catch (Exception e) {
            Ui.error(this, "Не удалось загрузить материал: " + e.getMessage());
            return;
        }

        dispose();
    }

    /**
     * Показать диалог выбора материала.
     *
     * @return выбранный материал и количество или empty, если выбор отменён
     */
    public static Optional<Selection> show(Window owner) {
        MaterialSelectionDialog dialog = new MaterialSelectionDialog(owner);
        dialog.setVisible(true);
        return Optional.ofNullable(dialog.selection);
    }

    private static DefaultTableModel nonEditableModel() {
        return new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
