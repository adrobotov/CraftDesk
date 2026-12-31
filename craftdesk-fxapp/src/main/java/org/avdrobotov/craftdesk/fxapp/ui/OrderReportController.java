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
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Контроллер отчёта по заказам.
 */
public class OrderReportController {

    @FXML private TableView<OrderReportRow> ordersTable;
    @FXML private TableColumn<OrderReportRow, Integer> colNo;
    @FXML private TableColumn<OrderReportRow, String> colClient;
    @FXML private TableColumn<OrderReportRow, String> colStatus;
    @FXML private TableColumn<OrderReportRow, String> colDeadline;
    @FXML private TableColumn<OrderReportRow, String> colTotal;
    @FXML private TableColumn<OrderReportRow, String> colCreatedAt;
    @FXML private DatePicker dateFrom;
    @FXML private DatePicker dateTo;
    @FXML private Label countLabel;
    @FXML private Label totalLabel;

    private final ObservableList<OrderReportRow> reportRows = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(OrderReportController.class);
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static class OrderReportRow {
        private final int orderNo;
        private final String clientName;
        private final String status;
        private final String deadline;
        private final String total;
        private final String createdAt;

        public OrderReportRow(int orderNo, String clientName, String status,
                              String deadline, String total, String createdAt) {
            this.orderNo = orderNo;
            this.clientName = clientName;
            this.status = status;
            this.deadline = deadline;
            this.total = total;
            this.createdAt = createdAt;
        }

        public int getOrderNo() { return orderNo; }
        public String getClientName() { return clientName; }
        public String getStatus() { return status; }
        public String getDeadline() { return deadline; }
        public String getTotal() { return total; }
        public String getCreatedAt() { return createdAt; }
    }

    @FXML
    public void initialize() {
        colNo.setCellValueFactory(new PropertyValueFactory<>("orderNo"));
        colClient.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colDeadline.setCellValueFactory(new PropertyValueFactory<>("deadline"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colCreatedAt.setCellValueFactory(new PropertyValueFactory<>("createdAt"));

        ordersTable.setItems(reportRows);
        loadReport();
    }

    private void loadReport() {
        String sql = """
            SELECT o.ORDER_NO, c.NAME AS CLIENT_NAME, o.STATUS,
                   o.DEADLINE, o.TOTAL, o.CREATED_AT
            FROM ORDERS o
            JOIN CLIENT c ON o.CLIENT_ID = c.ID
            """;

        boolean hasFilter = false;
        if (dateFrom.getValue() != null) {
            sql += " WHERE o.CREATED_AT >= ?";
            hasFilter = true;
        }
        if (dateTo.getValue() != null) {
            if (hasFilter) sql += " AND ";
            else sql += " WHERE ";
            sql += "o.CREATED_AT <= ?";
        }
        sql += " ORDER BY o.ORDER_NO DESC";

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql)) {

            int paramIndex = 1;
            if (dateFrom.getValue() != null) {
                stmt.setDate(paramIndex++, Date.valueOf(dateFrom.getValue()));
            }
            if (dateTo.getValue() != null) {
                stmt.setDate(paramIndex++, Date.valueOf(dateTo.getValue().plusDays(1)));
            }

            BigDecimal grandTotal = BigDecimal.ZERO;
            int count = 0;

            try (var rs = stmt.executeQuery()) {
                reportRows.clear();
                while (rs.next()) {
                    String totalStr = rs.getBigDecimal("TOTAL") != null
                        ? rs.getBigDecimal("TOTAL").toPlainString() : "0";
                    String createdStr = rs.getTimestamp("CREATED_AT") != null
                        ? rs.getTimestamp("CREATED_AT").toLocalDateTime().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                        : "—";

                    reportRows.add(new OrderReportRow(
                        rs.getInt("ORDER_NO"),
                        rs.getString("CLIENT_NAME"),
                        rs.getString("STATUS"),
                        rs.getDate("DEADLINE") != null ? rs.getDate("DEADLINE").toLocalDate().format(DF) : "—",
                        totalStr,
                        createdStr
                    ));

                    grandTotal = grandTotal.add(rs.getBigDecimal("TOTAL") != null ? rs.getBigDecimal("TOTAL") : BigDecimal.ZERO);
                    count++;
                }
            }

            countLabel.setText("Заказов: " + count);
            totalLabel.setText("Итого: " + grandTotal.toPlainString());
            log.info("Report loaded: {} orders, total {}", count, grandTotal);
        } catch (SQLException e) {
            log.error("Failed to load order report", e);
            AlertFx.error("Ошибка", "Отчёт", e.getMessage());
        }
    }

    @FXML
    private void onRefresh() {
        dateFrom.setValue(null);
        dateTo.setValue(null);
        loadReport();
    }

    @FXML
    private void onFilter() {
        loadReport();
    }

    @FXML
    private void onExportCsv() {
        try {
            Path file = Files.createTempFile("order_report_", ".csv");
            StringBuilder sb = new StringBuilder();
            sb.append("OrderNo;Client;Status;Deadline;Total;CreatedAt\n");
            for (OrderReportRow row : reportRows) {
                sb.append(row.getOrderNo()).append(';')
                  .append(row.getClientName()).append(';')
                  .append(row.getStatus()).append(';')
                  .append(row.getDeadline()).append(';')
                  .append(row.getTotal()).append(';')
                  .append(row.getCreatedAt()).append('\n');
            }
            Files.writeString(file, sb.toString());
            AlertFx.info("Экспорт", "CSV", "Отчёт сохранён в:\n" + file);
        } catch (IOException e) {
            log.error("Failed to export CSV", e);
            AlertFx.error("Ошибка", "Экспорт", "Не удалось сохранить: " + e.getMessage());
        }
    }

    @FXML
    private void onClose() {
        AlertFx.closeWindow(countLabel.getScene());
    }

    /**
     * Открыть отчёт по заказам.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(OrderReportController.class.getResource("/view/order_report.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(OrderReportController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Отчёт по заказам");
            stage.setScene(scene);
            stage.setMinWidth(800);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open order report", e);
            AlertFx.error("Ошибка", "Отчёт", "Не удалось открыть: " + e.getMessage());
        }
    }
}
