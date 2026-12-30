package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.data.auth.Session;
import org.avdrobotov.craftdesk.data.dao.ClientDao;
import org.avdrobotov.craftdesk.data.dao.MaterialDao;
import org.avdrobotov.craftdesk.data.model.Client;
import org.avdrobotov.craftdesk.data.model.Material;
import org.avdrobotov.craftdesk.data.model.Order;
import org.avdrobotov.craftdesk.data.service.OrderService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Главное окно Swing-клиента: список открытых заказов
 * (аналог orders.fxml + OrdersController).
 */
public class OrdersFrame extends JFrame {

    private static final String[] COLUMNS = {"№", "Клиент", "Статус", "Срок", "Сумма", "Заметка"};

    private final Session session;
    private final OrderService orderService = new OrderService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable ordersTable = new JTable(model);
    private final JLabel statusLabel = new JLabel("Готово");

    public OrdersFrame(Session session) {
        super("CraftDesk — Заказы");
        this.session = session;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildToolBar(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        ordersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        setSize(900, 500);
        setLocationRelativeTo(null);
        refresh();
    }

    private JPanel buildToolBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));

        panel.add(new JLabel("Заказы — " + session.fullName() + " (" + session.roleName() + ")"));

        JButton refreshButton = new JButton("Обновить");
        refreshButton.addActionListener(e -> refresh());
        panel.add(refreshButton);

        JButton newOrderButton = new JButton("Новый заказ");
        newOrderButton.addActionListener(e -> onNewOrder());
        panel.add(newOrderButton);

        JButton clientsButton = new JButton("Клиенты");
        clientsButton.addActionListener(e -> onClients());
        panel.add(clientsButton);

        JButton materialsButton = new JButton("Материалы");
        materialsButton.addActionListener(e -> onMaterials());
        panel.add(materialsButton);

        return panel;
    }

    private JScrollPane buildTable() {
        JScrollPane scrollPane = new JScrollPane(ordersTable);
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        panel.add(statusLabel);
        return panel;
    }

    private void refresh() {
        statusLabel.setText("Обновление...");
        Background.run(
                orderService::listOpen,
                loaded -> {
                    model.setRowCount(0);
                    for (Order o : loaded) {
                        model.addRow(new Object[]{
                                o.orderNo(),
                                o.clientName() != null ? o.clientName() : "",
                                o.status(),
                                o.deadline() != null ? o.deadline().toString() : "",
                                o.total() != null ? o.total().toPlainString() : "0",
                                o.note() != null ? o.note() : ""
                        });
                    }
                    statusLabel.setText("Загружено: " + loaded.size());
                },
                error -> {
                    statusLabel.setText("Ошибка");
                    Ui.error(this, "Не удалось загрузить заказы: " + error.getMessage());
                });
    }

    private void onNewOrder() {
        new NewOrderDialog(this, session).setVisible(true);
        refresh();
    }

    private void onClients() {
        Background.run(
                new ClientDao()::findAll,
                clients -> ReferenceDialog.show(this, "Клиенты", toClientRows(clients)),
                error -> Ui.error(this, "Не удалось загрузить клиентов: " + error.getMessage()));
    }

    private void onMaterials() {
        Background.run(
                new MaterialDao()::findAll,
                materials -> ReferenceDialog.show(this, "Материалы (склад)", toMaterialRows(materials)),
                error -> Ui.error(this, "Не удалось загрузить материалы: " + error.getMessage()));
    }

    private static ReferenceDialog.TableData toClientRows(List<Client> clients) {
        ReferenceDialog.TableData data = new ReferenceDialog.TableData(
                new String[]{"ID", "Название", "Телефон", "Email", "Заметка"}, clients.size());
        for (Client c : clients) {
            data.rows().add(new Object[]{c.id(), c.name(),
                    c.phone() != null ? c.phone() : "",
                    c.email() != null ? c.email() : "",
                    c.note() != null ? c.note() : ""});
        }
        return data;
    }

    private static ReferenceDialog.TableData toMaterialRows(List<Material> materials) {
        ReferenceDialog.TableData data = new ReferenceDialog.TableData(
                new String[]{"ID", "Артикул", "Название", "Ед.", "Цена", "Остаток"}, materials.size());
        for (Material m : materials) {
            data.rows().add(new Object[]{m.id(), m.sku(), m.name(), m.unit(),
                    m.price().toPlainString(), m.qty()});
        }
        return data;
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