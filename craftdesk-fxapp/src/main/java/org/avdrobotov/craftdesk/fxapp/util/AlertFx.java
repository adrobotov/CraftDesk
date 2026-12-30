package org.avdrobotov.craftdesk.fxapp.util;

import javafx.scene.control.Alert;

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
}
