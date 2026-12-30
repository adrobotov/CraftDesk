package org.avdrobotov.workshop;

import org.avdrobotov.workshop.auth.Session;
import org.avdrobotov.workshop.config.DataSourceProvider;
import org.avdrobotov.workshop.util.AlertFx;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Точка входа JavaFX приложения CraftDesk.
 */
public class WorkshopApp extends Application {

    @Override
    public void start(Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());

            stage.setTitle("CraftDesk — Вход");
            stage.setScene(scene);
            stage.setMinWidth(400);
            stage.setMinHeight(350);
            stage.show();
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace();
            AlertFx.info("Ошибка запуска", "Ошибка", "Не удалось загрузить экран входа: " + e.getMessage());
        }
    }

    @Override
    public void stop() {
        DataSourceProvider.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
