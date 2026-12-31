package org.avdrobotov.craftdesk.fxapp.util;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/**
 * Утилита для показа диалогов JavaFX.
 */
public final class AlertFx {

    private AlertFx() {}

    /**
     * Показать информационное сообщение.
     */
    public static void info(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /**
     * Показать предупреждение.
     */
    public static void warning(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /**
     * Показать ошибку.
     */
    public static void error(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /**
     * Показать ошибку с exception.
     */
    public static void error(String title, Throwable ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText("Произошла ошибка");
        alert.setContentText(ex.getMessage());
        alert.showAndWait();
    }

    /**
     * Показать подтверждение с Yes/No.
     */
    public static boolean confirm(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        return alert.showAndWait().map(r -> r == ButtonType.OK).orElse(false);
    }

    /**
     * Безопасно закрыть окно.
     */
    public static void closeWindow(Object sceneOwner) {
        Platform.runLater(() -> {
            if (sceneOwner instanceof javafx.scene.Scene s && s.getWindow() != null) {
                s.getWindow().hide();
            }
        });
    }
}
