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
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Контроллер просмотра журнала аудита.
 */
public class AuditLogController {

    @FXML private TableView<AuditRow> auditTable;
    @FXML private TableColumn<AuditRow, String> colTimestamp;
    @FXML private TableColumn<AuditRow, String> colUser;
    @FXML private TableColumn<AuditRow, String> colTable;
    @FXML private TableColumn<AuditRow, String> colAction;
    @FXML private TableColumn<AuditRow, String> colRecordId;
    @FXML private TableColumn<AuditRow, String> colDetails;
    @FXML private TextField searchField;
    @FXML private Label countLabel;

    private final ObservableList<AuditRow> allAudits = FXCollections.observableArrayList();
    private final FilteredList<AuditRow> filteredAudits = new FilteredList<>(allAudits, p -> true);
    private static final Logger log = LoggerFactory.getLogger(AuditLogController.class);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    public static class AuditRow {
        private final String timestamp;
        private final String userName;
        private final String tableName;
        private final String action;
        private final String recordId;
        private final String details;

        public AuditRow(ResultSet rs) throws SQLException {
            this.timestamp = rs.getTimestamp("TS") != null ? rs.getTimestamp("TS").toLocalDateTime().format(DT_FMT) : "";
            this.userName = rs.getString("USER_NAME");
            this.tableName = rs.getString("TABLE_NAME");
            this.action = rs.getString("ACTION");
            this.recordId = String.valueOf(rs.getInt("RECORD_ID"));
            this.details = rs.getString("DETAILS");
        }

        public String getTimestamp() { return timestamp; }
        public String getUserName() { return userName; }
        public String getTableName() { return tableName; }
        public String getAction() { return action; }
        public String getRecordId() { return recordId; }
        public String getDetails() { return details; }
    }

    @FXML
    public void initialize() {
        colTimestamp.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTimestamp()));
        colUser.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getUserName()));
        colTable.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTableName()));
        colAction.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getAction()));
        colRecordId.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getRecordId()));
        colDetails.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDetails()));

        auditTable.setItems(filteredAudits);
        loadAuditLog();

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredAudits.setPredicate(row -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String lower = newVal.toLowerCase();
                return row.getUserName().toLowerCase().contains(lower)
                    || row.getTableName().toLowerCase().contains(lower)
                    || row.getAction().toLowerCase().contains(lower)
                    || row.getDetails().toLowerCase().contains(lower);
            });
        });
    }

    private void loadAuditLog() {
        String sql = "SELECT TS, USER_NAME, TABLE_NAME, ACTION, RECORD_ID, DETAILS " +
                     "FROM AUDIT_LOG ORDER BY TS DESC";

        try (var conn = DataSourceProvider.get().getConnection();
             var stmt = conn.prepareStatement(sql);
             var rs = stmt.executeQuery()) {

            allAudits.clear();
            while (rs.next()) {
                allAudits.add(new AuditRow(rs));
            }
            countLabel.setText("Записей: " + allAudits.size());
            log.info("Loaded {} audit log entries", allAudits.size());
        } catch (SQLException e) {
            log.error("Failed to load audit log", e);
            AlertFx.error("Ошибка", "Аудит", e.getMessage());
        }
    }

    @FXML
    private void onRefresh() {
        loadAuditLog();
    }

    @FXML
    private void onClose() {
        AlertFx.closeWindow(searchField.getScene());
    }

    /**
     * Открыть экран журнала аудита.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(AuditLogController.class.getResource("/view/audit_log.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(AuditLogController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Журнал аудита");
            stage.setScene(scene);
            stage.setMinWidth(800);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open audit log screen", e);
            AlertFx.error("Ошибка", "Аудит", "Не удалось открыть: " + e.getMessage());
        }
    }
}
