package org.avdrobotov.craftdesk.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/**
 * Диалог поступления материалов на склад.
 * В разработке — заглушка с сообщением.
 */
public class StockIncomeDialog extends JDialog {

    public StockIncomeDialog(java.awt.Window owner) {
        super(owner, "CraftDesk — Поступление", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel messageLabel = new JLabel("В разработке");
        messageLabel.setHorizontalAlignment(JLabel.CENTER);
        content.add(messageLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancelButton = new JButton("Закрыть");
        cancelButton.addActionListener(e -> dispose());
        buttons.add(cancelButton);
        content.add(buttons, BorderLayout.SOUTH);

        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
    }
}
