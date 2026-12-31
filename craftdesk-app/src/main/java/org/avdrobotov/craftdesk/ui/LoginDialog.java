package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.data.auth.AuthService;
import org.avdrobotov.craftdesk.data.auth.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Диалог входа в систему (аналог login.fxml + LoginController).
 */
public class LoginDialog extends JDialog {

    private final JTextField loginField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton loginButton = new JButton("Войти");

    /** Признак открытого главного окна: нужен, чтобы не-"войти" завершал приложение. */
    private boolean ordersOpened;

    public LoginDialog(Frame owner) {
        super(owner, "CraftDesk — Вход", true);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        // EDT не является daemon-потоком: без явного выхода процесс остался бы жив
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (!ordersOpened) {
                    System.exit(0);
                }
            }
        });

        add(buildForm(), BorderLayout.CENTER);
        add(buildButtons(), BorderLayout.SOUTH);

        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(e -> onLogin());

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private JPanel buildForm() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        panel.add(new JLabel("CraftDesk — система учёта мастерской"), c);

        c.gridx = 0;
        c.gridy = 1;
        c.gridwidth = 1;
        panel.add(new JLabel("Логин"), c);
        c.gridx = 1;
        panel.add(loginField, c);

        c.gridx = 0;
        c.gridy = 2;
        panel.add(new JLabel("Пароль"), c);
        c.gridx = 1;
        panel.add(passwordField, c);

        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        errorLabel.setForeground(Color.RED);
        panel.add(errorLabel, c);

        return panel;
    }

    private JPanel buildButtons() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(4, 20, 12, 20));
        panel.add(loginButton, BorderLayout.EAST);
        return panel;
    }

    private void onLogin() {
        String login = loginField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (login.isBlank() || password.isBlank()) {
            errorLabel.setText("Введите логин и пароль");
            return;
        }

        loginButton.setEnabled(false);
        errorLabel.setText(" ");

        Background.run(
                () -> new AuthService().authenticate(login, password),
                session -> SwingUtilities.invokeLater(() -> {
                    if (session.isEmpty()) {
                        errorLabel.setText("Неверный логин или пароль");
                        loginButton.setEnabled(true);
                        passwordField.setText("");
                        passwordField.requestFocus();
                        return;
                    }
                    openOrders(session.get());
                }),
                error -> {
                    errorLabel.setText("Ошибка: " + error.getMessage());
                    loginButton.setEnabled(true);
                });
    }

    private void openOrders(Session session) {
        ordersOpened = true;
        dispose();
        new OrdersFrame(session).setVisible(true);
    }
}