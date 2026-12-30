package org.avdrobotov.craftdesk.ui;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Модальное окно со списком записей справочника (клиенты, материалы).
 * В JavaFX-версии эти данные выводились текстом в Alert — здесь таблица нагляднее.
 */
public class ReferenceDialog extends JDialog {

    /**
     * Данные таблицы: заголовки колонок и строки.
     */
    public static final class TableData {
        private final String[] columns;
        private final ArrayList<Object[]> rows = new ArrayList<>();

        public TableData(String[] columns, int expectedSize) {
            this.columns = columns;
            this.rows.ensureCapacity(expectedSize);
        }

        public String[] columns() {
            return columns;
        }

        public List<Object[]> rows() {
            return rows;
        }
    }

    public ReferenceDialog(Window owner, String title, TableData data) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        DefaultTableModel model = new DefaultTableModel(data.columns(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        data.rows().forEach(model::addRow);

        JTable table = new JTable(model);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        setContentPane(content);

        setSize(760, 420);
        setLocationRelativeTo(owner);
    }

    /**
     * Показать окно со списком (блокирует вызывающий поток до закрытия).
     */
    public static void show(Window owner, String title, TableData data) {
        new ReferenceDialog(owner, title, data).setVisible(true);
    }
}