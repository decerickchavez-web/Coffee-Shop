/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 5 of 10: OrderService.java
 * The business rules: pricing, stock, loyalty, reports, receipts.
 * Classes in this file: OrderService, AuthService, SettingsService, ProductService, InventoryService, CustomerService, ReportService, EmployeeService, Money, ReceiptBuilder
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

// ===== OrderService =====

/** The whole "pay for the order" business rule lives here. */
public class OrderService {

    private final OrderDAO orderDAO = new OrderDAO();
    private final SettingsService settingsService = new SettingsService();
    private final InventoryService inventoryService = new InventoryService();
    private final CustomerService customerService = new CustomerService();
    private String lastMessage = "";

    public String nextOrderNumber() {
        return orderDAO.nextOrderNumber();
    }

    public List<Order> findOrders(String fromDate, String toDate, String status) {
        return orderDAO.findOrders(fromDate, toDate, status);
    }

    public List<Order> kitchenOrders() {
        return orderDAO.findKitchenOrders();
    }

    public List<OrderItem> itemsOf(int orderId) {
        return orderDAO.findItems(orderId);
    }

    public Order findById(int orderId) {
        return orderDAO.findById(orderId);
    }

    /**
     * Saves the order, the payment, the stock deduction and the loyalty points.
     * Returns the finished order (with its id and number) or null on failure.
     */
    public Order placeOrder(List<CartItem> cart, Customer customer, User cashier,
                            String orderType, String paymentMethod, double tendered,
                            double manualDiscount, int pointsUsed) {

        if (cart == null || cart.isEmpty()) {
            lastMessage = "The cart is empty.";
            return null;
        }
        if (cashier == null) {
            lastMessage = "You must be logged in to take an order.";
            return null;
        }
        if (pointsUsed > 0) {
            if (customer == null) {
                lastMessage = "Choose a customer before redeeming points.";
                return null;
            }
            if (customer.getPoints() < pointsUsed) {
                lastMessage = "The customer only has " + customer.getPoints() + " points.";
                return null;
            }
        }

        double subtotal = 0;
        for (CartItem item : cart) {
            subtotal += item.getLineTotal();
        }
        subtotal = Money.round(subtotal);

        double pointsDiscount = customer == null ? 0 : customerService.pointsValue(pointsUsed);
        double discount = Money.round(Math.min(subtotal, manualDiscount + pointsDiscount));
        double tax = Money.round((subtotal - discount) * settingsService.taxRate() / 100);
        double total = Money.round(subtotal - discount + tax);

        if ("Cash".equals(paymentMethod) && tendered < total) {
            lastMessage = "The cash tendered is less than the total.";
            return null;
        }

        Order order = new Order();
        order.setOrderNumber(orderDAO.nextOrderNumber());
        order.setCreatedAt(java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        order.setUserId(cashier.getId());
        order.setCashierName(cashier.getFullName());
        order.setOrderType(orderType);
        order.setStatus("Pending");
        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setTax(tax);
        order.setTotal(total);
        order.setPaymentMethod(paymentMethod);
        order.setAmountTendered("Cash".equals(paymentMethod) ? tendered : total);
        order.setChangeAmount("Cash".equals(paymentMethod) ? Money.round(tendered - total) : 0);

        if (customer != null) {
            order.setCustomerId(customer.getId());
            order.setCustomerName(customer.getName());
        }

        for (CartItem cartItem : cart) {
            order.getItems().add(cartItem.toOrderItem());
        }

        int orderId = orderDAO.save(order);
        if (orderId <= 0) {
            lastMessage = "The order could not be saved.";
            return null;
        }
        order.setId(orderId);

        orderDAO.savePayment(orderId, paymentMethod,
                order.getAmountTendered(), order.getChangeAmount());

        inventoryService.deductForOrder(order.getItems(), order.getOrderNumber());

        if (customer != null) {
            if (pointsUsed > 0) {
                customerService.redeem(customer.getId(), pointsUsed, orderId);
            }
            int earned = customerService.pointsForTotal(total);
            customerService.earn(customer.getId(), earned, orderId,
                    "Order " + order.getOrderNumber());
            order.setNotes("Earned " + earned + " points");
        }

        lastMessage = "";
        return order;
    }

    /** Managers only. Puts the ingredients back and marks the order Void. */
    public boolean voidOrder(int orderId, User user) {
        if (user == null || !user.isManager()) {
            lastMessage = "Only a manager can void an order.";
            return false;
        }

        Order order = orderDAO.findById(orderId);
        if (order == null) {
            lastMessage = "Order not found.";
            return false;
        }
        if ("Void".equals(order.getStatus())) {
            lastMessage = "This order is already voided.";
            return false;
        }

        inventoryService.restockForOrder(orderDAO.findItems(orderId), order.getOrderNumber());
        if (!orderDAO.updateStatus(orderId, "Void")) {
            lastMessage = "The order could not be voided.";
            return false;
        }

        lastMessage = "Order " + order.getOrderNumber() + " voided.";
        return true;
    }

    public boolean advanceStatus(int orderId, String status) {
        return orderDAO.updateStatus(orderId, status);
    }

    public String getLastMessage() {
        return lastMessage;
    }
}

// ===== AuthService =====

/** Business rules for logging in and changing passwords. */
class AuthService {

    private final UserDAO userDAO = new UserDAO();
    private String lastMessage = "";

    /** Returns the logged-in user, or null. On failure getLastMessage() explains why. */
    public User login(String username, String password) {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            lastMessage = "Please enter your username and password.";
            return null;
        }

        User user = userDAO.findByUsername(username);
        if (user == null) {
            lastMessage = "Invalid username or password.";
            return null;
        }

        if (!user.isActive()) {
            lastMessage = "This account is inactive. Please contact the manager.";
            return null;
        }

        if (!PasswordUtil.hash(password).equals(user.getPasswordHash())) {
            lastMessage = "Invalid username or password.";
            return null;
        }

        lastMessage = "";
        return user;
    }

    public boolean changePassword(int userId, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            lastMessage = "The new password must be at least 6 characters.";
            return false;
        }
        return userDAO.updatePassword(userId, PasswordUtil.hash(newPassword));
    }

    public String getLastMessage() {
        return lastMessage;
    }
}

// ===== SettingsService =====

/** Shop information, tax, loyalty rules and the database backup tools. */
class SettingsService {

    private final SettingsDAO settingsDAO = new SettingsDAO();
    private String lastMessage = "";

    public String get(String key, String defaultValue) {
        return settingsDAO.get(key, defaultValue);
    }

    public boolean set(String key, String value) {
        return settingsDAO.set(key, value);
    }

    public Map<String, String> all() {
        return settingsDAO.all();
    }

    public String shopName() {
        return settingsDAO.get("shop_name", "Bean Voyage");
    }

    public String shopAddress() {
        return settingsDAO.get("shop_address", "");
    }

    public String shopContact() {
        return settingsDAO.get("shop_contact", "");
    }

    public String receiptFooter() {
        return settingsDAO.get("receipt_footer", "");
    }

    /** Tax percentage, for example 12 for 12%. */
    public double taxRate() {
        return number(settingsDAO.get("tax_rate", "0"));
    }

    /** How many loyalty points the customer earns per ₱50 spent. */
    public int pointsPer50() {
        return (int) number(settingsDAO.get("points_per_50", "1"));
    }

    /** Peso value of one loyalty point when redeemed. */
    public double pointValue() {
        return number(settingsDAO.get("point_value", "1.00"));
    }

    public String databasePath() {
        return DatabaseConnection.databaseFile().getAbsolutePath();
    }

    // ------------------------------------------------------------------
    //  BACKUP / RESTORE
    // ------------------------------------------------------------------

    /** Copies the whole .db file to the chosen folder. */
    public boolean backup(File targetFile) {
        try {
            Files.copy(DatabaseConnection.databaseFile().toPath(), targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            lastMessage = "Backup saved to " + targetFile.getName();
            return true;
        } catch (IOException e) {
            lastMessage = "Backup failed: " + e.getMessage();
            return false;
        }
    }

    /** Replaces the database with a previously saved file. Restart afterwards. */
    public boolean restore(File sourceFile) {
        try {
            Files.copy(sourceFile.toPath(), DatabaseConnection.databaseFile().toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            lastMessage = "Restore finished. Please restart Bean Voyage.";
            return true;
        } catch (IOException e) {
            lastMessage = "Restore failed: " + e.getMessage();
            return false;
        }
    }

    public String getLastMessage() {
        return lastMessage;
    }

    private double number(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

// ===== ProductService =====

/** Menu rules: validation before anything reaches the database. */
class ProductService {

    private final ProductDAO productDAO = new ProductDAO();
    private String lastMessage = "";

    public List<Product> allProducts() {
        return productDAO.findAll();
    }

    public List<Product> availableProducts() {
        return productDAO.findAvailable();
    }

    public List<Product> search(String text) {
        return productDAO.findByName(text);
    }

    public List<Category> categories() {
        return productDAO.findCategories();
    }

    public List<OptionGroup> optionsFor(int productId) {
        return productDAO.findOptions(productId);
    }

    public List<RecipeLine> recipeFor(int productId) {
        return productDAO.findRecipe(productId);
    }

    /** Inserts a new product, or updates the existing one when it already has an id. */
    public boolean save(Product product) {
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            lastMessage = "The product name is required.";
            return false;
        }
        if (product.getPrice() <= 0) {
            lastMessage = "The price must be greater than zero.";
            return false;
        }
        if (product.getCategoryId() <= 0) {
            lastMessage = "Please choose a category.";
            return false;
        }

        if (product.getId() == 0) {
            return productDAO.insert(product);
        }
        return productDAO.update(product);
    }

    public boolean delete(int productId) {
        if (!productDAO.delete(productId)) {
            lastMessage = "The product could not be deleted.";
            return false;
        }
        return true;
    }

    public boolean saveRecipe(int productId, List<RecipeLine> lines) {
        return productDAO.saveRecipe(productId, lines);
    }

    public String getLastMessage() {
        return lastMessage;
    }
}

// ===== InventoryService =====

/** Stock rules: stock in, stock out, low stock alerts and recipe usage. */
class InventoryService {

    private final InventoryDAO inventoryDAO = new InventoryDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private String lastMessage = "";

    public List<Ingredient> allIngredients() {
        return inventoryDAO.findAll();
    }

    public List<Ingredient> lowStockIngredients() {
        List<Ingredient> low = new ArrayList<>();
        for (Ingredient ingredient : inventoryDAO.findAll()) {
            if (ingredient.isLowStock()) {
                low.add(ingredient);
            }
        }
        return low;
    }

    public boolean save(Ingredient ingredient) {
        if (ingredient.getName() == null || ingredient.getName().trim().isEmpty()) {
            lastMessage = "The ingredient name is required.";
            return false;
        }
        if (ingredient.getUnit() == null || ingredient.getUnit().trim().isEmpty()) {
            lastMessage = "The unit is required (g, ml, pcs).";
            return false;
        }
        if (ingredient.getId() == 0) {
            return inventoryDAO.insert(ingredient);
        }
        return inventoryDAO.update(ingredient);
    }

    /** Adds (or subtracts) stock and records the movement. Stock never goes below zero. */
    public boolean adjustStock(int ingredientId, double change, String type, String note) {
        Ingredient ingredient = inventoryDAO.findById(ingredientId);
        if (ingredient == null) {
            lastMessage = "Ingredient not found.";
            return false;
        }
        if (change == 0) {
            lastMessage = "Enter a quantity different from zero.";
            return false;
        }
        if (ingredient.getStockQty() + change < 0) {
            lastMessage = "Not enough stock. Only "
                    + String.format("%.2f %s", ingredient.getStockQty(), ingredient.getUnit())
                    + " is left.";
            return false;
        }
        return inventoryDAO.adjustStock(ingredientId, change, type, note);
    }

    /** Takes the recipe amounts out of stock after a sale. */
    public void deductForOrder(List<OrderItem> items, String orderNumber) {
        for (OrderItem item : items) {
            for (RecipeLine line : productDAO.findRecipe(item.getProductId())) {
                double used = line.getQuantityUsed() * item.getQuantity();
                inventoryDAO.adjustStock(line.getIngredientId(), -used, "Sale",
                        "Order " + orderNumber + " - " + item.getProductName());
            }
        }
    }

    /** Puts the ingredients back when an order is voided. */
    public void restockForOrder(List<OrderItem> items, String orderNumber) {
        for (OrderItem item : items) {
            for (RecipeLine line : productDAO.findRecipe(item.getProductId())) {
                double used = line.getQuantityUsed() * item.getQuantity();
                inventoryDAO.adjustStock(line.getIngredientId(), used, "Void",
                        "Voided order " + orderNumber + " - " + item.getProductName());
            }
        }
    }

    public List<String[]> recentMovements(int limit) {
        return inventoryDAO.recentMovements(limit);
    }

    public String getLastMessage() {
        return lastMessage;
    }
}

// ===== CustomerService =====

/** Loyalty rules: earning points, redeeming points, keeping customers. */
class CustomerService {

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final SettingsService settingsService = new SettingsService();
    private String lastMessage = "";

    public List<Customer> allCustomers() {
        return customerDAO.findAll();
    }

    public Customer findById(int id) {
        return customerDAO.findById(id);
    }

    public boolean save(Customer customer) {
        if (customer.getName() == null || customer.getName().trim().isEmpty()) {
            lastMessage = "The customer name is required.";
            return false;
        }
        if (customer.getId() == 0) {
            return customerDAO.insert(customer);
        }
        return customerDAO.update(customer);
    }

    /** One point per ₱50 spent, based on the settings screen. */
    public int pointsForTotal(double total) {
        int per50 = settingsService.pointsPer50();
        return (int) (total / 50) * per50;
    }

    /** How much money the given number of points is worth. */
    public double pointsValue(int points) {
        return points * settingsService.pointValue();
    }

    public void earn(int customerId, int points, int orderId, String reason) {
        if (points > 0) {
            customerDAO.addPoints(customerId, points, orderId, reason);
        }
    }

    public boolean redeem(int customerId, int points, int orderId) {
        Customer customer = customerDAO.findById(customerId);
        if (customer == null) {
            lastMessage = "Customer not found.";
            return false;
        }
        if (points <= 0) {
            lastMessage = "Enter the number of points to redeem.";
            return false;
        }
        if (customer.getPoints() < points) {
            lastMessage = "The customer only has " + customer.getPoints() + " points.";
            return false;
        }
        return customerDAO.addPoints(customerId, -points, orderId, "Redeemed on order");
    }

    public List<String[]> history(int customerId) {
        return customerDAO.findHistory(customerId);
    }

    public String getLastMessage() {
        return lastMessage;
    }
}

// ===== ReportService =====

/** The numbers shown on the dashboard and the reports screen. */
class ReportService {

    private final ReportDAO reportDAO = new ReportDAO();

    public static String today() {
        return LocalDate.now().toString();
    }

    /** "2026-01-01" for the first day of the current month. */
    public static String firstDayOfMonth() {
        return LocalDate.now().withDayOfMonth(1).toString();
    }

    public double totalSales(String fromDate, String toDate) {
        return reportDAO.totalSales(fromDate, toDate);
    }

    public int orderCount(String fromDate, String toDate) {
        return reportDAO.orderCount(fromDate, toDate);
    }

    public int itemsSold(String fromDate, String toDate) {
        return reportDAO.itemsSold(fromDate, toDate);
    }

    public double averageSale(String fromDate, String toDate) {
        int orders = reportDAO.orderCount(fromDate, toDate);
        if (orders == 0) {
            return 0;
        }
        return reportDAO.totalSales(fromDate, toDate) / orders;
    }

    public Map<String, Double> salesByDay(String fromDate, String toDate) {
        return reportDAO.salesByDay(fromDate, toDate);
    }

    public List<String[]> topProducts(String fromDate, String toDate, int limit) {
        return reportDAO.topProducts(fromDate, toDate, limit);
    }

    public Map<String, Double> paymentMix(String fromDate, String toDate) {
        return reportDAO.paymentMix(fromDate, toDate);
    }

    public int lowStockCount() {
        return reportDAO.lowStockCount();
    }

    public int customerCount() {
        return reportDAO.customerCount();
    }
}

// ===== EmployeeService =====

/** Manager-only rules for staff accounts. */
class EmployeeService {

    private final UserDAO userDAO = new UserDAO();
    private String lastMessage = "";

    public List<User> allUsers() {
        return userDAO.findAll();
    }

    public boolean create(User user, String plainPassword) {
        if (!isValid(user)) {
            return false;
        }
        if (plainPassword == null || plainPassword.length() < 6) {
            lastMessage = "The password must be at least 6 characters.";
            return false;
        }
        user.setPasswordHash(PasswordUtil.hash(plainPassword));
        if (!userDAO.insert(user)) {
            lastMessage = "The account could not be saved. The username may already exist.";
            return false;
        }
        lastMessage = "Account created.";
        return true;
    }

    public boolean update(User user) {
        if (!isValid(user)) {
            return false;
        }
        if (!userDAO.update(user)) {
            lastMessage = "The account could not be updated.";
            return false;
        }
        lastMessage = "Account updated.";
        return true;
    }

    public boolean resetPassword(int userId, String plainPassword) {
        if (plainPassword == null || plainPassword.length() < 6) {
            lastMessage = "The password must be at least 6 characters.";
            return false;
        }
        if (!userDAO.updatePassword(userId, PasswordUtil.hash(plainPassword))) {
            lastMessage = "The password could not be changed.";
            return false;
        }
        lastMessage = "Password changed.";
        return true;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    private boolean isValid(User user) {
        if (user.getFullName() == null || user.getFullName().trim().isEmpty()) {
            lastMessage = "The full name is required.";
            return false;
        }
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            lastMessage = "The username is required.";
            return false;
        }
        if (user.getRole() == null
                || !(user.getRole().equals("Manager") || user.getRole().equals("Cashier"))) {
            lastMessage = "Please choose a role.";
            return false;
        }
        user.setFullName(user.getFullName().trim());
        user.setUsername(user.getUsername().trim().toLowerCase());
        return true;
    }
}

// ===== Money =====

/** Formats numbers as Philippine pesos. The peso sign is written as \u20B1. */
final class Money {

    private static final String PESO = "\u20B1";
    private static final DecimalFormat FORMAT = new DecimalFormat("#,##0.00");

    private Money() {
        // Utility class: no objects needed.
    }

    /** 1250.5 -> "₱1,250.50" */
    public static String format(double amount) {
        return PESO + FORMAT.format(amount);
    }

    /** 1250.5 -> "1,250.50" (no sign, used inside receipts). */
    public static String plain(double amount) {
        return FORMAT.format(amount);
    }

    /** Reads "1,250.50" or "1250.5"; returns 0 when the text is not a number. */
    public static double parse(String text) {
        if (text == null) {
            return 0;
        }
        try {
            return Double.parseDouble(text.replace(",", "").replace(PESO, "").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** 2.345 -> 2.35 so money never shows more than two decimals. */
    public static double round(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }
}

// ===== ReceiptBuilder =====

/**
 * Builds the plain-text receipt (42 characters wide, good for 58mm printers).
 * Kept out of the dialog so it can be tested without opening a window.
 */
final class ReceiptBuilder {

    private static final int WIDTH = 42;

    private ReceiptBuilder() {
        // Utility class: no objects needed.
    }

    public static String build(Order order, SettingsService settings) {
        StringBuilder text = new StringBuilder();
        String line = "-".repeat(WIDTH);

        text.append(center(settings.shopName().toUpperCase())).append('\n');
        text.append(center(settings.shopAddress())).append('\n');
        text.append(center(settings.shopContact())).append('\n');
        text.append(line).append('\n');

        text.append("Order    : ").append(order.getOrderNumber()).append('\n');
        text.append("Date     : ").append(order.getCreatedAt()).append('\n');
        text.append("Type     : ").append(order.getOrderType()).append('\n');
        text.append("Cashier  : ").append(order.getCashierName()).append('\n');
        text.append("Customer : ").append(order.getCustomerName().isEmpty()
                ? "Walk-in" : order.getCustomerName()).append('\n');
        text.append(line).append('\n');

        for (OrderItem item : order.getItems()) {
            text.append(item.getQuantity()).append(" x ").append(item.getProductName())
                .append(' ').append(Money.plain(item.getLineTotal())).append('\n');

            if (!item.customizationText().isEmpty()) {
                for (String part : wrap(item.customizationText(), WIDTH - 4)) {
                    text.append("    ").append(part).append('\n');
                }
            }
            if (!item.getNotes().isEmpty()) {
                for (String part : wrap("Note: " + item.getNotes(), WIDTH - 4)) {
                    text.append("    ").append(part).append('\n');
                }
            }
        }

        text.append(line).append('\n');
        text.append(pad("Subtotal", Money.plain(order.getSubtotal()))).append('\n');
        if (order.getDiscount() > 0) {
            text.append(pad("Discount", "-" + Money.plain(order.getDiscount()))).append('\n');
        }
        if (order.getTax() > 0) {
            text.append(pad("Tax", Money.plain(order.getTax()))).append('\n');
        }
        text.append(pad("TOTAL", Money.plain(order.getTotal()))).append('\n');
        text.append(line).append('\n');

        text.append(pad("Payment", order.getPaymentMethod())).append('\n');
        text.append(pad("Tendered", Money.plain(order.getAmountTendered()))).append('\n');
        text.append(pad("Change", Money.plain(order.getChangeAmount()))).append('\n');
        text.append(line).append('\n');

        if (!order.getNotes().isEmpty()) {
            text.append(order.getNotes()).append('\n');
        }
        text.append(center(settings.receiptFooter())).append('\n');

        return text.toString();
    }

    /** Splits long text into lines no wider than "width", breaking on spaces. */
    private static java.util.List<String> wrap(String text, int width) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String word : text.split(" ")) {
            if (current.length() > 0 && current.length() + 1 + word.length() > width) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(word);
        }

        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static String center(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        int padding = Math.max(0, (WIDTH - text.length()) / 2);
        return " ".repeat(padding) + text;
    }

    private static String pad(String label, String value) {
        int dots = Math.max(1, WIDTH - label.length() - value.length());
        return label + " ".repeat(dots) + value;
    }
}
