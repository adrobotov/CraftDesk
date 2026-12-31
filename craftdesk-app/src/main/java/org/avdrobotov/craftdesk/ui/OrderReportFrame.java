package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.report.OrderReportService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Окно отчёта по заказам с фильтрацией по дате.
 */
public class OrderReportFrame extends javax.swing.JFrame {

    private static final String[] COLUMNS = {"№", "Клиент", "Статус", "Срок", "Сумма", "Дата создания"};

    private final OrderReportService reportService = new OrderReportService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable table = new JTable(model);

    private final JSpinner dateFromSpinner = new JSpinner(new SpinnerDateModel());
    private final JSpinner dateToSpinner = new JSpinner(new SpinnerDateModel());
    private final JLabel countLabel = new JLabel("Записей: 0");
    private final JLabel totalLabel = new JLabel("Итого: 0,00 ₽");

    public OrderReportFrame() {
        this(null);
    }

    public OrderReportFrame(java.awt.Window owner) {
        super("CraftDesk — Отчёт по заказам");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        setSize(900, 550);
        setLocationRelativeTo(owner);

        add(buildFilterPanel(), BorderLayout.NORTH);
        add(buildSummaryPanel(), BorderLayout.CENTER);
        add(buildTable(), BorderLayout.CENTER);

        // Default: show all orders (null dates)
        refresh(null, null);
    }

    private JPanel buildFilterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        // "С" label + spinner
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("С"), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.NONE;
        configureDateSpinner(dateFromSpinner);
        panel.add(dateFromSpinner, gbc);

        // "По" label + spinner
        gbc.gridx = 2;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("По"), gbc);

        gbc.gridx = 3;
        gbc.fill = GridBagConstraints.NONE;
        configureDateSpinner(dateToSpinner);
        panel.add(dateToSpinner, gbc);

        // "Сформировать" button
        gbc.gridx = 4;
        gbc.fill = GridBagConstraints.NONE;
        JButton generateButton = new JButton("Сформировать");
        generateButton.addActionListener(e -> onGenerate());
        panel.add(generateButton, gbc);

        // "Refresh" button
        gbc.gridx = 5;
        gbc.fill = GridBagConstraints.NONE;
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refresh(null, null));
        panel.add(refreshButton, gbc);

        return panel;
    }

    private void configureDateSpinner(JSpinner spinner) {
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "dd.MM.yyyy");
        spinner.setEditor(editor);
        spinner.setPreferredSize(new java.awt.Dimension(130, spinner.getPreferredSize().height));
    }

    private JPanel buildSummaryPanel() {
        JPanel panel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 20, 4));
        panel.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        countLabel.setFont(countLabel.getFont().deriveFont(java.awt.Font.BOLD));
        totalLabel.setFont(totalLabel.getFont().deriveFont(java.awt.Font.BOLD));
        panel.add(countLabel);
        panel.add(totalLabel);
        return panel;
    }

    private JScrollPane buildTable() {
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setPreferredWidth(170);

        for (int i = 0; i < COLUMNS.length; i++) {
            table.getColumnModel().getColumn(i).setHeaderValue(COLUMNS[i]);
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private void onGenerate() {
        java.util.Date fromRaw = (java.util.Date) dateFromSpinner.getValue();
        java.util.Date toRaw = (java.util.Date) dateToSpinner.getValue();

        LocalDate dateFrom = fromRaw != null ? fromRaw.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate() : null;
        LocalDate dateTo = toRaw != null ? toRaw.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate() : null;

        refresh(dateFrom, dateTo);
    }

    private void refresh(LocalDate dateFrom, LocalDate dateTo) {
        Background.run(
                () -> reportService.generateReport(dateFrom, dateTo),
                data -> {
                    model.setRowCount(0);
                    for (OrderReportService.OrderReportRow row : data.rows()) {
                        model.addRow(new Object[]{
                                row.orderNo(),
                                row.clientName(),
                                row.status(),
                                row.deadline(),
                                row.total(),
                                row.createdAt()
                        });
                    }
                    countLabel.setText("Записей: " + data.count());
                    totalLabel.setText("Итого: " + formatTotal(data.grandTotal()));
                },
                error -> Ui.error(this, "Не удалось сформировать отчёт: " + error.getMessage()));
    }

    private static String formatTotal(BigDecimal total) {
        if (total == null) return "0,00";
        return total.toPlainString() + " ₽";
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
