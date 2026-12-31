package org.avdrobotov.craftdesk.fxapp.ui;

import org.avdrobotov.craftdesk.data.auth.AuthService;
import org.avdrobotov.craftdesk.data.auth.Session;
import org.avdrobotov.craftdesk.fxapp.util.AlertFx;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Контроллер экрана входа.
 */
public class LoginController {

    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label errorLabel;

    private AuthService authService;
    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    @FXML
    public void initialize() {
        loginField.requestFocus();
    }

    @FXML
    private void onLogin() {
        String login = loginField.getText().trim();
        String password = passwordField.getText().trim();

        if (login.isBlank() || password.isBlank()) {
            errorLabel.setText("Введите логин и пароль");
            return;
        }

        try {
            if (authService == null) authService = new AuthService();
            var session = authService.authenticate(login, password);
            if (session.isPresent()) {
                openOrdersWindow(session.get());
            } else {
                errorLabel.setText("Неверный логин или пароль");
            }
        } catch (Exception e) {
            errorLabel.setText("Ошибка: " + e.getMessage());
        }
    }

    private void openOrdersWindow(Session session) {
        try {
            var resource = getClass().getResource("/view/orders.fxml");
            if (resource == null) {
                AlertFx.error("Ошибка", "Загрузка заказов", "orders.fxml not found in classpath");
                return;
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();

            OrdersController controller = loader.getController();
            controller.initSession(session);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());

            javafx.application.Platform.runLater(() -> {
                Stage stage = (Stage) loginButton.getScene().getWindow();
                stage.setTitle("CraftDesk — Заказы");
                stage.setScene(scene);
                stage.show();
            });
        } catch (Exception e) {
            log.error("Failed to load orders.fxml", e);
            e.printStackTrace();
            StringBuilder sb = new StringBuilder();
            Throwable cause = e;
            while (cause != null) {
                sb.append(cause.getClass().getName());
                if (cause.getMessage() != null) {
                    sb.append(": ").append(cause.getMessage());
                }
                cause = cause.getCause();
                if (cause != null) sb.append(" -> ");
            }
            AlertFx.error("Ошибка", "Загрузка заказов", sb.toString());
        }
    }
}
