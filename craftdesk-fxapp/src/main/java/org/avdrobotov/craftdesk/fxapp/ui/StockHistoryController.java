package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import org.avdrobotov.craftdesk.logic.stock.StockHistoryService;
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

/**
 * Контроллер истории складских движений.
 */
public class StockHistoryController {

    @FXML private TableView<StockHistoryService.StockMoveRow> historyTable;
    @FXML private TableColumn<StockHistoryService.StockMoveRow, String> colTimestamp;
    @FXML private TableColumn<StockHistoryService.StockMoveRow, String> colMaterial;
    @FXML private TableColumn<StockHistoryService.StockMoveRow, String> colQty;
    @FXML private TableColumn<StockHistoryService.StockMoveRow, String> colMoveType;
    @FXML private TableColumn<StockHistoryService.StockMoveRow, String> colOrderId;
    @FXML private TableColumn<StockHistoryService.StockMoveRow, String> colEmployee;
    @FXML private TextField searchField;

    private final ObservableList<StockHistoryService.StockMoveRow> allRows = FXCollections.observableArrayList();
    private final ObservableList<StockHistoryService.StockMoveRow> filteredRows = FXCollections.observableArrayList();
    private static final Logger log = LoggerFactory.getLogger(StockHistoryController.class);
    private StockHistoryService stockHistoryService;

    @FXML
    public void initialize() {
        colTimestamp.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().timestamp()));
        colMaterial.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().material()));
        colQty.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().qty()));
        colMoveType.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().moveType()));
        colOrderId.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().orderId()));
        colEmployee.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().employee()));

        historyTable.setItems(filteredRows);
        loadHistory();
        setupSearch();
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterHistory(newVal));
    }

    private void filterHistory(String query) {
        try {
            var filtered = stockHistoryService().filterByQuery(allRows, query);
            filteredRows.setAll(filtered);
        } catch (Exception e) {
            log.error("Failed to filter history", e);
        }
    }

    private void loadHistory() {
        try {
            allRows.setAll(stockHistoryService().loadHistory());
            filterHistory(searchField.getText());
            log.info("Stock history loaded: {} items", allRows.size());
        } catch (Exception e) {
            log.error("Failed to load stock history", e);
            AlertFx.error("Ошибка", "История", e.getMessage());
        }
    }

    private StockHistoryService stockHistoryService() {
        if (stockHistoryService == null) stockHistoryService = new StockHistoryService();
        return stockHistoryService;
    }

    @FXML
    private void onRefresh() {
        loadHistory();
    }

    @FXML
    private void onClose() {
        AlertFx.closeWindow(searchField.getScene());
    }

    /**
     * Открыть экран истории складских движений.
     */
    public static void openScreen(Stage ownerStage) {
        try {
            FXMLLoader loader = new FXMLLoader(StockHistoryController.class.getResource("/view/stock_history.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(StockHistoryController.class.getResource("/css/app.css").toExternalForm());

            Stage stage = new Stage();
            stage.initOwner(ownerStage);
            stage.setTitle("CraftDesk — История складских движений");
            stage.setScene(scene);
            stage.setMinWidth(800);
            stage.setMinHeight(500);
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open stock history", e);
            AlertFx.error("Ошибка", "История", "Не удалось открыть: " + e.getMessage());
        }
    }
}
