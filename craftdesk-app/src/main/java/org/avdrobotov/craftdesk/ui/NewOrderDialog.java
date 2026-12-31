package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.material.MaterialListService;
import org.avdrobotov.craftdesk.logic.material.MaterialSelectionValidator;
import org.avdrobotov.craftdesk.logic.order.OrderCreationService;
import org.avdrobotov.craftdesk.util.Money;
import org.avdrobotov.craftdesk.data.auth.Session;
import org.avdrobotov.craftdesk.data.model.Client;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Диалог создания заказа с резервированием материалов
 * (аналог new_order.fxml + NewOrderController).
 *
 * Заказ и резервы создаются в одной транзакции: при ошибке — откат.
 */
public class NewOrderDialog extends JDialog {

    private static final String[] MATERIAL_COLUMNS =
            {"Материал", "Артикул", "Ед.", "Цена", "Кол-во", "Сумма"};

    /**
     * Строка таблицы выбранных материалов.
     */
    private record MaterialLine(org.avdrobotov.craftdesk.data.model.Material material, BigDecimal quantity) {
        BigDecimal lineTotal() {
            return material.price().multiply(quantity);
        }
    }

    private final Session session;
    private final OrderCreationService orderCreationService = new OrderCreationService();
    private final MaterialListService materialListService = new MaterialListService();
    private final MaterialSelectionValidator validator = new MaterialSelectionValidator();

    private final JComboBox<Client> clientCombo = new JComboBox<>();
    private final JTextField managerField = new JTextField(18);
    private final JSpinner deadlineSpinner = new JSpinner(new SpinnerDateModel());
    private final JCheckBox noDeadlineCheck = new JCheckBox("Без срока");
    private final JTextArea noteField = new JTextArea(2, 18);
    private final DefaultTableModel materialsModel = nonEditableModel();
    private final JTable materialsTable = new JTable(materialsModel);
    private final JLabel totalLabel = new JLabel("0.00");

    private final List<MaterialLine> lines = new ArrayList<>();

    public NewOrderDialog(Frame owner, Session session) {
        super(owner, "CraftDesk — Новый заказ", true);
        this.session = session;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildForm(), BorderLayout.CENTER);
        add(buildButtons(), BorderLayout.SOUTH);

        managerField.setText(session.fullName());
        managerField.setEditable(false);
        ((JSpinner.DateEditor) deadlineSpinner.getEditor()).getTextField().setEditable(false);

        clientCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value instanceof Client c ? c.name() : String.valueOf(value));
                return this;
            }
        });

        loadClients();

        setSize(780, 560);
        setLocationRelativeTo(owner);
    }

    private JPanel buildForm() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        panel.add(new JLabel("Клиент:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        panel.add(clientCombo, c);

        c.gridx = 0;
        c.gridy = 1;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        panel.add(new JLabel("Менеджер:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        panel.add(managerField, c);

        c.gridx = 0;
        c.gridy = 2;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        panel.add(new JLabel("Срок выполнения:"), c);
        c.gridx = 1;
        JPanel deadlinePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        deadlinePanel.add(deadlineSpinner);
        deadlinePanel.add(noDeadlineCheck);
        noDeadlineCheck.addActionListener(e -> deadlineSpinner.setEnabled(!noDeadlineCheck.isSelected()));
        panel.add(deadlinePanel, c);

        c.gridx = 0;
        c.gridy = 3;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        panel.add(new JLabel("Заметка:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        noteField.setLineWrap(true);
        panel.add(new JScrollPane(noteField), c);

        // Таблица материалов занимает оставшееся место
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        panel.add(buildMaterialsPanel(), c);

        return panel;
    }

    private JPanel buildMaterialsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Материалы"));

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton addButton = new JButton("Добавить");
        addButton.addActionListener(e -> onAddMaterial());
        JButton removeButton = new JButton("Удалить");
        removeButton.addActionListener(e -> onRemoveMaterial());
        tools.add(addButton);
        tools.add(removeButton);
        tools.add(new JLabel("Итого:"));
        tools.add(totalLabel);
        panel.add(tools, BorderLayout.NORTH);

        materialsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        materialsTable.setPreferredScrollableViewportSize(new Dimension(720, 180));
        panel.add(new JScrollPane(materialsTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildButtons() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));

        JButton cancelButton = new JButton("Отмена");
        cancelButton.addActionListener(e -> dispose());
        panel.add(cancelButton);

        JButton createButton = new JButton("Создать заказ");
        createButton.addActionListener(e -> onCreate(createButton));
        panel.add(createButton);
        return panel;
    }

    private void loadClients() {
        Background.run(
                () -> {
                    try {
                        return new org.avdrobotov.craftdesk.data.dao.ClientDao().findAll();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                },
                clients -> clients.forEach(clientCombo::addItem),
                error -> Ui.error(this, "Не удалось загрузить клиентов: " + error.getMessage()));
    }

    private void onAddMaterial() {
        MaterialSelectionDialog.show(this)
                .ifPresent(selection -> {
                    lines.add(new MaterialLine(selection.material(), selection.quantity()));
                    reloadMaterials();
                });
    }

    private void onRemoveMaterial() {
        int row = materialsTable.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Выберите материал в таблице");
            return;
        }
        lines.remove(row);
        reloadMaterials();
    }

    private void reloadMaterials() {
        materialsModel.setRowCount(0);
        BigDecimal total = MaterialSelectionValidator.calculateTotal(
                lines.stream()
                        .map(l -> new MaterialSelectionValidator.SelectedMaterial(l.material(), l.quantity()))
                        .toList());

        for (MaterialLine line : lines) {
            org.avdrobotov.craftdesk.data.model.Material m = line.material();
            materialsModel.addRow(new Object[]{
                    m.name(), m.sku(), m.unit(),
                    Money.format(m.price()),
                    Money.quantity(line.quantity()),
                    Money.format(line.lineTotal())
            });
        }
        totalLabel.setText(Money.format(total));
    }

    private void onCreate(JButton createButton) {
        Client client = (Client) clientCombo.getSelectedItem();
        if (client == null) {
            Ui.info(this, "Выберите клиента");
            return;
        }

        if (lines.isEmpty()) {
            Ui.info(this, "Добавьте хотя бы один материал");
            return;
        }

        LocalDate deadline = noDeadlineCheck.isSelected() ? null : toLocalDate(deadlineSpinner.getValue());
        String note = noteField.getText().trim();
        List<OrderCreationService.MaterialReservation> reservations = lines.stream()
                .map(l -> new OrderCreationService.MaterialReservation(
                        l.material().id(), l.quantity()))
                .toList();

        createButton.setEnabled(false);
        Background.run(
                () -> createOrder(client, deadline, note, reservations),
                orderNo -> {
                    Ui.info(this, "Заказ #" + orderNo + " создан");
                    dispose();
                },
                error -> {
                    createButton.setEnabled(true);
                    Ui.error(this, "Не удалось создать заказ: " + error.getMessage());
                });
    }

    /**
     * Создание заказа и резервирование материалов в одной транзакции.
     */
    private int createOrder(Client client, LocalDate deadline, String note,
                            List<OrderCreationService.MaterialReservation> reservations)
            throws Exception {
        try (var conn = org.avdrobotov.craftdesk.data.config.DataSourceProvider.get().getConnection()) {
            conn.setAutoCommit(false);
            try {
                var created = orderCreationService.create(
                        conn, client.id(), session.userId(), deadline, note, reservations);
                conn.commit();
                return created.orderNo();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private static LocalDate toLocalDate(Object value) {
        return ((Date) value).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static DefaultTableModel nonEditableModel() {
        return new DefaultTableModel(MATERIAL_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
