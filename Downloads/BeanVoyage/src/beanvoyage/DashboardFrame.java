/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 10 of 10: DashboardFrame.java
 * The main window, its sidebar and the reports chart.
 * Classes in this file: DashboardFrame, ReportsPanel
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

// ===== DashboardFrame =====

/**
 * The main window after login: dark sidebar on the left, page area in the middle.
 * Cashiers only get the selling screens; managers get every module.
 */
public class DashboardFrame extends JFrame {

    private static final Map<String, String> TITLES = createTitles();

    private final User currentUser;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final JLabel pageTitle = Components.label("Order Taking", Theme.FONT_HEADING, Theme.TEXT_DARK);
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();

    private final ReportService reportService = new ReportService();
    private final ProductService productService = new ProductService();
    private final OrderService orderService = new OrderService();
    private final InventoryService inventoryService = new InventoryService();
    private final CustomerService customerService = new CustomerService();
    private final SettingsService settingsService = new SettingsService();
    private final EmployeeService employeeService = new EmployeeService();

    private POSPanel posPanel;
    private ProductPanel productPanel;
    private InventoryPanel inventoryPanel;
    private OrderHistoryPanel orderHistoryPanel;
    private CustomersPanel customersPanel;
    private ReportsPanel reportsPanel;
    private EmployeesPanel employeesPanel;
    private SettingsPanel settingsPanel;

    public DashboardFrame(User user) {
        this.currentUser = user;

        setTitle("Bean Voyage");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 800);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createSidebar(), BorderLayout.WEST);
        add(createTopBar(), BorderLayout.NORTH);

        createPanels();
        add(cardPanel, BorderLayout.CENTER);

        showPage("POS");
    }

    /** Switches the page area to the screen named by key. */
    public void showPage(String key) {
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setSelected(entry.getKey().equals(key));
        }

        pageTitle.setText(TITLES.getOrDefault(key, "Order Taking"));
        refreshPage(key);
        cardLayout.show(cardPanel, key);
    }

    public User getCurrentUser() {
        return currentUser;
    }

    // ------------------------------------------------------------------
    //  BUILDING THE WINDOW
    // ------------------------------------------------------------------
    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(Theme.DARK_BROWN);
        sidebar.setPreferredSize(new Dimension(232, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(24, 12, 20, 12));

        JLabel brand = Components.label("BEAN VOYAGE", Theme.FONT_SUBHEADING, Theme.CREAM);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel role = Components.label(currentUser.getRole(), Theme.FONT_SMALL, Theme.ACCENT);
        role.setAlignmentX(Component.CENTER_ALIGNMENT);

        sidebar.add(brand);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(role);
        sidebar.add(Box.createVerticalStrut(28));

        addNav(sidebar, "POS", "Order Taking");
        addNav(sidebar, "ORDERS", "Order History");
        addNav(sidebar, "CUSTOMERS", "Customers");

        if (currentUser.isManager()) {
            sidebar.add(Box.createVerticalStrut(14));
            sidebar.add(Components.label("  MANAGEMENT", Theme.FONT_SMALL, Theme.LIGHT_BROWN));
            sidebar.add(Box.createVerticalStrut(8));
            addNav(sidebar, "PRODUCTS", "Products");
            addNav(sidebar, "INVENTORY", "Inventory");
            addNav(sidebar, "REPORTS", "Reports");
            addNav(sidebar, "EMPLOYEES", "Employees");
            addNav(sidebar, "SETTINGS", "Settings");
        }

        sidebar.add(Box.createVerticalGlue());

        RoundedButton logout = new RoundedButton("Log out", Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        logout.setAlignmentX(Component.CENTER_ALIGNMENT);
        logout.setMaximumSize(new Dimension(190, 36));
        logout.setPreferredSize(new Dimension(190, 36));
        logout.addActionListener(e -> logout());
        sidebar.add(logout);

        return sidebar;
    }

    private void addNav(JPanel sidebar, String key, String text) {
        NavButton button = new NavButton(text);
        button.addActionListener(e -> showPage(key));
        navButtons.put(key, button);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(3));
    }

    private JPanel createTopBar() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Theme.WHITE);
        topBar.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, Theme.BEIGE),
                new EmptyBorder(14, 24, 14, 24)));

        topBar.add(pageTitle, BorderLayout.WEST);

        JLabel userLabel = Components.label(
                currentUser.getFullName() + "  \u2022  " + currentUser.getRole(),
                Theme.FONT_BODY, Theme.TEXT_MUTED);
        topBar.add(userLabel, BorderLayout.EAST);

        return topBar;
    }

    private void createPanels() {
        cardPanel.setBackground(Theme.CREAM);

        posPanel = new POSPanel(currentUser, productService, orderService,
                customerService, settingsService);
        orderHistoryPanel = new OrderHistoryPanel(orderService, currentUser);
        customersPanel = new CustomersPanel(customerService);

        cardPanel.add(posPanel, "POS");
        cardPanel.add(orderHistoryPanel, "ORDERS");
        cardPanel.add(customersPanel, "CUSTOMERS");

        if (currentUser.isManager()) {
            productPanel = new ProductPanel(productService, inventoryService);
            inventoryPanel = new InventoryPanel(inventoryService);
            reportsPanel = new ReportsPanel(reportService);
            employeesPanel = new EmployeesPanel(employeeService, currentUser);
            settingsPanel = new SettingsPanel(settingsService);

            cardPanel.add(productPanel, "PRODUCTS");
            cardPanel.add(inventoryPanel, "INVENTORY");
            cardPanel.add(reportsPanel, "REPORTS");
            cardPanel.add(employeesPanel, "EMPLOYEES");
            cardPanel.add(settingsPanel, "SETTINGS");
        }
    }

    /** Every page reloads its data when you open it, so numbers are always fresh. */
    private void refreshPage(String key) {
        switch (key) {
            case "POS" -> posPanel.refresh();
            case "ORDERS" -> orderHistoryPanel.refresh();
            case "CUSTOMERS" -> customersPanel.refresh();
            case "PRODUCTS" -> productPanel.refresh();
            case "INVENTORY" -> inventoryPanel.refresh();
            case "REPORTS" -> reportsPanel.refresh();
            case "EMPLOYEES" -> employeesPanel.refresh();
            case "SETTINGS" -> settingsPanel.refresh();
            default -> { }
        }
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Log out of Bean Voyage?", "Log out", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    private static Map<String, String> createTitles() {
        Map<String, String> titles = new LinkedHashMap<>();
        titles.put("POS", "Order Taking");
        titles.put("ORDERS", "Order History");
        titles.put("CUSTOMERS", "Customers & Loyalty");
        titles.put("PRODUCTS", "Product Management");
        titles.put("INVENTORY", "Inventory & Recipes");
        titles.put("REPORTS", "Sales Reports");
        titles.put("EMPLOYEES", "Employee Management");
        titles.put("SETTINGS", "System Settings");
        return titles;
    }
}

// ===== ReportsPanel =====

/** Sales totals, a bar chart of daily sales, top products and the payment mix. */
class ReportsPanel extends JPanel {

    private final ReportService reportService;

    private final JTextField fromField = Components.field();
    private final JTextField toField = Components.field();

    private final JLabel salesValue = Components.label("", Theme.FONT_HEADING, Theme.TEXT_DARK);
    private final JLabel ordersValue = Components.label("", Theme.FONT_HEADING, Theme.TEXT_DARK);
    private final JLabel itemsValue = Components.label("", Theme.FONT_HEADING, Theme.TEXT_DARK);
    private final JLabel averageValue = Components.label("", Theme.FONT_HEADING, Theme.TEXT_DARK);

    private final BarChartPanel chart = new BarChartPanel();

    private final DefaultTableModel topModel = new DefaultTableModel(
            new Object[]{"Product", "Qty sold", "Revenue"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final DefaultTableModel paymentModel = new DefaultTableModel(
            new Object[]{"Payment method", "Amount"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public ReportsPanel(ReportService reportService) {
        this.reportService = reportService;

        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        fromField.setText(ReportService.firstDayOfMonth());
        toField.setText(ReportService.today());
        fromField.setPreferredSize(new Dimension(110, 32));
        toField.setPreferredSize(new Dimension(110, 32));

        add(createFilters(), BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);

        refresh();
    }

    private JPanel createFilters() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(Components.heading("Sales reports"));
        row.add(Box.createHorizontalStrut(20));
        row.add(Components.label("From", Theme.FONT_BODY, Theme.TEXT_DARK));
        row.add(fromField);
        row.add(Components.label("To", Theme.FONT_BODY, Theme.TEXT_DARK));
        row.add(toField);

        RoundedButton generate = new RoundedButton("Generate");
        generate.addActionListener(e -> refresh());
        row.add(generate);

        RoundedButton today = new RoundedButton("Today",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        today.addActionListener(e -> {
            fromField.setText(ReportService.today());
            toField.setText(ReportService.today());
            refresh();
        });
        row.add(today);

        RoundedButton week = new RoundedButton("Last 7 days",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        week.addActionListener(e -> {
            fromField.setText(LocalDate.now().minusDays(6).toString());
            toField.setText(ReportService.today());
            refresh();
        });
        row.add(week);

        RoundedButton month = new RoundedButton("This month",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        month.addActionListener(e -> {
            fromField.setText(ReportService.firstDayOfMonth());
            toField.setText(ReportService.today());
            refresh();
        });
        row.add(month);

        panel.add(row, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createBody() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        cards.add(createCard("Total sales", salesValue));
        cards.add(createCard("Orders", ordersValue));
        cards.add(createCard("Items sold", itemsValue));
        cards.add(createCard("Average sale", averageValue));

        RoundedPanel chartCard = new RoundedPanel(Theme.WHITE, 16);
        chartCard.setLayout(new BorderLayout());
        chartCard.setBorder(new EmptyBorder(10, 10, 10, 10));
        chartCard.add(chart, BorderLayout.CENTER);

        JPanel tables = new JPanel(new GridLayout(1, 2, 12, 0));
        tables.setOpaque(false);

        tables.add(createTableCard("Top selling products", topModel));
        tables.add(createTableCard("Payment method mix", paymentModel));

        body.add(cards);
        body.add(Box.createVerticalStrut(14));
        body.add(chartCard);
        body.add(Box.createVerticalStrut(14));
        body.add(tables);

        return body;
    }

    private JPanel createCard(String title, JLabel valueLabel) {
        RoundedPanel card = new RoundedPanel(Theme.WHITE, 14);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));
        card.add(Components.label(title, Theme.FONT_SMALL, Theme.TEXT_MUTED));
        card.add(Box.createVerticalStrut(4));
        card.add(valueLabel);
        return card;
    }

    private JPanel createTableCard(String title, DefaultTableModel tableModel) {
        RoundedPanel card = new RoundedPanel(Theme.WHITE, 14);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.add(Components.label(title, Theme.FONT_SUBHEADING, Theme.TEXT_DARK),
                BorderLayout.NORTH);

        JTable table = new JTable(tableModel);
        Components.styleTable(table);
        card.add(Components.scroll(table), BorderLayout.CENTER);
        return card;
    }

    public void refresh() {
        String from = fromField.getText().trim();
        String to = toField.getText().trim();

        if (from.isEmpty() || to.isEmpty()) {
            return;
        }

        salesValue.setText(Money.format(reportService.totalSales(from, to)));
        ordersValue.setText(String.valueOf(reportService.orderCount(from, to)));
        itemsValue.setText(String.valueOf(reportService.itemsSold(from, to)));
        averageValue.setText(Money.format(reportService.averageSale(from, to)));

        chart.setData(reportService.salesByDay(from, to), "Daily sales (" + from + " to " + to + ")");

        topModel.setRowCount(0);
        for (String[] row : reportService.topProducts(from, to, 10)) {
            topModel.addRow(new Object[]{row[0], row[1], Money.format(Double.parseDouble(row[2].replace(",", "")))});
        }

        paymentModel.setRowCount(0);
        for (Map.Entry<String, Double> entry : reportService.paymentMix(from, to).entrySet()) {
            paymentModel.addRow(new Object[]{entry.getKey(), Money.format(entry.getValue())});
        }
    }
}
