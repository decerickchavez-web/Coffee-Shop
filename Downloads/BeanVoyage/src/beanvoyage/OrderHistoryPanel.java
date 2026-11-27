/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 9 of 10: OrderHistoryPanel.java
 * Order history and void, kitchen display, employees and settings.
 * Classes in this file: OrderHistoryPanel, EmployeesPanel, SettingsPanel
 */
package beanvoyage;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.filechooser.*;
import javax.swing.table.*;

// ===== OrderHistoryPanel =====

/** Every order ever made, with details and the manager-only void action. */
public class OrderHistoryPanel extends JPanel {

    private final OrderService orderService;
    private final User currentUser;

    private final List<Order> orders = new ArrayList<>();

    private final JTextField fromField = Components.field();
    private final JTextField toField = Components.field();
    private final JComboBox<String> statusBox = new JComboBox<>(
            new String[]{"All", "Pending", "Preparing", "Ready", "Completed", "Void"});

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Order #", "Date & time", "Customer", "Cashier", "Type", "Status", "Payment", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public OrderHistoryPanel(OrderService orderService, User currentUser) {
        this.orderService = orderService;
        this.currentUser = currentUser;

        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        fromField.setText(ReportService.firstDayOfMonth());
        toField.setText(ReportService.today());
        fromField.setPreferredSize(new Dimension(110, 32));
        toField.setPreferredSize(new Dimension(110, 32));

        add(createFilters(), BorderLayout.NORTH);
        add(createTable(), BorderLayout.CENTER);

        refresh();
    }

    private JPanel createFilters() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);

        row.add(Components.label("From", Theme.FONT_BODY, Theme.TEXT_DARK));
        row.add(fromField);
        row.add(Components.label("To", Theme.FONT_BODY, Theme.TEXT_DARK));
        row.add(toField);

        statusBox.setFont(Theme.FONT_BODY);
        row.add(Components.label("Status", Theme.FONT_BODY, Theme.TEXT_DARK));
        row.add(statusBox);

        RoundedButton search = new RoundedButton("Search");
        search.addActionListener(e -> refresh());
        row.add(search);

        RoundedButton details = new RoundedButton("View details",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        details.addActionListener(e -> showDetails());
        row.add(details);

        if (currentUser.isManager()) {
            RoundedButton voidOrder = new RoundedButton("Void order",
                    Theme.DANGER, new Color(0x8E1B12), 10);
            voidOrder.addActionListener(e -> voidSelected());
            row.add(voidOrder);
        }

        panel.add(Components.heading("Order history"), BorderLayout.NORTH);
        panel.add(row, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createTable() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        Components.styleTable(table);
        panel.add(Components.scroll(table), BorderLayout.CENTER);
        return panel;
    }

    private Order selectedOrder() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= orders.size()) {
            JOptionPane.showMessageDialog(this, "Select an order first.");
            return null;
        }
        return orders.get(row);
    }

    private void showDetails() {
        Order order = selectedOrder();
        if (order == null) {
            return;
        }

        StringBuilder text = new StringBuilder();
        text.append("Order ").append(order.getOrderNumber()).append('\n');
        text.append(order.getCreatedAt()).append("   ").append(order.getOrderType()).append('\n');
        text.append("Customer: ").append(order.getCustomerName()).append('\n');
        text.append("Cashier : ").append(order.getCashierName()).append('\n');
        text.append("Status  : ").append(order.getStatus()).append("\n\n");

        for (OrderItem item : orderService.itemsOf(order.getId())) {
            text.append(String.format("%-28s %s%n",
                    item.getQuantity() + " x " + item.getProductName(),
                    Money.format(item.getLineTotal())));
            if (!item.customizationText().isEmpty()) {
                text.append("    ").append(item.customizationText()).append('\n');
            }
        }

        text.append('\n');
        text.append(String.format("%-28s %s%n", "Subtotal", Money.format(order.getSubtotal())));
        if (order.getDiscount() > 0) {
            text.append(String.format("%-28s %s%n", "Discount", "-" + Money.format(order.getDiscount())));
        }
        if (order.getTax() > 0) {
            text.append(String.format("%-28s %s%n", "Tax", Money.format(order.getTax())));
        }
        text.append(String.format("%-28s %s%n", "TOTAL", Money.format(order.getTotal())));

        JTextArea area = new JTextArea(text.toString());
        area.setFont(Theme.FONT_MONO);
        area.setEditable(false);
        area.setBorder(new EmptyBorder(8, 8, 8, 8));

        JScrollPane scrollPane = new JScrollPane(area);
        scrollPane.setPreferredSize(new Dimension(460, 420));

        JOptionPane.showMessageDialog(this, scrollPane, "Order details",
                JOptionPane.PLAIN_MESSAGE);
    }

    private void voidSelected() {
        Order order = selectedOrder();
        if (order == null) {
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this,
                "Void " + order.getOrderNumber() + "?\nThe ingredients will be returned to stock.",
                "Void order", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        if (orderService.voidOrder(order.getId(), currentUser)) {
            JOptionPane.showMessageDialog(this, orderService.getLastMessage());
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, orderService.getLastMessage(),
                    "Void order", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refresh() {
        orders.clear();
        orders.addAll(orderService.findOrders(
                fromField.getText().trim(),
                toField.getText().trim(),
                (String) statusBox.getSelectedItem()));

        model.setRowCount(0);
        for (Order order : orders) {
            model.addRow(new Object[]{
                order.getOrderNumber(),
                order.getCreatedAt(),
                order.getCustomerName(),
                order.getCashierName(),
                order.getOrderType(),
                order.getStatus(),
                order.getPaymentMethod(),
                Money.format(order.getTotal())
            });
        }
    }
}

// ===== EmployeesPanel =====

/** Manager-only screen for staff accounts, roles and passwords. */
class EmployeesPanel extends JPanel {

    private final EmployeeService employeeService;
    private final User currentUser;
    private final List<User> users = new ArrayList<>();

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Full name", "Username", "Role", "Active"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public EmployeesPanel(EmployeeService employeeService, User currentUser) {
        this.employeeService = employeeService;
        this.currentUser = currentUser;

        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(createTop(), BorderLayout.NORTH);
        add(createTable(), BorderLayout.CENTER);

        refresh();
    }

    private JPanel createTop() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Components.heading("Employee accounts"));
        texts.add(Components.muted("Managers use every module, cashiers use the selling screens only."));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        RoundedButton reset = new RoundedButton("Reset password",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        reset.addActionListener(e -> resetPassword());

        RoundedButton toggle = new RoundedButton("Activate / Deactivate",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        toggle.addActionListener(e -> toggleActive());

        RoundedButton edit = new RoundedButton("Edit",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        edit.addActionListener(e -> openForm(selectedUser()));

        RoundedButton add = new RoundedButton("New employee");
        add.addActionListener(e -> openForm(null));

        buttons.add(reset);
        buttons.add(toggle);
        buttons.add(edit);
        buttons.add(add);

        panel.add(texts, BorderLayout.WEST);
        panel.add(buttons, BorderLayout.EAST);
        return panel;
    }

    private JPanel createTable() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        Components.styleTable(table);
        panel.add(Components.scroll(table), BorderLayout.CENTER);
        return panel;
    }

    private User selectedUser() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= users.size()) {
            JOptionPane.showMessageDialog(this, "Select an employee first.");
            return null;
        }
        return users.get(row);
    }

    private void openForm(User existing) {
        JTextField nameField = new JTextField(existing == null ? "" : existing.getFullName());
        JTextField usernameField = new JTextField(existing == null ? "" : existing.getUsername());
        JComboBox<String> roleBox = new JComboBox<>(new String[]{"Cashier", "Manager"});
        JPasswordField passwordField = new JPasswordField();
        JCheckBox activeBox = new JCheckBox("Account is active", true);

        if (existing != null) {
            roleBox.setSelectedItem(existing.getRole());
            activeBox.setSelected(existing.isActive());
            usernameField.setEnabled(false);   // usernames never change
        }

        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Full name"));
        form.add(nameField);
        form.add(new JLabel("Username"));
        form.add(usernameField);
        form.add(new JLabel("Role"));
        form.add(roleBox);
        form.add(new JLabel(existing == null ? "Password (min 6 characters)" : "New password (leave blank to keep)"));
        form.add(passwordField);
        form.add(activeBox);

        int answer = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "New employee" : "Edit employee",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (answer != JOptionPane.OK_OPTION) {
            return;
        }

        User user = new User();
        user.setId(existing == null ? 0 : existing.getId());
        user.setFullName(nameField.getText().trim());
        user.setUsername(usernameField.getText().trim());
        user.setRole((String) roleBox.getSelectedItem());
        user.setActive(activeBox.isSelected());

        boolean saved;
        String password = new String(passwordField.getPassword());

        if (existing == null) {
            saved = employeeService.create(user, password);
        } else {
            saved = employeeService.update(user);
            if (saved && !password.isEmpty()) {
                saved = employeeService.resetPassword(user.getId(), password);
            }
        }

        if (saved) {
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, employeeService.getLastMessage(),
                    "Employee", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void resetPassword() {
        User user = selectedUser();
        if (user == null) {
            return;
        }

        String password = JOptionPane.showInputDialog(this,
                "New password for " + user.getFullName() + " (min 6 characters):",
                "Reset password", JOptionPane.QUESTION_MESSAGE);

        if (password == null || password.isEmpty()) {
            return;
        }

        if (employeeService.resetPassword(user.getId(), password)) {
            JOptionPane.showMessageDialog(this, "Password changed.");
        } else {
            JOptionPane.showMessageDialog(this, employeeService.getLastMessage(),
                    "Password", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void toggleActive() {
        User user = selectedUser();
        if (user == null) {
            return;
        }

        if (user.getId() == currentUser.getId()) {
            JOptionPane.showMessageDialog(this, "You cannot deactivate your own account.",
                    "Employee", JOptionPane.WARNING_MESSAGE);
            return;
        }

        user.setActive(!user.isActive());
        if (employeeService.update(user)) {
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, employeeService.getLastMessage(),
                    "Employee", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refresh() {
        users.clear();
        users.addAll(employeeService.allUsers());

        model.setRowCount(0);
        for (User user : users) {
            model.addRow(new Object[]{
                user.getFullName(),
                user.getUsername(),
                user.getRole(),
                user.isActive() ? "Yes" : "No"
            });
        }
    }
}

// ===== SettingsPanel =====

/** Shop details, tax and loyalty rules, plus database backup and restore. */
class SettingsPanel extends JPanel {

    private final SettingsService settingsService;

    private final JTextField nameField = Components.field();
    private final JTextField addressField = Components.field();
    private final JTextField contactField = Components.field();
    private final JTextField taxField = Components.field();
    private final JTextField footerField = Components.field();
    private final JTextField pointsPer50Field = Components.field();
    private final JTextField pointValueField = Components.field();
    private final JLabel pathLabel = Components.muted("");

    public SettingsPanel(SettingsService settingsService) {
        this.settingsService = settingsService;

        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(Components.heading("System settings"));
        header.add(Components.muted("These values appear on the login screen, the receipts and the loyalty module."));

        add(header, BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);

        refresh();
    }

    private JPanel createBody() {
        JPanel body = new JPanel(new GridLayout(1, 2, 16, 0));
        body.setOpaque(false);
        body.add(createShopCard());
        body.add(createDatabaseCard());
        return body;
    }

    private JPanel createShopCard() {
        RoundedPanel card = new RoundedPanel(Theme.WHITE, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        card.add(Components.label("Shop information", Theme.FONT_SUBHEADING, Theme.TEXT_DARK));
        card.add(Box.createVerticalStrut(12));

        addField(card, "Shop name", nameField);
        addField(card, "Address", addressField);
        addField(card, "Contact number", contactField);
        addField(card, "Tax rate (%)", taxField);
        addField(card, "Receipt footer", footerField);
        addField(card, "Points earned per \u20B150", pointsPer50Field);
        addField(card, "Peso value of 1 point", pointValueField);

        card.add(Box.createVerticalStrut(16));

        RoundedButton save = new RoundedButton("SAVE SETTINGS");
        save.setAlignmentX(Component.LEFT_ALIGNMENT);
        save.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        save.setPreferredSize(new Dimension(320, 42));
        save.addActionListener(e -> saveSettings());
        card.add(save);
        card.add(Box.createVerticalGlue());

        return card;
    }

    private JPanel createDatabaseCard() {
        RoundedPanel card = new RoundedPanel(Theme.WHITE, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        card.add(Components.label("Database", Theme.FONT_SUBHEADING, Theme.TEXT_DARK));
        card.add(Box.createVerticalStrut(6));
        card.add(Components.muted("Every product, order and account lives in this one SQLite file."));
        card.add(Box.createVerticalStrut(8));

        pathLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(pathLabel);
        card.add(Box.createVerticalStrut(18));

        RoundedButton backup = new RoundedButton("Backup database");
        backup.setAlignmentX(Component.LEFT_ALIGNMENT);
        backup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        backup.setPreferredSize(new Dimension(300, 40));
        backup.addActionListener(e -> backup());
        card.add(backup);

        card.add(Box.createVerticalStrut(10));

        RoundedButton restore = new RoundedButton("Restore from backup",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 12);
        restore.setAlignmentX(Component.LEFT_ALIGNMENT);
        restore.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        restore.setPreferredSize(new Dimension(300, 40));
        restore.addActionListener(e -> restore());
        card.add(restore);

        card.add(Box.createVerticalGlue());

        JTextArea note = new JTextArea("Tip for the demo: run a backup before trying the void or "
                + "delete features, then restore to get your clean data back.");
        note.setWrapStyleWord(true);
        note.setLineWrap(true);
        note.setEditable(false);
        note.setOpaque(false);
        note.setFont(Theme.FONT_SMALL);
        note.setForeground(Theme.TEXT_MUTED);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(note);

        return card;
    }

    private void addField(JPanel card, String label, JTextField field) {
        JLabel text = Components.label(label, Theme.FONT_SMALL, Theme.TEXT_MUTED);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(text);
        card.add(field);
        card.add(Box.createVerticalStrut(8));
    }

    private void saveSettings() {
        settingsService.set("shop_name", nameField.getText().trim());
        settingsService.set("shop_address", addressField.getText().trim());
        settingsService.set("shop_contact", contactField.getText().trim());
        settingsService.set("tax_rate", taxField.getText().trim());
        settingsService.set("receipt_footer", footerField.getText().trim());
        settingsService.set("points_per_50", pointsPer50Field.getText().trim());
        settingsService.set("point_value", pointValueField.getText().trim());

        JOptionPane.showMessageDialog(this, "Settings saved.");
        refresh();
    }

    private void backup() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save backup");
        chooser.setSelectedFile(new File("beanvoyage-backup.db"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        if (settingsService.backup(chooser.getSelectedFile())) {
            JOptionPane.showMessageDialog(this, settingsService.getLastMessage());
        } else {
            JOptionPane.showMessageDialog(this, settingsService.getLastMessage(),
                    "Backup", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void restore() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a backup file");

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this,
                "Restoring replaces the current data. Continue?",
                "Restore", JOptionPane.YES_NO_OPTION);

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        if (settingsService.restore(chooser.getSelectedFile())) {
            JOptionPane.showMessageDialog(this, settingsService.getLastMessage());
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, settingsService.getLastMessage(),
                    "Restore", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refresh() {
        nameField.setText(settingsService.shopName());
        addressField.setText(settingsService.shopAddress());
        contactField.setText(settingsService.shopContact());
        taxField.setText(settingsService.get("tax_rate", "0"));
        footerField.setText(settingsService.receiptFooter());
        pointsPer50Field.setText(settingsService.get("points_per_50", "1"));
        pointValueField.setText(settingsService.get("point_value", "1.00"));
        pathLabel.setText(settingsService.databasePath());
    }
}
