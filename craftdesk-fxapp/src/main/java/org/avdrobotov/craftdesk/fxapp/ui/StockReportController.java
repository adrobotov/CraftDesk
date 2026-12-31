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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Контроллер отчёта по складу.
 */
public class StockReportController {

    @FXML private TableView<StockReportRow> materialsTable;
    @FXML private TableColumn<StockReportRow, String> colSku;
    @FXML private TableColumn<StockReportRow, String> colName;
    @FXML private TableColumn<StockReportRow, String> colUnit;
    @FXML private TableColumn<StockReportRow, String> colPrice;
    @FXML private TableColumn<StockReportRow, String> colQty;
    @FXML private TableColumn<StockReportRow, String> colValue;
    @FXML private TableColumn<StockReportRow, String> colAlert;
    @FXML private Label totalValueLabel;
    @FXML private Label lowStockLabel;

    private final ObservableList<StockReportRow> reportRows = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(StockReportController.class);
    private static final BigDecimal LOW_STOCK_THRESHOLD = new BigDecimal("10");

    public static class StockReportRow {
        private final String sku;
        private final String name;
        private final String unit;
        private final String price;
        private final String qty;
        private final String value;
        private final String alert;

        public StockReportRow(String sku, String name, String unit,
                              String price, String qty, String value, String alert) {
            this.sku = sku;
            this.name = name;
            this.unit = unit;
            this.price = price;
            this.qty = qty;
            this.value = value;
            this.alert = alert;
        }

        public String getSku() { return sku; }
        public String getName() { return name; }
        public String getUnit() { return unit; }
        public String getPrice() { return price; }
        public String getQty() { return qty; }
        public String getValue() { return value; }
        public String getAlert() { return alert; }
    }

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colUnit.setCellValueFactory(new PropertyValueFactory<>("unit"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colValue.setCellValueFactory(new PropertyValueFactory<>("value"));
        colAlert.setCellValueFactory(new PropertyValueFactory<>("alert"));

        materialsTable.setItems(reportRows);
        loadReport();
    }

    private void loadReport() {
        String sql = """
            SELECT SKU, NAME, UNIT, PRICE, QTY
            FROM MATERIAL
            ORDER BY NAME
            """;

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            BigDecimal grandTotal = BigDecimal.ZERO;
            int lowStockCount = 0;

            reportRows.clear();
            while (rs.next()) {
                BigDecimal price = rs.getBigDecimal("PRICE");
                BigDecimal qty = rs.getBigDecimal("QTY");
                BigDecimal value = price != null && qty != null ? price.multiply(qty) : BigDecimal.ZERO;

                String alert = "OK";
                if (qty != null && qty.compareTo(LOW_STOCK_THRESHOLD) < 0) {
                    alert = "НИЗКИЙ";
                    lowStockCount++;
                }

                reportRows.add(new StockReportRow(
                    rs.getString("SKU"),
                    rs.getString("NAME"),
                    rs.getString("UNIT"),
                    price != null ? price.toPlainString() : "0",
                    qty != null ? qty.toPlainString() : "0",
                    value.toPlainString(),
                    alert
                ));

                grandTotal = grandTotal.add(value);
            }

            totalValueLabel.setText("Общая стоимость: " + grandTotal.toPlainString());
            lowStockLabel.setText("Материалов с низким остатком: " + lowStockCount);
            log.info("Stock report loaded: {} items, total value {}", reportRows.size(), grandTotal);
        } catch (SQLException e) {
            log.error("Failed to load stock report", e);
            AlertFx.error("Ошибка", "Отчёт", e.getMessage());
        }
    }

    @FXML
    private void onRefresh() {
        loadReport();
    }

    @FXML
    private void onExportCsv() {
        try {
            Path file = Files.createTempFile("stock_report_", ".csv");
            StringBuilder sb = new StringBuilder();
            sb.append("SKU;Name;Unit;Price;Qty;Value;Alert\n");
            for (StockReportRow row : reportRows) {
                sb.append(row.getSku()).append(';')
                  .append(row.getName()).append(';')
                  .append(row.getUnit()).append(';')
                  .append(row.getPrice()).append(';')
                  .append(row.getQty()).append(';')
                  .append(row.getValue()).append(';')
                  .append(row.getAlert()).append('\n');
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
        AlertFx.closeWindow(totalValueLabel.getScene());
    }

    /**
     * Открыть отчёт по складу.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(StockReportController.class.getResource("/view/stock_report.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(StockReportController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Отчёт по складу");
            stage.setScene(scene);
            stage.setMinWidth(800);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open stock report", e);
            AlertFx.error("Ошибка", "Отчёт", "Не удалось открыть: " + e.getMessage());
        }
    }
}
