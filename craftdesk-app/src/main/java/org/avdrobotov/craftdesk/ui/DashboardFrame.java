package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.report.DashboardService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Главное окно дашборда: KPI-метрики и таблица недавних заказов.
 */
public class DashboardFrame extends JFrame {

    private static final String[] ORDER_COLUMNS = {"№", "Клиент", "Статус", "Срок", "Сумма"};

    private final DefaultTableModel ordersModel = nonEditableModel();
    private final JTable ordersTable = new JTable(ordersModel);
    private final DashboardService dashboardService = new DashboardService();
    private final JLabel[] kpiLabels = new JLabel[8];

    public DashboardFrame() {
        this(null);
    }

    public DashboardFrame(java.awt.Window owner) {
        super("CraftDesk — Дашборд");

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        setSize(900, 600);
        setLocationRelativeTo(owner);

        add(buildKpiPanel(), BorderLayout.NORTH);
        add(buildOrdersPanel(), BorderLayout.CENTER);
        add(buildToolBar(), BorderLayout.SOUTH);

        refresh();
    }

    private JPanel buildKpiPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 8, 12));

        String[] labels = {
                "Всего заказов", "В работе", "Готово", "Выполнено",
                "Отменено", "Просрочено", "Клиенты", "Материалы"
        };

        for (int i = 0; i < labels.length; i++) {
            JLabel label = new JLabel(labels[i] + ": —");
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                    BorderFactory.createEmptyBorder(4, 4, 4, 4)));
            kpiLabels[i] = label;

            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(2, 10, 2, 10);
            c.anchor = GridBagConstraints.WEST;
            c.gridx = i % 4;
            c.gridy = i / 4;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            panel.add(label, c);
        }

        return panel;
    }

    private void updateKpis(DashboardService.KpiData kpis) {
        int[] values = {
                kpis.totalOrders(), kpis.inProgress(), kpis.ready(), kpis.done(),
                kpis.cancelled(), kpis.overdue(), kpis.clients(), kpis.materials()
        };

        for (int i = 0; i < kpiLabels.length; i++) {
            kpiLabels[i].setText(kpiLabels[i].getText().replace("—", String.valueOf(values[i])));
        }
    }

    private JScrollPane buildOrdersPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        Font titleFont = UIManager.getFont("Label.font").deriveFont(12f);
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY),
                "Последние заказы",
                TitledBorder.LEFT,
                TitledBorder.DEFAULT_POSITION,
                titleFont,
                new Color(80, 80, 80)));

        ordersTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        ordersTable.setRowHeight(22);
        panel.add(new JScrollPane(ordersTable), BorderLayout.CENTER);

        return new JScrollPane(panel);
    }

    private JPanel buildToolBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));

        JButton refreshButton = new JButton("Обновить");
        refreshButton.addActionListener(e -> refresh());
        panel.add(refreshButton);

        return panel;
    }

    private void refresh() {
        Background.run(
                dashboardService::generateDashboard,
                data -> {
                    ordersModel.setRowCount(0);

                    for (DashboardService.RecentOrderRow row : data.recentOrders()) {
                        ordersModel.addRow(new Object[]{
                                row.orderNo(),
                                row.clientName(),
                                row.status(),
                                row.deadline(),
                                row.total()
                        });
                    }

                    updateKpis(data.kpis());
                },
                error -> Ui.error(this, "Не удалось загрузить данные дашборда: " + error.getMessage()));
    }

    private static DefaultTableModel nonEditableModel() {
        return new DefaultTableModel(ORDER_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
