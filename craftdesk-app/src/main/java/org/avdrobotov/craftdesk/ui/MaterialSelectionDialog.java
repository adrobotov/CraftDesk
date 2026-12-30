package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.util.Money;
import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Material;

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
    public record Selection(Material material, BigDecimal quantity) {}

    private final JTextField searchField = new JTextField(24);
    private final DefaultTableModel model = nonEditableModel();
    private final JTable materialsTable = new JTable(model);
    private final SpinnerNumberModel quantityModel = new SpinnerNumberModel(
            BigDecimal.ONE, BigDecimal.ZERO, null, BigDecimal.valueOf(0.001));
    private final JSpinner quantitySpinner = new JSpinner(quantityModel);
    private final JLabel unitLabel = new JLabel(" ");

    /** Все доступные к резерву позиции (остаток > 0). */
    private List<Material> available = List.of();
    /** Позиции, отображённые в таблице с учётом фильтра поиска. */
    private List<Material> visible = List.of();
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
                () -> new MaterialDao().findAll(),
                loaded -> {
                    // как в JavaFX-версии: к резерву доступны только позиции с остатком > 0
                    available = loaded.stream().filter(m -> m.qty() > 0).toList();
                    applyFilter();
                },
                error -> Ui.error(this, "Не удалось загрузить материалы: " + error.getMessage()));
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase();
        visible = new ArrayList<>();
        model.setRowCount(0);
        for (Material m : available) {
            if (query.isEmpty()
                    || m.name().toLowerCase().contains(query)
                    || m.sku().toLowerCase().contains(query)) {
                visible.add(m);
                model.addRow(toRow(m));
            }
        }
    }

    private static Object[] toRow(Material m) {
        BigDecimal qty = BigDecimal.valueOf(m.qty());
        return new Object[]{m.sku(), m.name(), m.unit(), Money.format(m.price()), Money.quantity(qty)};
    }

    private void onMaterialSelected() {
        Material material = selectedMaterial();
        unitLabel.setText(material == null ? " " : material.unit());
        if (material != null) {
            quantityModel.setValue(BigDecimal.ONE);
        }
    }

    private Material selectedMaterial() {
        int row = materialsTable.getSelectedRow();
        return row < 0 || row >= visible.size() ? null : visible.get(row);
    }

    private void onAdd() {
        Material material = selectedMaterial();
        if (material == null) {
            Ui.info(this, "Выберите материал из списка");
            return;
        }

        BigDecimal requested = (BigDecimal) quantityModel.getValue();
        if (requested.compareTo(BigDecimal.ZERO) <= 0) {
            Ui.info(this, "Количество должно быть больше нуля");
            return;
        }

        BigDecimal availableQty = BigDecimal.valueOf(material.qty());
        if (requested.compareTo(availableQty) > 0) {
            Ui.info(this, "Доступно: " + Money.quantity(availableQty) + " " + material.unit());
            return;
        }

        selection = new Selection(material, requested);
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