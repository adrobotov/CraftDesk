package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.report.DashboardService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    @FXML private TableView<DashboardService.RecentOrderRow> recentOrdersTable;
    @FXML private TableColumn<DashboardService.RecentOrderRow, Integer> colNo;
    @FXML private TableColumn<DashboardService.RecentOrderRow, String> colClient;
    @FXML private TableColumn<DashboardService.RecentOrderRow, String> colStatus;
    @FXML private TableColumn<DashboardService.RecentOrderRow, String> colDeadline;
    @FXML private TableColumn<DashboardService.RecentOrderRow, String> colTotal;

    private final ObservableList<DashboardService.RecentOrderRow> recentOrders = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);
    private DashboardService dashboardService;

    public void initService(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @FXML
    public void initialize() {
        colNo.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().orderNo()).asObject());
        colClient.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().clientName()));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().status()));
        colDeadline.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().deadline()));
        colTotal.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().total()));

        recentOrdersTable.setItems(recentOrders);
        loadDashboard();
    }

    public void setupKeyBindings() {
        EventHandler<KeyEvent> handler = new EventHandler<KeyEvent>() {
            @Override
            public void handle(KeyEvent e) {
                if (new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN).match(e)) {
                    loadDashboard();
                    e.consume();
                }
            }
        };
        totalOrdersLabel.getScene().getRoot().addEventFilter(KeyEvent.KEY_PRESSED, handler);
    }

    private void loadDashboard() {
        try {
            DashboardService.DashboardData data = dashboardService().generateDashboard();
            DashboardService.KpiData kpis = data.kpis();

            totalOrdersLabel.setText(String.valueOf(kpis.totalOrders()));
            inProgressLabel.setText(String.valueOf(kpis.inProgress()));
            readyLabel.setText(String.valueOf(kpis.ready()));
            doneLabel.setText(String.valueOf(kpis.done()));
            cancelledLabel.setText(String.valueOf(kpis.cancelled()));
            overdueLabel.setText(String.valueOf(kpis.overdue()));
            clientsLabel.setText(String.valueOf(kpis.clients()));
            materialsLabel.setText(String.valueOf(kpis.materials()));

            recentOrders.setAll(data.recentOrders());
        } catch (Exception e) {
            log.error("Failed to load dashboard", e);
        }
    }

    private DashboardService dashboardService() {
        if (dashboardService == null) dashboardService = new DashboardService();
        return dashboardService;
    }

    @FXML
    private void onRefresh() {
        loadDashboard();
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
            ((DashboardController) loader.getController()).setupKeyBindings();
        } catch (Exception e) {
            log.error("Failed to open dashboard", e);
            AlertFx.error("Ошибка", "Дашборд", "Не удалось открыть: " + e.getMessage());
        }
    }
}
