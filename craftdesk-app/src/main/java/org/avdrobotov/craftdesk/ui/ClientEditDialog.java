package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.client.ClientListService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Диалог создания / изменения клиента.
 */
public class ClientEditDialog extends JDialog {

    private boolean saved = false;

    private final JTextField nameField = new JTextField(20);
    private final JTextField phoneField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextArea noteArea = new JTextArea(4, 20);

    private final Integer clientId;
    private final ClientListService clientListService = new ClientListService();

    /**
     * Создать диалог для нового клиента.
     */
    public ClientEditDialog(java.awt.Window owner) {
        this(owner, -1, "", "", "", "");
    }

    /**
     * Создать диалог для изменения существующего клиента.
     */
    public ClientEditDialog(java.awt.Window owner, int id, String name, String phone, String email, String note) {
        super(owner, "CraftDesk — Клиент", ModalityType.APPLICATION_MODAL);
        this.clientId = (id >= 0) ? id : null;

        nameField.setText(name);
        phoneField.setText(phone);
        emailField.setText(email);
        noteArea.setText(note);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContent());

        pack();
        setLocationRelativeTo(owner);
    }

    public boolean isSaved() {
        return saved;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel fields = new JPanel(new GridLayout(4, 2, 0, 8));
        fields.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        fields.add(new JLabel("Название:"));
        fields.add(nameField);

        fields.add(new JLabel("Телефон:"));
        fields.add(phoneField);

        fields.add(new JLabel("Email:"));
        fields.add(emailField);

        fields.add(new JLabel("Заметка:"));
        fields.add(new JScrollPane(noteArea));

        content.add(fields, BorderLayout.CENTER);
        content.add(buildButtons(), BorderLayout.SOUTH);

        return content;
    }

    private JPanel buildButtons() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton saveButton = new JButton("Сохранить");
        saveButton.addActionListener(e -> onSave());
        panel.add(saveButton);

        JButton cancelButton = new JButton("Отмена");
        cancelButton.addActionListener(e -> dispose());
        panel.add(cancelButton);

        return panel;
    }

    private void onSave() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String note = noteArea.getText().trim();

        if (name.isEmpty()) {
            Ui.error(this, "Название клиента не может быть пустым");
            return;
        }

        String finalPhone = phone.isEmpty() ? null : phone;
        String finalEmail = email.isEmpty() ? null : email;
        String finalNote = note.isEmpty() ? null : note;

        Background.run(
                () -> {
                    if (clientId != null) {
                        clientListService.update(clientId, name, finalPhone, finalEmail, finalNote);
                    } else {
                        clientListService.save(name, finalPhone, finalEmail, finalNote);
                    }
                    return null;
                },
                ignored -> {
                    saved = true;
                    dispose();
                },
                error -> Ui.error(this, "Не удалось сохранить клиента: " + error.getMessage()));
    }
}
