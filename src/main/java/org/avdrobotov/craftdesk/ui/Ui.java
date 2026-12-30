package org.avdrobotov.craftdesk.ui;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * Диалоги сообщений Swing-клиента (аналог AlertFx из JavaFX-версии).
 */
public final class Ui {

    private Ui() {}

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "CraftDesk", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "CraftDesk",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }
}