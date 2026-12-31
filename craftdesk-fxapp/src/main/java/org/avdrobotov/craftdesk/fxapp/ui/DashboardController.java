package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.config.DataSourceProvider;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.event.EventHandler;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Контроллер дашборда с KPI.
 */
public class DashboardController {

    @FXML private Label totalOrdersLabel;
    @FXML private Label inProgressLabel;
    @FXML private Label readyLabel;
    @FXML private Label overdueLabel;
    @FXML private Label doneLabel;
    @FXML private Label cancelledLabel;
    @FXML private Label clientsLabel;
    @FXML private Label materialsLabel;

    @FXML private TableView<KpiRow> recentOrdersTable;
    @FXML private TableColumn<KpiRow, Integer> colNo;
    @FXML private TableColumn<KpiRow, String> colClient;
    @FXML private TableColumn<KpiRow, String> colStatus;
    @FXML private TableColumn<KpiRow, String> colDeadline;
    @FXML private TableColumn<KpiRow, String> colTotal;

    private final ObservableList<KpiRow> recentOrders = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static class KpiRow {
        private final int orderNo;
        private final String clientName;
        private final String status;
        private final String deadline;
        private final String total;

        public KpiRow(int orderNo, String clientName, String status, String deadline, String total) {
            this.orderNo = orderNo;
            this.clientName = clientName;
            this.status = status;
            this.deadline = deadline;
            this.total = total;
        }

        public int getOrderNo() { return orderNo; }
        public String getClientName() { return clientName; }
        public String getStatus() { return status; }
        public String getDeadline() { return deadline; }
        public String getTotal() { return total; }
    }

    @FXML
    public void initialize() {
        colNo.setCellValueFactory(new PropertyValueFactory<>("orderNo"));
        colClient.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colDeadline.setCellValueFactory(new PropertyValueFactory<>("deadline"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        recentOrdersTable.setItems(recentOrders);
        loadKpis();
        loadRecentOrders();
        setupKeyBindings();
    }

    private void setupKeyBindings() {
        EventHandler<KeyEvent> handler = new EventHandler<KeyEvent>() {
            @Override
            public void handle(KeyEvent e) {
                if (new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN).match(e)) {
                    loadKpis();
                    loadRecentOrders();
                    e.consume();
                }
            }
        };
        totalOrdersLabel.getScene().getRoot().addEventFilter(KeyEvent.KEY_PRESSED, handler);
    }

    private void loadKpis() {
        try (var conn = DataSourceProvider.get().getConnection()) {
            // Total orders
            totalOrdersLabel.setText(count(conn, "SELECT COUNT(*) FROM ORDERS"));
            // In progress
            inProgressLabel.setText(count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'IN_PROGRESS'"));
            // Ready
            readyLabel.setText(count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'READY'"));
            // Done
            doneLabel.setText(count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'DONE'"));
            // Cancelled
            cancelledLabel.setText(count(conn, "SELECT COUNT(*) FROM ORDERS WHERE STATUS = 'CANCELLED'"));
            // Overdue
            overdueLabel.setText(count(conn,
                "SELECT COUNT(*) FROM ORDERS WHERE DEADLINE < CURRENT_DATE AND STATUS NOT IN ('DONE', 'CANCELLED')"));
            // Clients
            clientsLabel.setText(count(conn, "SELECT COUNT(*) FROM CLIENT"));
            // Materials
            materialsLabel.setText(count(conn, "SELECT COUNT(*) FROM MATERIAL"));
        } catch (SQLException e) {
            log.error("Failed to load KPIs", e);
        }
    }

    private String count(Connection conn, String sql) throws SQLException {
        try (var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {
            if (rs.next()) return String.valueOf(rs.getInt(1));
        }
        return "0";
    }

    private void loadRecentOrders() {
        recentOrders.clear();
        String sql = """
            SELECT o.ORDER_NO, c.NAME AS CLIENT_NAME, o.STATUS,
                   o.DEADLINE, o.TOTAL
            FROM ORDERS o
            JOIN CLIENT c ON o.CLIENT_ID = c.ID
            ORDER BY o.ORDER_NO DESC
            LIMIT 10
            """;

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            while (rs.next()) {
                recentOrders.add(new KpiRow(
                    rs.getInt("ORDER_NO"),
                    rs.getString("CLIENT_NAME"),
                    rs.getString("STATUS"),
                    rs.getDate("DEADLINE") != null ? rs.getDate("DEADLINE").toLocalDate().format(DF) : "—",
                    rs.getBigDecimal("TOTAL") != null ? rs.getBigDecimal("TOTAL").toPlainString() : "0"
                ));
            }
        } catch (SQLException e) {
            log.error("Failed to load recent orders", e);
        }
    }

    @FXML
    private void onRefresh() {
        loadKpis();
        loadRecentOrders();
    }

    @FXML
    private void onClose() {
        AlertFx.closeWindow(totalOrdersLabel.getScene());
    }

    /**
     * Открыть дашборд.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(DashboardController.class.getResource("/view/dashboard.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(DashboardController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Дашборд");
            stage.setScene(scene);
            stage.setMinWidth(900);
            stage.setMinHeight(500);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open dashboard", e);
            AlertFx.error("Ошибка", "Дашборд", "Не удалось открыть: " + e.getMessage());
        }
    }
}
