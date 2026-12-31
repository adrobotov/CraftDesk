package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.report.StockReportService;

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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Окно отчёта по складу (аналог StockReportController из JavaFX-версии).
 */
public class StockReportFrame extends JFrame {

    private static final String[] COLUMNS = {"Артикул", "Название", "Ед.", "Цена", "Остаток", "Стоимость", "Предупреждение"};

    private final StockReportService reportService = new StockReportService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable table = new JTable(model);
    private final JLabel totalLabel = new JLabel();
    private final JLabel lowStockLabel = new JLabel();
    private final JLabel statusLabel = new JLabel("Готово");

    public StockReportFrame() {
        this(null);
    }

    public StockReportFrame(java.awt.Window owner) {
        super("CraftDesk — Отчёт по складу");

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        setSize(900, 500);
        setLocationRelativeTo(owner);
        refresh();
    }

    private JPanel buildHeaderPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 10, 4, 16);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Всего позиций: " + model.getRowCount()), gbc);

        gbc.gridx = 1;
        panel.add(totalLabel, gbc);

        gbc.gridx = 2;
        panel.add(lowStockLabel, gbc);

        gbc.gridx = 3;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.weightx = 1.0;

        JButton refreshButton = new JButton("Обновить");
        refreshButton.addActionListener(e -> refresh());
        panel.add(refreshButton, gbc);

        return panel;
    }

    private JScrollPane buildTable() {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));
        panel.add(statusLabel, BorderLayout.WEST);
        return panel;
    }

    private void refresh() {
        statusLabel.setText("Обновление...");
        Background.run(
                reportService::generateReport,
                data -> {
                    model.setRowCount(0);
                    for (StockReportService.StockReportRow row : data.rows()) {
                        model.addRow(new Object[]{
                                row.sku(),
                                row.name(),
                                row.unit(),
                                row.price(),
                                row.qty(),
                                row.value(),
                                row.alert()
                        });
                    }
                    totalLabel.setText("Общая стоимость: " + data.totalValue());
                    lowStockLabel.setText("Позиций с низким остатком: " + data.lowStockCount());
                    statusLabel.setText("Загружено: " + data.rows().size());
                },
                error -> {
                    statusLabel.setText("Ошибка");
                    Ui.error(this, "Не удалось загрузить отчёт: " + error.getMessage());
                });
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
