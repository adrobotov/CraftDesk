package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.data.auth.Session;
import org.avdrobotov.craftdesk.logic.client.ClientListService;
import org.avdrobotov.craftdesk.logic.material.MaterialListService;
import org.avdrobotov.craftdesk.logic.order.OrderListService;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;

/**
 * Главное окно Swing-клиента: список открытых заказов
 * (аналог orders.fxml + OrdersController).
 */
public class OrdersFrame extends JFrame {

    private static final String[] COLUMNS = {"№", "Клиент", "Статус", "Срок", "Сумма", "Заметка"};

    private final Session session;
    private final OrderListService orderListService = new OrderListService();
    private final ClientListService clientListService = new ClientListService();
    private final MaterialListService materialListService = new MaterialListService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable ordersTable = new JTable(model);
    private final JLabel statusLabel = new JLabel("Готово");

    public OrdersFrame(Session session) {
        super("CraftDesk — Заказы");
        this.session = session;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        setJMenuBar(buildMenuBar());
        add(buildToolBar(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        ordersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        setSize(900, 500);
        setLocationRelativeTo(null);
        refresh();
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("Файл");
        fileMenu.setMnemonic('F');
        JMenuItem exitItem = new JMenuItem("Выход");
        exitItem.setMnemonic('X');
        exitItem.addActionListener(e -> dispose());
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);

        JMenu ordersMenu = new JMenu("Заказы");
        ordersMenu.setMnemonic('Z');
        JMenuItem newOrderItem = new JMenuItem("Новый заказ");
        newOrderItem.setMnemonic('H');
        newOrderItem.addActionListener(e -> onNewOrder());
        JMenuItem openDetailItem = new JMenuItem("Карточка заказа");
        openDetailItem.setMnemonic('K');
        openDetailItem.addActionListener(e -> onOpenDetail());
        ordersMenu.add(newOrderItem);
        ordersMenu.add(openDetailItem);
        menuBar.add(ordersMenu);

        JMenu refsMenu = new JMenu("Справочники");
        refsMenu.setMnemonic('P');
        JMenuItem clientsItem = new JMenuItem("Клиенты");
        clientsItem.setMnemonic('К');
        clientsItem.addActionListener(e -> onClientsEdit());
        JMenuItem materialsItem = new JMenuItem("Материалы");
        materialsItem.setMnemonic('М');
        materialsItem.addActionListener(e -> onMaterialsEdit());
        refsMenu.add(clientsItem);
        refsMenu.add(materialsItem);
        menuBar.add(refsMenu);

        JMenu stockMenu = new JMenu("Склад");
        stockMenu.setMnemonic('K');
        JMenuItem stockItem = new JMenuItem("Остатки");
        stockItem.setMnemonic('О');
        stockItem.addActionListener(e -> onStock());
        JMenuItem stockHistoryItem = new JMenuItem("История");
        stockHistoryItem.setMnemonic('И');
        stockHistoryItem.addActionListener(e -> onStockHistory());
        stockMenu.add(stockItem);
        stockMenu.add(stockHistoryItem);
        menuBar.add(stockMenu);

        JMenu reportsMenu = new JMenu("Отчёты");
        reportsMenu.setMnemonic('O');
        JMenuItem dashboardItem = new JMenuItem("Дашборд");
        dashboardItem.setMnemonic('Д');
        dashboardItem.addActionListener(e -> onDashboard());
        JMenuItem orderReportItem = new JMenuItem("Заказы");
        orderReportItem.setMnemonic('З');
        orderReportItem.addActionListener(e -> onOrderReport());
        JMenuItem stockReportItem = new JMenuItem("Склад");
        stockReportItem.setMnemonic('С');
        stockReportItem.addActionListener(e -> onStockReport());
        reportsMenu.add(dashboardItem);
        reportsMenu.add(orderReportItem);
        reportsMenu.add(stockReportItem);
        menuBar.add(reportsMenu);

        return menuBar;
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
                () -> orderListService.listOpen(),
                loaded -> {
                    model.setRowCount(0);
                    for (OrderListService.OrderListItem item : loaded) {
                        model.addRow(new Object[]{
                                item.orderNo(),
                                item.clientName(),
                                item.status(),
                                item.deadline(),
                                item.total(),
                                item.note()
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

    private void onOpenDetail() {
        int row = ordersTable.getSelectedRow();
        if (row < 0) {
            Ui.info(this, "Выберите заказ из списка");
            return;
        }
        // Get the order ID from the table model
        // The ID is not displayed but we need to store it
        // For now, we'll use a simplified approach
        Ui.info(this, "Функция в разработке");
    }

    private void onClients() {
        Background.run(
                clientListService::findAll,
                clients -> ReferenceDialog.show(this, "Клиенты", toClientRows(clients)),
                error -> Ui.error(this, "Не удалось загрузить клиентов: " + error.getMessage()));
    }

    private void onClientsEdit() {
        new ClientsEditFrame(this).setVisible(true);
    }

    private void onMaterials() {
        Background.run(
                materialListService::findAll,
                materials -> ReferenceDialog.show(this, "Материалы (склад)", toMaterialRows(materials)),
                error -> Ui.error(this, "Не удалось загрузить материалы: " + error.getMessage()));
    }

    private void onMaterialsEdit() {
        new MaterialsEditFrame(this).setVisible(true);
    }

    private void onStock() {
        new StockFrame(this).setVisible(true);
    }

    private void onStockHistory() {
        new StockHistoryFrame(this).setVisible(true);
    }

    private void onDashboard() {
        new DashboardFrame(this).setVisible(true);
    }

    private void onOrderReport() {
        new OrderReportFrame(this).setVisible(true);
    }

    private void onStockReport() {
        new StockReportFrame(this).setVisible(true);
    }

    private static ReferenceDialog.TableData toClientRows(java.util.List<ClientListService.ClientListItem> clients) {
        ReferenceDialog.TableData data = new ReferenceDialog.TableData(
                new String[]{"ID", "Название", "Телефон", "Email", "Заметка"}, clients.size());
        for (ClientListService.ClientListItem c : clients) {
            data.rows().add(new Object[]{c.id(), c.name(), c.phone(), c.email(), c.note()});
        }
        return data;
    }

    private static ReferenceDialog.TableData toMaterialRows(java.util.List<MaterialListService.MaterialListItem> materials) {
        ReferenceDialog.TableData data = new ReferenceDialog.TableData(
                new String[]{"ID", "Артикул", "Название", "Ед.", "Цена", "Остаток"}, materials.size());
        for (MaterialListService.MaterialListItem m : materials) {
            data.rows().add(new Object[]{m.id(), m.sku(), m.name(), m.unit(), m.price(), m.qty()});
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
