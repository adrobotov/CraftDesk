package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.material.MaterialListService;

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
import java.math.BigDecimal;

/**
 * Окно управления складом: таблица материалов и кнопки операций.
 */
public class StockFrame extends JFrame {

    private static final String[] COLUMNS = {"Артикул", "Название", "Ед.", "Цена", "Остаток"};

    private final MaterialListService materialListService = new MaterialListService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable table = new JTable(model);
    private final JLabel statusLabel = new JLabel("Готово");

    public StockFrame() {
        this(null);
    }

    public StockFrame(java.awt.Window owner) {
        super("CraftDesk — Склад");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildToolBar(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        setSize(800, 500);
        setLocationRelativeTo(owner);
        refresh();
    }

    private JPanel buildToolBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));

        panel.add(new JLabel("Склад"));

        JButton incomeButton = new JButton("Поступление");
        incomeButton.addActionListener(e -> onIncome());
        panel.add(incomeButton);

        JButton writeOffButton = new JButton("Списание");
        writeOffButton.addActionListener(e -> onWriteOff());
        panel.add(writeOffButton);

        JButton refreshButton = new JButton("Обновить");
        refreshButton.addActionListener(e -> refresh());
        panel.add(refreshButton);

        return panel;
    }

    private JScrollPane buildTable() {
        JScrollPane scrollPane = new JScrollPane(table);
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
                materialListService::findAll,
                loaded -> {
                    model.setRowCount(0);
                    for (MaterialListService.MaterialListItem item : loaded) {
                        model.addRow(new Object[]{
                                item.sku(),
                                item.name(),
                                item.unit(),
                                item.price(),
                                BigDecimal.valueOf(item.qty())
                        });
                    }
                    statusLabel.setText("Загружено: " + loaded.size());
                },
                error -> {
                    statusLabel.setText("Ошибка");
                    Ui.error(this, "Не удалось загрузить материалы: " + error.getMessage());
                });
    }

    private void onIncome() {
        new StockIncomeDialog(this).setVisible(true);
        refresh();
    }

    private void onWriteOff() {
        new StockWriteOffDialog(this).setVisible(true);
        refresh();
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
