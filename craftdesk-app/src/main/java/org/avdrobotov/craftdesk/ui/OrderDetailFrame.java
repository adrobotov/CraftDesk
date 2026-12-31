package org.avdrobotov.craftdesk.ui;

import org.avdrobotov.craftdesk.logic.order.OrderListService;
import org.avdrobotov.craftdesk.logic.order.OrderStatusMachine;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Окно детальной карточки заказа со статусными переходами.
 */
public class OrderDetailFrame extends JFrame {

    private static final String[] INFO_KEYS = {"№", "Клиент", "Менеджер", "Статус", "Срок", "Сумма", "Заметка"};

    private final int orderId;
    private final OrderListService orderListService = new OrderListService();
    private String latestStatus = "";

    public OrderDetailFrame(int orderId) {
        super("CraftDesk — Заказ");
        this.orderId = orderId;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);
        pack();

        loadAndShow();
    }

    private void loadAndShow() {
        Background.run(
                () -> orderListService.findById(orderId),
                detail -> {
                    if (detail == null) {
                        SwingUtilities.invokeLater(() -> {
                            Ui.error(OrderDetailFrame.this, "Заказ с ID " + orderId + " не найден");
                            dispose();
                        });
                        return;
                    }
                    SwingUtilities.invokeLater(() -> buildUI(detail));
                },
                error -> {
                    SwingUtilities.invokeLater(() -> {
                        Ui.error(OrderDetailFrame.this, "Не удалось загрузить заказ: " + error.getMessage());
                        dispose();
                    });
                });
    }

    private void buildUI(OrderListService.OrderDetailItem detail) {
        this.latestStatus = detail.status();

        JPanel contentPanel = new JPanel(new BorderLayout(10, 10));
        contentPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        contentPanel.add(buildInfoPanel(detail), BorderLayout.NORTH);
        contentPanel.add(buildTransitionsPanel(detail.status()), BorderLayout.CENTER);
        contentPanel.add(buildCloseButton(), BorderLayout.SOUTH);

        setContentPane(contentPanel);
        pack();
        setVisible(true);
    }

    private JPanel buildInfoPanel(OrderListService.OrderDetailItem d) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                new EmptyBorder(0, 0, 10, 0)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 3, 3, 3);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.weightx = 0;

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        for (int i = 0; i < INFO_KEYS.length; i++) {
            JLabel label = new JLabel(INFO_KEYS[i] + ":");
            label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD));
            label.setPreferredSize(new JLabel("XXXXXXXXXXXXXXXXXX").getPreferredSize());
            panel.add(label, gbc);

            gbc.gridx = 2;
            gbc.weightx = 2.0;

            String value = switch (i) {
                case 0 -> String.valueOf(d.orderNo());
                case 1 -> d.clientName();
                case 2 -> d.managerName();
                case 3 -> d.status();
                case 4 -> d.deadline();
                case 5 -> d.total();
                case 6 -> d.note();
                default -> "";
            };

            JLabel valueLabel = new JLabel(value);
            valueLabel.setBorder(new EmptyBorder(0, 4, 0, 0));
            panel.add(valueLabel, gbc);

            gbc.gridx = 0;
            gbc.weightx = 0;
        }

        return panel;
    }

    private JPanel buildTransitionsPanel(String currentStatus) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Статус заказа",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.ABOVE_TOP,
                new java.awt.Font(null, java.awt.Font.BOLD, 12)));

        String[] available = OrderStatusMachine.getAvailableTransitions(currentStatus);
        Map<String, String> labelMap = Map.of(
                OrderStatusMachine.STATUS_IN_PROGRESS, "Начать работу",
                OrderStatusMachine.STATUS_READY, "Готов",
                OrderStatusMachine.STATUS_DONE, "Выполнен",
                OrderStatusMachine.STATUS_CANCELLED, "Отменить"
        );

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        for (String target : available) {
            JButton button = new JButton(labelMap.getOrDefault(target, target));
            String finalTarget = target;
            button.addActionListener(e -> onTransition(finalTarget));
            panel.add(button, gbc);
            gbc.gridx++;
        }

        return panel;
    }

    private void onTransition(String targetStatus) {
        if (!OrderStatusMachine.canTransition(latestStatus, targetStatus)) {
            Ui.error(OrderDetailFrame.this, "Невозможно перейти из '" + latestStatus + "' в '" + targetStatus + "'");
            return;
        }

        String confirmation = null;
        if (OrderStatusMachine.STATUS_CANCELLED.equals(targetStatus)) {
            confirmation = "Отменить заказ?";
        }

        if (confirmation != null && !Ui.confirm(OrderDetailFrame.this, confirmation)) {
            return;
        }

        Supplier<String> statusSupplier = switch (targetStatus) {
            case OrderStatusMachine.STATUS_IN_PROGRESS -> OrderStatusMachine::startWork;
            case OrderStatusMachine.STATUS_READY -> OrderStatusMachine::markReady;
            case OrderStatusMachine.STATUS_DONE -> OrderStatusMachine::markDone;
            case OrderStatusMachine.STATUS_CANCELLED -> OrderStatusMachine::cancel;
            default -> null;
        };

        if (statusSupplier == null) return;

        Background.run(
                () -> {
                    orderListService.updateStatus(orderId, statusSupplier.get());
                    return statusSupplier.get();
                },
                newStatus -> {
                    Ui.info(OrderDetailFrame.this, "Статус изменён на: " + newStatus);
                    dispose();
                    new OrderDetailFrame(orderId).setVisible(true);
                },
                error -> Ui.error(OrderDetailFrame.this, "Не удалось изменить статус: " + error.getMessage()));
    }

    private JPanel buildCloseButton() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton closeButton = new JButton("Закрыть");
        closeButton.addActionListener(e -> dispose());
        panel.add(closeButton);
        return panel;
    }
}
