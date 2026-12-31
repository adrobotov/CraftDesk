package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.report.StockReportService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Контроллер отчёта по складу.
 */
public class StockReportController {

    @FXML private TableView<StockReportService.StockReportRow> materialsTable;
    @FXML private TableColumn<StockReportService.StockReportRow, String> colSku;
    @FXML private TableColumn<StockReportService.StockReportRow, String> colName;
    @FXML private TableColumn<StockReportService.StockReportRow, String> colUnit;
    @FXML private TableColumn<StockReportService.StockReportRow, String> colPrice;
    @FXML private TableColumn<StockReportService.StockReportRow, String> colQty;
    @FXML private TableColumn<StockReportService.StockReportRow, String> colValue;
    @FXML private TableColumn<StockReportService.StockReportRow, String> colAlert;
    @FXML private Label totalValueLabel;
    @FXML private Label lowStockLabel;

    private final ObservableList<StockReportService.StockReportRow> reportRows = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(StockReportController.class);
    private StockReportService stockReportService;

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().sku()));
        colName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().name()));
        colUnit.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().unit()));
        colPrice.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().price()));
        colQty.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().qty()));
        colValue.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().value()));
        colAlert.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().alert()));

        materialsTable.setItems(reportRows);
        loadReport();
    }

    private void loadReport() {
        try {
            StockReportService.StockReportData data = stockReportService().generateReport();
            reportRows.setAll(data.rows());
            totalValueLabel.setText("Общая стоимость: " + data.totalValue().toPlainString());
            lowStockLabel.setText("Материалов с низким остатком: " + data.lowStockCount());
            log.info("Stock report loaded: {} items, total value {}", data.rows().size(), data.totalValue());
        } catch (Exception e) {
            log.error("Failed to load stock report", e);
            AlertFx.error("Ошибка", "Отчёт", e.getMessage());
        }
    }

    private StockReportService stockReportService() {
        if (stockReportService == null) stockReportService = new StockReportService();
        return stockReportService;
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
            for (StockReportService.StockReportRow row : reportRows) {
                sb.append(row.sku()).append(';')
                  .append(row.name()).append(';')
                  .append(row.unit()).append(';')
                  .append(row.price()).append(';')
                  .append(row.qty()).append(';')
                  .append(row.value()).append(';')
                  .append(row.alert()).append('\n');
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
