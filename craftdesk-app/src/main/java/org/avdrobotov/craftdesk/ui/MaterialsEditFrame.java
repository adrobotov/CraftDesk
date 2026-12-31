package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.material.MaterialListService;
import org.avdrobotov.craftdesk.logic.material.MaterialListService.MaterialListItem;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.function.Consumer;

/**
 * Окно CRUD-редактирования материалов.
 */
public class MaterialsEditFrame extends JFrame {

    private static final String[] COLUMNS = {"ID", "Артикул", "Название", "Ед.", "Цена", "Остаток"};

    private final MaterialListService materialListService = new MaterialListService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable table = new JTable(model);
    private final JLabel statusLabel = new JLabel("Готово");

    public MaterialsEditFrame() {
        this(null);
    }

    public MaterialsEditFrame(java.awt.Window owner) {
        super("CraftDesk — Материалы");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildToolBar(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(new SelectionHandler());

        setSize(700, 500);
        setLocationRelativeTo(owner);
        refresh();
    }

    /* ── Панель инструментов ─────────────────────────────────────── */

    private JPanel buildToolBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));

        panel.add(new JLabel("Материалы"));

        JButton addButton = new JButton("Добавить");
        addButton.addActionListener(e -> onAdd());
        panel.add(addButton);

        JButton editButton = new JButton("Изменить");
        editButton.addActionListener(e -> onEdit());
        panel.add(editButton);

        JButton deleteButton = new JButton("Удалить");
        deleteButton.addActionListener(e -> onDelete());
        panel.add(deleteButton);

        JButton refreshButton = new JButton("Обновить");
        refreshButton.addActionListener(e -> refresh());
        panel.add(refreshButton);

        return panel;
    }

    /* ── Таблица ─────────────────────────────────────────────────── */

    private JScrollPane buildTable() {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    /* ── Статус-бар ──────────────────────────────────────────────── */

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        panel.add(statusLabel);
        return panel;
    }

    /* ── Загрузка данных ─────────────────────────────────────────── */

    private void refresh() {
        statusLabel.setText("Обновление...");
        Background.run(
                materialListService::findAll,
                loaded -> {
                    model.setRowCount(0);
                    for (MaterialListItem item : loaded) {
                        model.addRow(new Object[]{
                                item.id(),
                                item.sku(),
                                item.name(),
                                item.unit(),
                                item.price(),
                                item.qty()
                        });
                    }
                    statusLabel.setText("Загружено: " + loaded.size());
                },
                error -> {
                    statusLabel.setText("Ошибка");
                    Ui.error(this, "Не удалось загрузить материалы: " + error.getMessage());
                });
    }

    /* ── Обработчики кнопок ──────────────────────────────────────── */

    private void onAdd() {
        showEditDialog(null, 0);
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Выберите материал для изменения");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        Background.run(
                () -> materialListService.findById(id),
                dataModel -> {
                    MaterialListItem item = new MaterialListItem(
                            dataModel.id(),
                            dataModel.sku(),
                            dataModel.name(),
                            dataModel.unit() != null ? dataModel.unit() : "",
                            dataModel.price().toPlainString(),
                            dataModel.qty());
                    showEditDialog(item, id);
                },
                error -> Ui.error(this, "Не удалось загрузить материал: " + error.getMessage()));
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Выберите материал для удаления");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 2);
        if (!Ui.confirm(this, String.format("Удалить материал \"%s\"?", name))) {
            return;
        }
        Background.run(
                () -> { materialListService.delete(id); return null; },
                unused -> {
                    refresh();
                    Ui.info(this, "Материал удалён");
                },
                error -> Ui.error(this, "Не удалось удалить материал: " + error.getMessage()));
    }

    /* ── Диалог редактирования ───────────────────────────────────── */

    private void showEditDialog(MaterialListItem existing, int existingId) {
        new MaterialEditDialog(this, existing, existingId, saved -> {
            refresh();
        }).setVisible(true);
    }

    /* ── Вспомогательные методы ──────────────────────────────────── */

    private static DefaultTableModel nonEditableModel() {
        return new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /* ── Обработчик выбора строки ────────────────────────────────── */

    private class SelectionHandler implements ListSelectionListener {
        @Override
        public void valueChanged(ListSelectionEvent e) {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            if (row < 0) {
                statusLabel.setText("Готово");
            } else {
                int id = (int) model.getValueAt(row, 0);
                statusLabel.setText("Выбран ID: " + id);
            }
        }
    }

    /* ── Внутренний диалог редактирования материала ──────────────── */

    private class MaterialEditDialog extends JDialog {

        private final JTextField skuField = new JTextField(20);
        private final JTextField nameField = new JTextField(20);
        private final JTextField unitField = new JTextField(10);
        private final JSpinner priceSpinner;
        private final int existingId;

        private final Consumer<MaterialListItem> onSave;

        public MaterialEditDialog(java.awt.Frame owner, MaterialListItem existing,
                                  int existingId, Consumer<MaterialListItem> onSave) {
            super(owner, "CraftDesk — Материал", ModalityType.APPLICATION_MODAL);
            this.onSave = onSave;
            this.existingId = existingId;

            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setLayout(new BorderLayout());

            BigDecimal initPrice = existing != null
                    ? new BigDecimal(existing.price())
                    : BigDecimal.ONE;

            priceSpinner = new JSpinner(
                    new SpinnerNumberModel(initPrice, BigDecimal.ZERO, null, BigDecimal.ONE));
            ((JSpinner.NumberEditor) priceSpinner.getEditor()).getTextField().setColumns(10);
            ((JSpinner.NumberEditor) priceSpinner.getEditor()).getFormat().setMaximumFractionDigits(2);

            if (existing != null) {
                skuField.setText(existing.sku());
                nameField.setText(existing.name());
                unitField.setText(existing.unit());
            }

            add(buildForm(), BorderLayout.CENTER);
            add(buildButtons(), BorderLayout.SOUTH);

            setSize(420, 260);
            setLocationRelativeTo(owner);
        }

        private JPanel buildForm() {
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(4, 8, 4, 8);
            c.anchor = GridBagConstraints.WEST;

            addRow(panel, c, 0, "Артикул:", skuField);
            addRow(panel, c, 1, "Название:", nameField);
            addRow(panel, c, 2, "Ед. измерения:", unitField);
            addRow(panel, c, 3, "Цена:", priceSpinner);

            return panel;
        }

        private void addRow(JPanel panel, GridBagConstraints c, int y,
                            String label, java.awt.Component component) {
            c.gridx = 0;
            c.gridy = y;
            c.fill = GridBagConstraints.NONE;
            c.weightx = 0;
            panel.add(new JLabel(label), c);

            c.gridx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            panel.add(component, c);
        }

        private JPanel buildButtons() {
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));

            JButton cancelButton = new JButton("Отмена");
            cancelButton.addActionListener(e -> dispose());
            panel.add(cancelButton);

            JButton saveButton = new JButton("Сохранить");
            saveButton.addActionListener(e -> onSave(saveButton));
            panel.add(saveButton);

            return panel;
        }

        private void onSave(JButton saveButton) {
            String sku = skuField.getText().trim();
            String name = nameField.getText().trim();
            String unit = unitField.getText().trim();
            BigDecimal price = (BigDecimal) priceSpinner.getValue();

            if (sku.isBlank()) {
                Ui.error(this, "Артикул не может быть пустым");
                return;
            }
            if (name.isBlank()) {
                Ui.error(this, "Название не может быть пустым");
                return;
            }
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                Ui.error(this, "Цена должна быть больше нуля");
                return;
            }

            saveButton.setEnabled(false);

            int id = existingId > 0 ? existingId : 0;

            Background.run(
                    () -> materialListService.save(id, sku, name, unit, price, 0.0),
                    saved -> {
                        onSave.accept(saved);
                        dispose();
                    },
                    error -> {
                        saveButton.setEnabled(true);
                        Ui.error(this, "Не удалось сохранить материал: " + error.getMessage());
                    });
        }
    }
}
