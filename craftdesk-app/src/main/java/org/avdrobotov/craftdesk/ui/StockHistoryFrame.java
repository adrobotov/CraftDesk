package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.stock.StockHistoryService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Окно истории складских движений
 * (аналог stock_history.fxml + StockHistoryController из JavaFX-версии).
 */
public class StockHistoryFrame extends JFrame {

    private static final String[] COLUMNS = {"Дата/Время", "Материал", "Кол-во", "Тип", "Заказ", "Сотрудник"};

    private final StockHistoryService stockHistoryService = new StockHistoryService();
    private final DefaultTableModel model = nonEditableModel();
    private final JTable historyTable = new JTable(model);
    private final JTextField searchField = new JTextField(24);
    private List<StockHistoryService.StockMoveRow> allRows = List.of();

    public StockHistoryFrame() {
        this(null);
    }

    public StockHistoryFrame(java.awt.Window owner) {
        super("CraftDesk — История складских движений");

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(0, 8));

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(buildFilterPanel(), BorderLayout.NORTH);
        content.add(buildTable(), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        setSize(800, 500);
        setLocationRelativeTo(owner);
        refresh();
    }

    private JPanel buildFilterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(6, 0, 6, 0)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 0, 0, 8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Поиск:"), gbc);

        gbc.gridx = 1;
        panel.add(searchField, gbc);

        gbc.gridx = 2;
        JButton searchButton = new JButton("Поиск");
        searchButton.addActionListener(e -> applyFilter());
        panel.add(searchButton, gbc);

        gbc.gridx = 3;
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refresh());
        panel.add(refreshButton, gbc);

        return panel;
    }

    private JScrollPane buildTable() {
        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private void refresh() {
        Background.run(
                stockHistoryService::loadHistory,
                loaded -> {
                    allRows = loaded;
                    model.setRowCount(0);
                    for (StockHistoryService.StockMoveRow row : allRows) {
                        model.addRow(new Object[]{
                                row.timestamp(),
                                row.material(),
                                row.qty(),
                                row.moveType(),
                                row.orderId(),
                                row.employee()
                        });
                    }
                },
                error -> Ui.error(this, "Не удалось загрузить историю: " + error.getMessage()));
    }

    private void applyFilter() {
        String query = searchField.getText().trim();
        List<StockHistoryService.StockMoveRow> filtered = stockHistoryService.filterByQuery(allRows, query);
        model.setRowCount(0);
        for (StockHistoryService.StockMoveRow row : filtered) {
            model.addRow(new Object[]{
                    row.timestamp(),
                    row.material(),
                    row.qty(),
                    row.moveType(),
                    row.orderId(),
                    row.employee()
            });
        }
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
