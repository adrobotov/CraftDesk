package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Контроллер просмотра истории движений склада.
 */
public class StockHistoryController {

    @FXML private TableView<StockMoveRow> historyTable;
    @FXML private TableColumn<StockMoveRow, String> colTimestamp;
    @FXML private TableColumn<StockMoveRow, String> colMaterial;
    @FXML private TableColumn<StockMoveRow, String> colQty;
    @FXML private TableColumn<StockMoveRow, String> colMoveType;
    @FXML private TableColumn<StockMoveRow, String> colOrderId;
    @FXML private TableColumn<StockMoveRow, String> colEmployee;
    @FXML private TextField searchField;
    @FXML private Label countLabel;

    private final ObservableList<StockMoveRow> allMoves = FXCollections.observableArrayList();
    private final FilteredList<StockMoveRow> filteredMoves = new FilteredList<>(allMoves, p -> true);
    private static final Logger log = LoggerFactory.getLogger(StockHistoryController.class);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    public static class StockMoveRow {
        private final String timestamp;
        private final String material;
        private final String qty;
        private final String moveType;
        private final String orderId;
        private final String employee;

        public StockMoveRow(ResultSet rs) throws SQLException {
            this.timestamp = rs.getTimestamp("MOVED_AT") != null
                ? rs.getTimestamp("MOVED_AT").toLocalDateTime().format(DT_FMT) : "";
            this.material = rs.getString("M_NAME");
            this.qty = rs.getBigDecimal("QTY") != null ? rs.getBigDecimal("QTY").toPlainString() : "0";
            this.moveType = rs.getString("MOVE_TYPE");
            this.orderId = rs.getObject("ORDER_ID", Integer.class) != null
                ? "#" + rs.getInt("ORDER_ID") : "—";
            this.employee = rs.getString("E_NAME");
        }

        public String getTimestamp() { return timestamp; }
        public String getMaterial() { return material; }
        public String getQty() { return qty; }
        public String getMoveType() { return moveType; }
        public String getOrderId() { return orderId; }
        public String getEmployee() { return employee; }
    }

    @FXML
    public void initialize() {
        colTimestamp.setCellValueFactory(new PropertyValueFactory<>("timestamp"));
        colMaterial.setCellValueFactory(new PropertyValueFactory<>("material"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colMoveType.setCellValueFactory(new PropertyValueFactory<>("moveType"));
        colOrderId.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colEmployee.setCellValueFactory(new PropertyValueFactory<>("employee"));

        historyTable.setItems(filteredMoves);
        loadStockHistory();

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredMoves.setPredicate(row -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String lower = newVal.toLowerCase();
                return row.getMaterial().toLowerCase().contains(lower)
                    || row.getOrderId().toLowerCase().contains(lower)
                    || row.getEmployee().toLowerCase().contains(lower);
            });
        });
    }

    private void loadStockHistory() {
        String sql = """
            SELECT sm.MOVED_AT, m.NAME AS M_NAME, sm.QTY, sm.MOVE_TYPE,
                   sm.ORDER_ID, e.FULL_NAME AS E_NAME
            FROM STOCK_MOVE sm
            JOIN MATERIAL m ON sm.MATERIAL_ID = m.ID
            LEFT JOIN EMPLOYEE e ON sm.EMPLOYEE_ID = e.ID
            ORDER BY sm.MOVED_AT DESC
            """;

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            allMoves.clear();
            while (rs.next()) {
                allMoves.add(new StockMoveRow(rs));
            }
            countLabel.setText("Записей: " + allMoves.size());
            log.info("Loaded {} stock move entries", allMoves.size());
        } catch (SQLException e) {
            log.error("Failed to load stock history", e);
            AlertFx.error("Ошибка", "История склада", e.getMessage());
        }
    }

    @FXML
    private void onRefresh() {
        loadStockHistory();
    }

    @FXML
    private void onClose() {
        Stage stage = (Stage) searchField.getScene().getWindow();
        stage.close();
    }

    /**
     * Открыть экран истории склада.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(StockHistoryController.class.getResource("/view/stock_history.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(StockHistoryController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — История склада");
            stage.setScene(scene);
            stage.setMinWidth(800);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open stock history screen", e);
            AlertFx.error("Ошибка", "История", "Не удалось открыть: " + e.getMessage());
        }
    }
}
