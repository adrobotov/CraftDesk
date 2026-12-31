package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.client.ClientListService;
import org.avdrobotov.craftdesk.logic.client.ClientListService.ClientListItem;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;

/**
 * Окно управления клиентами: список, добавление, изменение, удаление.
 */
public class ClientsEditFrame extends JFrame {

    private static final String[] COLUMNS = {"ID", "Название", "Телефон", "Email", "Заметка"};

    private final ClientListService clientListService = new ClientListService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable table = new JTable(model);

    public ClientsEditFrame() {
        this(null);
    }

    public ClientsEditFrame(java.awt.Window owner) {
        super("CraftDesk — Клиенты");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildToolBar(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        setSize(700, 500);
        setLocationRelativeTo(owner);
        refresh();
    }

    /* ---- UI builders ---- */

    private JPanel buildToolBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));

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

    private JScrollPane buildTable() {
        return new JScrollPane(table);
    }

    /* ---- Actions ---- */

    private void refresh() {
        Background.run(
                clientListService::findAll,
                clients -> {
                    model.setRowCount(0);
                    for (ClientListItem c : clients) {
                        model.addRow(new Object[]{c.id(), c.name(), c.phone(), c.email(), c.note()});
                    }
                },
                error -> Ui.error(this, "Не удалось загрузить клиентов: " + error.getMessage()));
    }

    private void onAdd() {
        ClientEditDialog dialog = new ClientEditDialog(this);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.error(this, "Выберите клиента для изменения");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);
        String phone = (String) model.getValueAt(row, 2);
        String email = (String) model.getValueAt(row, 3);
        String note = (String) model.getValueAt(row, 4);

        ClientEditDialog dialog = new ClientEditDialog(this, id, name, phone, email, note);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.error(this, "Выберите клиента для удаления");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);

        if (!Ui.confirm(this, "Удалить клиента \"" + name + "\"?")) {
            return;
        }

        Background.run(
                () -> {
                    clientListService.delete(id);
                    return null;
                },
                ignored -> refresh(),
                error -> Ui.error(this, "Не удалось удалить клиента: " + error.getMessage()));
    }

    /* ---- Helpers ---- */

    private static DefaultTableModel nonEditableModel() {
        return new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
