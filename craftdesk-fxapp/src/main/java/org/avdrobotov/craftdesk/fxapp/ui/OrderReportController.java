package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.report.OrderReportService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Контроллер отчёта по заказам.
 */
public class OrderReportController {

    @FXML private TableView<OrderReportService.OrderReportRow> ordersTable;
    @FXML private TableColumn<OrderReportService.OrderReportRow, Integer> colNo;
    @FXML private TableColumn<OrderReportService.OrderReportRow, String> colClient;
    @FXML private TableColumn<OrderReportService.OrderReportRow, String> colStatus;
    @FXML private TableColumn<OrderReportService.OrderReportRow, String> colDeadline;
    @FXML private TableColumn<OrderReportService.OrderReportRow, String> colTotal;
    @FXML private TableColumn<OrderReportService.OrderReportRow, String> colCreatedAt;
    @FXML private DatePicker dateFrom;
    @FXML private DatePicker dateTo;
    @FXML private Label countLabel;
    @FXML private Label totalLabel;

    private final ObservableList<OrderReportService.OrderReportRow> reportRows = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(OrderReportController.class);
    private OrderReportService orderReportService;

    @FXML
    public void initialize() {
        colNo.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().orderNo()).asObject());
        colClient.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().clientName()));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().status()));
        colDeadline.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().deadline()));
        colTotal.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().total()));
        colCreatedAt.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().createdAt()));

        ordersTable.setItems(reportRows);
        loadReport();
    }

    private void loadReport() {
        try {
            LocalDate from = dateFrom.getValue();
            LocalDate to = dateTo.getValue();
            OrderReportService.ReportData data = orderReportService().generateReport(from, to);
            reportRows.setAll(data.rows());
            countLabel.setText("Заказов: " + data.count());
            totalLabel.setText("Итого: " + data.grandTotal().toPlainString());
            log.info("Report loaded: {} orders, total {}", data.count(), data.grandTotal());
        } catch (Exception e) {
            log.error("Failed to load order report", e);
            AlertFx.error("Ошибка", "Отчёт", e.getMessage());
        }
    }

    private OrderReportService orderReportService() {
        if (orderReportService == null) orderReportService = new OrderReportService();
        return orderReportService;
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
            for (OrderReportService.OrderReportRow row : reportRows) {
                sb.append(row.orderNo()).append(';')
                  .append(row.clientName()).append(';')
                  .append(row.status()).append(';')
                  .append(row.deadline()).append(';')
                  .append(row.total()).append(';')
                  .append(row.createdAt()).append('\n');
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
