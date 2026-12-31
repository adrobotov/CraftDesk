package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.dao.StageDao;
import org.avdrobotov.craftdesk.data.model.OrderStage;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.stage.StageStatusMachine;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Контроллер управления стадиями заказа.
 */
public class OrderStagesController {

    @FXML private TableView<StageRow> stagesTable;
    @FXML private TableColumn<StageRow, Integer> colPosition;
    @FXML private TableColumn<StageRow, String> colName;
    @FXML private TableColumn<StageRow, String> colStatus;
    @FXML private TableColumn<StageRow, String> colStartedAt;
    @FXML private TableColumn<StageRow, String> colFinishedAt;
    @FXML private TableColumn<StageRow, Void> colActions;
    @FXML private Label orderNoLabel;

    private final ObservableList<StageRow> stageRows = FXCollections.observableArrayList();
    private int orderId;
    private StageDao stageDao;
    private static final Logger log = LoggerFactory.getLogger(OrderStagesController.class);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static class StageRow {
        private final int id;
        private final int position;
        private final String name;
        private final String status;
        private final String startedAt;
        private final String finishedAt;

        public StageRow(OrderStage stage) {
            this.id = stage.id();
            this.position = stage.position();
            this.name = stage.name();
            this.status = stage.status();
            this.startedAt = stage.startedAt() != null ? stage.startedAt().format(DT_FMT) : "—";
            this.finishedAt = stage.finishedAt() != null ? stage.finishedAt().format(DT_FMT) : "—";
        }

        public int getId() { return id; }
        public int getPosition() { return position; }
        public String getName() { return name; }
        public String getStatus() { return status; }
        public String getStartedAt() { return startedAt; }
        public String getFinishedAt() { return finishedAt; }
    }

    @FXML
    public void initialize() {
        colPosition.setCellValueFactory(cellData -> new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getPosition()).asObject());
        colName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));
        colStartedAt.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStartedAt()));
        colFinishedAt.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getFinishedAt()));

        // Action column with status buttons
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button startBtn = new Button("▶");
            private final Button doneBtn = new Button("✓");

            {
                startBtn.setStyle("-fx-background-color: #0f3460; -fx-text-fill: white; -fx-padding: 2 8; -fx-cursor: hand;");
                startBtn.setOnAction(e -> onStart(getTableRow().getItem()));
                doneBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-padding: 2 8; -fx-cursor: hand;");
                doneBtn.setOnAction(e -> onDone(getTableRow().getItem()));

                HBox hbox = new HBox(5, startBtn, doneBtn);
                hbox.setStyle("-fx-alignment: center;");
                setGraphic(hbox);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : getGraphic());
            }
        });

        stagesTable.setItems(stageRows);
    }

    private StageDao stageDao() {
        if (stageDao == null) stageDao = new StageDao();
        return stageDao;
    }

    public void initOrder(int orderId, int orderNo) {
        this.orderId = orderId;
        orderNoLabel.setText("#" + orderNo);
        loadStages();
    }

    private void loadStages() {
        try {
            List<OrderStage> stages = stageDao().findByOrderId(orderId);
            stageRows.clear();
            stageRows.addAll(stages.stream().map(StageRow::new).toList());
            log.info("Loaded {} stages for order: {}", stages.size(), orderId);
        } catch (SQLException e) {
            log.error("Failed to load stages", e);
            AlertFx.error("Ошибка", "Стадии", e.getMessage());
        }
    }

    @FXML
    private void onAddStage() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/stage_edit.fxml"));
            Parent root = loader.load();

            StageEditController controller = loader.getController();
            controller.initNew(orderId, getNextPosition());

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(orderNoLabel.getScene().getWindow());
            stage.setTitle("Добавить стадию");
            stage.setScene(scene);
            stage.setMinWidth(350);
            stage.showAndWait();

            loadStages();
        } catch (Exception e) {
            log.error("Failed to open stage edit dialog", e);
            AlertFx.error("Ошибка", "Диалог", "Не удалось открыть: " + e.getMessage());
        }
    }

    private int getNextPosition() {
        return stageRows.isEmpty() ? 1 : stageRows.stream().mapToInt(StageRow::getPosition).max().orElse(0) + 1;
    }

    private void onStart(StageRow row) {
        if (!StageStatusMachine.canTransition(row.getStatus(), StageStatusMachine.STATUS_ACTIVE)) {
            AlertFx.info("Ошибка", "Стадия", "Можно начать только стадию со статусом WAITING");
            return;
        }
        try {
            stageDao().updateStatus(row.getId(), StageStatusMachine.STATUS_ACTIVE);
            loadStages();
            log.info("Stage started: id={}, name={}", row.getId(), row.getName());
        } catch (SQLException e) {
            log.error("Failed to start stage", e);
            AlertFx.error("Ошибка", "Стадия", e.getMessage());
        }
    }

    private void onDone(StageRow row) {
        if (!StageStatusMachine.canTransition(row.getStatus(), StageStatusMachine.STATUS_DONE)) {
            AlertFx.info("Ошибка", "Стадия", "Можно завершить только стадию со статусом ACTIVE");
            return;
        }
        try {
            stageDao().updateStatus(row.getId(), StageStatusMachine.STATUS_DONE);
            loadStages();
            log.info("Stage done: id={}, name={}", row.getId(), row.getName());
        } catch (SQLException e) {
            log.error("Failed to complete stage", e);
            AlertFx.error("Ошибка", "Стадия", e.getMessage());
        }
    }

    @FXML
    private void onClose() {
        javafx.application.Platform.runLater(() -> {
            Stage stage = (Stage) orderNoLabel.getScene().getWindow();
            stage.close();
        });
    }

    /**
     * Открыть экран стадий заказа.
     */
    public static void openStages(Stage ownerStage, int orderId, int orderNo) {
        try {
            FXMLLoader loader = new FXMLLoader(OrderStagesController.class.getResource("/view/order_stages.fxml"));
            Parent root = loader.load();

            OrderStagesController controller = loader.getController();
            controller.initOrder(orderId, orderNo);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(OrderStagesController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — Стадии заказа #" + orderNo);
            stage.setScene(scene);
            stage.setMinWidth(700);
            stage.setMinHeight(400);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open stages screen", e);
            AlertFx.error("Ошибка", "Стадии", "Не удалось открыть: " + e.getMessage());
        }
    }
}
