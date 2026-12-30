package org.avdrobotov.craftdesk;

import org.avdrobotov.craftdesk.ui.LoginDialog;
import org.avdrobotov.craftdesk.data.config.DataSourceProvider;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Точка входа Swing-клиента CraftDesk.
 *
 * GUI построен на javax.swing (модуль java.desktop) и не использует JavaFX:
 * ни одного FXML-ресурса и ни одного класса из javafx.*.
 * Слой данных (config/dao/service/model/auth) переиспользуется общим с
 * JavaFX-клиентом, так как от JavaFX не зависит.
 */
public final class CraftDeskApp {

    private CraftDeskApp() {}

    public static void main(String[] args) {
        // Пул соединений закрывается при завершении JVM (в том числе по System.exit)
        Runtime.getRuntime().addShutdownHook(new Thread(DataSourceProvider::close, "craftdesk-ds-close"));

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // остаётся кроссплатформенная LookAndFeel
            }
            new LoginDialog(null).setVisible(true);
        });
    }
}