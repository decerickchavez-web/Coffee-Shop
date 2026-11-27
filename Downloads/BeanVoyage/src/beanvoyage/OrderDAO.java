/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 4 of 10: OrderDAO.java
 * All SQL. One class per group of tables - nothing else lives here.
 * Classes in this file: OrderDAO, UserDAO, ProductDAO, InventoryDAO, CustomerDAO, SettingsDAO, ReportDAO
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

// ===== OrderDAO =====

/** All database work for orders, order items, customizations and payments. */
public class OrderDAO {

    /** Next readable order number, for example BV-0007. */
    public String nextOrderNumber() {
        String sql = "SELECT IFNULL(MAX(id), 0) + 1 FROM orders";
        try (Connection connection = DatabaseConnection.connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            int next = result.next() ? result.getInt(1) : 1;
            return String.format("BV-%04d", next);

        } catch (SQLException e) {
            System.out.println("OrderDAO.nextOrderNumber error: " + e.getMessage());
            return "BV-0001";
        }
    }

    /** Saves the order and all its lines in one transaction. Returns the new id, or -1. */
    public int save(Order order) {
        String orderSql =
                "INSERT INTO orders (order_number, customer_id, user_id, order_type, status, "
              + "subtotal, discount, tax, total, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String itemSql =
                "INSERT INTO order_items (order_id, product_id, product_name, unit_price, "
              + "quantity, line_total, notes) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String customizationSql =
                "INSERT INTO order_customizations (order_item_id, option_name, value_name, extra_price) "
              + "VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.connect()) {
            connection.setAutoCommit(false);

            int orderId;
            try (PreparedStatement statement = connection.prepareStatement(orderSql,
                    Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, order.getOrderNumber());
                if (order.getCustomerId() > 0) {
                    statement.setInt(2, order.getCustomerId());
                } else {
                    statement.setNull(2, java.sql.Types.INTEGER);
                }
                statement.setInt(3, order.getUserId());
                statement.setString(4, order.getOrderType());
                statement.setString(5, order.getStatus());
                statement.setDouble(6, order.getSubtotal());
                statement.setDouble(7, order.getDiscount());
                statement.setDouble(8, order.getTax());
                statement.setDouble(9, order.getTotal());
                statement.setString(10, order.getNotes());
                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    orderId = keys.next() ? keys.getInt(1) : -1;
                }
            }

            if (orderId <= 0) {
                connection.rollback();
                return -1;
            }

            try (PreparedStatement itemStatement = connection.prepareStatement(itemSql,
                    Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement customizationStatement =
                         connection.prepareStatement(customizationSql)) {

                for (OrderItem item : order.getItems()) {
                    itemStatement.setInt(1, orderId);
                    itemStatement.setInt(2, item.getProductId());
                    itemStatement.setString(3, item.getProductName());
                    itemStatement.setDouble(4, item.getUnitPrice());
                    itemStatement.setInt(5, item.getQuantity());
                    itemStatement.setDouble(6, item.getLineTotal());
                    itemStatement.setString(7, item.getNotes());
                    itemStatement.executeUpdate();

                    int itemId;
                    try (ResultSet keys = itemStatement.getGeneratedKeys()) {
                        itemId = keys.next() ? keys.getInt(1) : -1;
                    }

                    for (String[] customization : item.getCustomizations()) {
                        customizationStatement.setInt(1, itemId);
                        customizationStatement.setString(2, customization[0]);
                        customizationStatement.setString(3, customization[1]);
                        customizationStatement.setDouble(4,
                                Double.parseDouble(customization[2]));
                        customizationStatement.executeUpdate();
                    }
                }
            }

            connection.commit();
            return orderId;

        } catch (SQLException e) {
            System.out.println("OrderDAO.save error: " + e.getMessage());
            return -1;
        }
    }

    public boolean savePayment(int orderId, String method, double tendered, double change) {
        String sql = "INSERT INTO payments (order_id, method, amount_tendered, change_amount) "
                   + "VALUES (?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, orderId);
            statement.setString(2, method);
            statement.setDouble(3, tendered);
            statement.setDouble(4, change);
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("OrderDAO.savePayment error: " + e.getMessage());
            return false;
        }
    }

    public boolean updateStatus(int orderId, String status) {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);
            statement.setInt(2, orderId);
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("OrderDAO.updateStatus error: " + e.getMessage());
            return false;
        }
    }

    public Order findById(int orderId) {
        String sql =
                "SELECT o.id, o.order_number, o.customer_id, o.user_id, o.order_type, o.status, "
              + "o.subtotal, o.discount, o.tax, o.total, o.notes, o.created_at, "
              + "IFNULL(c.name, 'Walk-in') AS customer_name, IFNULL(u.full_name, '-') AS cashier_name, "
              + "IFNULL(p.method, '-') AS method "
              + "FROM orders o "
              + "LEFT JOIN customers c ON c.id = o.customer_id "
              + "LEFT JOIN users u ON u.id = o.user_id "
              + "LEFT JOIN payments p ON p.order_id = o.id WHERE o.id = ?";

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, orderId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapOrder(result) : null;
            }
        } catch (SQLException e) {
            System.out.println("OrderDAO.findById error: " + e.getMessage());
            return null;
        }
    }

    /** Orders still in the kitchen (anything not completed or void). */
    public List<Order> findKitchenOrders() {
        return readOrders("WHERE o.status IN ('Pending', 'Preparing', 'Ready') "
                        + "ORDER BY o.created_at");
    }

    /** Orders paid between two dates. Pass "" to ignore a filter. */
    public List<Order> findOrders(String fromDate, String toDate, String status) {
        StringBuilder sql = new StringBuilder(
                "SELECT o.id, o.order_number, o.customer_id, o.user_id, o.order_type, o.status, "
              + "o.subtotal, o.discount, o.tax, o.total, o.notes, o.created_at, "
              + "IFNULL(c.name, 'Walk-in') AS customer_name, IFNULL(u.full_name, '-') AS cashier_name, "
              + "IFNULL(p.method, '-') AS method "
              + "FROM orders o "
              + "LEFT JOIN customers c ON c.id = o.customer_id "
              + "LEFT JOIN users u ON u.id = o.user_id "
              + "LEFT JOIN payments p ON p.order_id = o.id WHERE 1 = 1 ");

        List<Object> values = new ArrayList<>();

        if (fromDate != null && !fromDate.isEmpty()) {
            sql.append("AND o.created_at >= ? ");
            values.add(fromDate + " 00:00:00");
        }
        if (toDate != null && !toDate.isEmpty()) {
            sql.append("AND o.created_at <= ? ");
            values.add(toDate + " 23:59:59");
        }
        if (status != null && !status.isEmpty() && !"All".equalsIgnoreCase(status)) {
            sql.append("AND o.status = ? ");
            values.add(status);
        }
        sql.append("ORDER BY o.id DESC");

        List<Order> orders = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < values.size(); i++) {
                statement.setObject(i + 1, values.get(i));
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    orders.add(mapOrder(result));
                }
            }
        } catch (SQLException e) {
            System.out.println("OrderDAO.findOrders error: " + e.getMessage());
        }
        return orders;
    }

    /** All the lines of one order, customizations included. */
    public List<OrderItem> findItems(int orderId) {
        String itemSql =
                "SELECT id, order_id, product_id, product_name, unit_price, quantity, line_total, notes "
              + "FROM order_items WHERE order_id = ? ORDER BY id";
        String customizationSql =
                "SELECT option_name, value_name, extra_price FROM order_customizations "
              + "WHERE order_item_id = ? ORDER BY id";

        List<OrderItem> items = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement itemStatement = connection.prepareStatement(itemSql);
             PreparedStatement customizationStatement =
                     connection.prepareStatement(customizationSql)) {

            itemStatement.setInt(1, orderId);

            try (ResultSet result = itemStatement.executeQuery()) {
                while (result.next()) {
                    OrderItem item = new OrderItem();
                    item.setId(result.getInt("id"));
                    item.setOrderId(result.getInt("order_id"));
                    item.setProductId(result.getInt("product_id"));
                    item.setProductName(result.getString("product_name"));
                    item.setUnitPrice(result.getDouble("unit_price"));
                    item.setQuantity(result.getInt("quantity"));
                    item.setNotes(result.getString("notes"));

                    customizationStatement.setInt(1, item.getId());
                    try (ResultSet customizations = customizationStatement.executeQuery()) {
                        while (customizations.next()) {
                            item.addCustomization(
                                    customizations.getString("option_name"),
                                    customizations.getString("value_name"),
                                    customizations.getDouble("extra_price"));
                        }
                    }
                    items.add(item);
                }
            }
        } catch (SQLException e) {
            System.out.println("OrderDAO.findItems error: " + e.getMessage());
        }
        return items;
    }

    private List<Order> readOrders(String whereAndOrder) {
        String sql =
                "SELECT o.id, o.order_number, o.customer_id, o.user_id, o.order_type, o.status, "
              + "o.subtotal, o.discount, o.tax, o.total, o.notes, o.created_at, "
              + "IFNULL(c.name, 'Walk-in') AS customer_name, IFNULL(u.full_name, '-') AS cashier_name, "
              + "IFNULL(p.method, '-') AS method "
              + "FROM orders o "
              + "LEFT JOIN customers c ON c.id = o.customer_id "
              + "LEFT JOIN users u ON u.id = o.user_id "
              + "LEFT JOIN payments p ON p.order_id = o.id " + whereAndOrder;

        List<Order> orders = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                orders.add(mapOrder(result));
            }
        } catch (SQLException e) {
            System.out.println("OrderDAO.readOrders error: " + e.getMessage());
        }
        return orders;
    }

    private Order mapOrder(ResultSet result) throws SQLException {
        Order order = new Order();
        order.setId(result.getInt("id"));
        order.setOrderNumber(result.getString("order_number"));
        order.setCustomerId(result.getInt("customer_id"));
        order.setCustomerName(result.getString("customer_name"));
        order.setUserId(result.getInt("user_id"));
        order.setCashierName(result.getString("cashier_name"));
        order.setOrderType(result.getString("order_type"));
        order.setStatus(result.getString("status"));
        order.setSubtotal(result.getDouble("subtotal"));
        order.setDiscount(result.getDouble("discount"));
        order.setTax(result.getDouble("tax"));
        order.setTotal(result.getDouble("total"));
        order.setNotes(result.getString("notes"));
        order.setCreatedAt(result.getString("created_at"));
        order.setPaymentMethod(result.getString("method"));
        order.setAmountTendered(order.getTotal());
        return order;
    }
}

// ===== UserDAO =====

/** All database work for the "users" table. */
class UserDAO {

    private static final String COLUMNS =
            "id, full_name, username, password_hash, role, is_active";

    public User findByUsername(String username) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE username = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapRow(result) : null;
            }
        } catch (SQLException e) {
            System.out.println("UserDAO.findByUsername error: " + e.getMessage());
            return null;
        }
    }

    public List<User> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM users ORDER BY role, full_name";
        List<User> users = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                users.add(mapRow(result));
            }
        } catch (SQLException e) {
            System.out.println("UserDAO.findAll error: " + e.getMessage());
        }
        return users;
    }

    public boolean insert(User user) {
        String sql = "INSERT INTO users (full_name, username, password_hash, role, is_active) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getFullName());
            statement.setString(2, user.getUsername());
            statement.setString(3, user.getPasswordHash());
            statement.setString(4, user.getRole());
            statement.setInt(5, user.isActive() ? 1 : 0);
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("UserDAO.insert error: " + e.getMessage());
            return false;
        }
    }

    public boolean update(User user) {
        String sql = "UPDATE users SET full_name = ?, role = ?, is_active = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getFullName());
            statement.setString(2, user.getRole());
            statement.setInt(3, user.isActive() ? 1 : 0);
            statement.setInt(4, user.getId());
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("UserDAO.update error: " + e.getMessage());
            return false;
        }
    }

    public boolean updatePassword(int userId, String passwordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, passwordHash);
            statement.setInt(2, userId);
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("UserDAO.updatePassword error: " + e.getMessage());
            return false;
        }
    }

    private User mapRow(ResultSet result) throws SQLException {
        User user = new User();
        user.setId(result.getInt("id"));
        user.setFullName(result.getString("full_name"));
        user.setUsername(result.getString("username"));
        user.setPasswordHash(result.getString("password_hash"));
        user.setRole(result.getString("role"));
        user.setActive(result.getInt("is_active") == 1);
        return user;
    }
}

// ===== ProductDAO =====

/** All database work for products, categories, options and recipes. */
class ProductDAO {

    private static final String SELECT_PRODUCT =
            "SELECT p.id, p.name, p.category_id, p.price, p.description, p.image_path, "
          + "p.is_available, IFNULL(c.name, 'Uncategorized') AS category_name "
          + "FROM products p LEFT JOIN categories c ON c.id = p.category_id ";

    public List<Product> findAll() {
        return readProducts(SELECT_PRODUCT + "ORDER BY c.sort_order, p.name");
    }

    public List<Product> findAvailable() {
        return readProducts(SELECT_PRODUCT + "WHERE p.is_available = 1 ORDER BY c.sort_order, p.name");
    }

    public List<Product> findByName(String search) {
        String sql = SELECT_PRODUCT + "WHERE p.name LIKE ? ORDER BY p.name";
        List<Product> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + search + "%");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    products.add(mapProduct(result));
                }
            }
        } catch (SQLException e) {
            System.out.println("ProductDAO.findByName error: " + e.getMessage());
        }
        return products;
    }

    public Product findById(int id) {
        String sql = SELECT_PRODUCT + "WHERE p.id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapProduct(result) : null;
            }
        } catch (SQLException e) {
            System.out.println("ProductDAO.findById error: " + e.getMessage());
            return null;
        }
    }

    public boolean insert(Product product) {
        String sql = "INSERT INTO products (name, category_id, price, description, image_path, "
                   + "is_available) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            fillProduct(statement, product);
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("ProductDAO.insert error: " + e.getMessage());
            return false;
        }
    }

    public boolean update(Product product) {
        String sql = "UPDATE products SET name = ?, category_id = ?, price = ?, description = ?, "
                   + "image_path = ?, is_available = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            fillProduct(statement, product);
            statement.setInt(7, product.getId());
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("ProductDAO.update error: " + e.getMessage());
            return false;
        }
    }

    /** Removes the product. Past orders keep their own copy of the name and price. */
    public boolean delete(int productId) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("ProductDAO.delete error: " + e.getMessage());
            return false;
        }
    }

    public List<Category> findCategories() {
        String sql = "SELECT id, name FROM categories ORDER BY sort_order, name";
        List<Category> categories = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                categories.add(new Category(result.getInt("id"), result.getString("name")));
            }
        } catch (SQLException e) {
            System.out.println("ProductDAO.findCategories error: " + e.getMessage());
        }
        return categories;
    }

    /** Every customization group attached to one product, with its values. */
    public List<OptionGroup> findOptions(int productId) {
        String optionSql =
                "SELECT o.id, o.name, o.is_required, o.selection_type "
              + "FROM product_options o "
              + "JOIN product_option_links l ON l.option_id = o.id "
              + "WHERE l.product_id = ? ORDER BY o.id";

        String valueSql =
                "SELECT id, value_name, extra_price, is_default FROM product_option_values "
              + "WHERE option_id = ? ORDER BY id";

        List<OptionGroup> groups = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement optionStatement = connection.prepareStatement(optionSql);
             PreparedStatement valueStatement = connection.prepareStatement(valueSql)) {

            optionStatement.setInt(1, productId);

            try (ResultSet options = optionStatement.executeQuery()) {
                while (options.next()) {
                    OptionGroup group = new OptionGroup();
                    group.setId(options.getInt("id"));
                    group.setName(options.getString("name"));
                    group.setRequired(options.getInt("is_required") == 1);
                    group.setMultiple("Multiple".equalsIgnoreCase(options.getString("selection_type")));

                    valueStatement.setInt(1, group.getId());
                    try (ResultSet values = valueStatement.executeQuery()) {
                        while (values.next()) {
                            group.getValues().add(new OptionGroup.OptionValue(
                                    values.getInt("id"),
                                    values.getString("value_name"),
                                    values.getDouble("extra_price"),
                                    values.getInt("is_default") == 1));
                        }
                    }
                    groups.add(group);
                }
            }
        } catch (SQLException e) {
            System.out.println("ProductDAO.findOptions error: " + e.getMessage());
        }
        return groups;
    }

    public List<RecipeLine> findRecipe(int productId) {
        String sql =
                "SELECT r.ingredient_id, i.name, i.unit, r.quantity_used "
              + "FROM product_recipes r JOIN ingredients i ON i.id = r.ingredient_id "
              + "WHERE r.product_id = ? ORDER BY i.name";

        List<RecipeLine> lines = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    lines.add(new RecipeLine(
                            result.getInt("ingredient_id"),
                            result.getString("name"),
                            result.getString("unit"),
                            result.getDouble("quantity_used")));
                }
            }
        } catch (SQLException e) {
            System.out.println("ProductDAO.findRecipe error: " + e.getMessage());
        }
        return lines;
    }

    /** Replaces the whole recipe of one product inside a transaction. */
    public boolean saveRecipe(int productId, List<RecipeLine> lines) {
        String deleteSql = "DELETE FROM product_recipes WHERE product_id = ?";
        String insertSql = "INSERT INTO product_recipes (product_id, ingredient_id, quantity_used) "
                         + "VALUES (?, ?, ?)";

        try (Connection connection = DatabaseConnection.connect()) {
            connection.setAutoCommit(false);

            try (PreparedStatement delete = connection.prepareStatement(deleteSql)) {
                delete.setInt(1, productId);
                delete.executeUpdate();
            }

            try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                for (RecipeLine line : lines) {
                    if (line.getQuantityUsed() <= 0) {
                        continue;
                    }
                    insert.setInt(1, productId);
                    insert.setInt(2, line.getIngredientId());
                    insert.setDouble(3, line.getQuantityUsed());
                    insert.executeUpdate();
                }
            }

            connection.commit();
            return true;

        } catch (SQLException e) {
            System.out.println("ProductDAO.saveRecipe error: " + e.getMessage());
            return false;
        }
    }

    private List<Product> readProducts(String sql) {
        List<Product> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                products.add(mapProduct(result));
            }
        } catch (SQLException e) {
            System.out.println("ProductDAO.readProducts error: " + e.getMessage());
        }
        return products;
    }

    private void fillProduct(PreparedStatement statement, Product product) throws SQLException {
        statement.setString(1, product.getName());
        statement.setInt(2, product.getCategoryId());
        statement.setDouble(3, product.getPrice());
        statement.setString(4, product.getDescription());
        statement.setString(5, product.getImagePath());
        statement.setInt(6, product.isAvailable() ? 1 : 0);
    }

    private Product mapProduct(ResultSet result) throws SQLException {
        Product product = new Product();
        product.setId(result.getInt("id"));
        product.setName(result.getString("name"));
        product.setCategoryId(result.getInt("category_id"));
        product.setCategoryName(result.getString("category_name"));
        product.setPrice(result.getDouble("price"));
        product.setDescription(result.getString("description"));
        product.setImagePath(result.getString("image_path"));
        product.setAvailable(result.getInt("is_available") == 1);
        return product;
    }
}

// ===== InventoryDAO =====

/** All database work for ingredients and stock movements. */
class InventoryDAO {

    public List<Ingredient> findAll() {
        String sql = "SELECT id, name, unit, stock_qty, reorder_level, cost_per_unit "
                   + "FROM ingredients ORDER BY name";
        List<Ingredient> ingredients = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                ingredients.add(mapRow(result));
            }
        } catch (SQLException e) {
            System.out.println("InventoryDAO.findAll error: " + e.getMessage());
        }
        return ingredients;
    }

    public Ingredient findById(int id) {
        String sql = "SELECT id, name, unit, stock_qty, reorder_level, cost_per_unit "
                   + "FROM ingredients WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapRow(result) : null;
            }
        } catch (SQLException e) {
            System.out.println("InventoryDAO.findById error: " + e.getMessage());
            return null;
        }
    }

    public boolean insert(Ingredient ingredient) {
        String sql = "INSERT INTO ingredients (name, unit, stock_qty, reorder_level, cost_per_unit) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, ingredient.getName());
            statement.setString(2, ingredient.getUnit());
            statement.setDouble(3, ingredient.getStockQty());
            statement.setDouble(4, ingredient.getReorderLevel());
            statement.setDouble(5, ingredient.getCostPerUnit());
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("InventoryDAO.insert error: " + e.getMessage());
            return false;
        }
    }

    public boolean update(Ingredient ingredient) {
        String sql = "UPDATE ingredients SET name = ?, unit = ?, stock_qty = ?, "
                   + "reorder_level = ?, cost_per_unit = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, ingredient.getName());
            statement.setString(2, ingredient.getUnit());
            statement.setDouble(3, ingredient.getStockQty());
            statement.setDouble(4, ingredient.getReorderLevel());
            statement.setDouble(5, ingredient.getCostPerUnit());
            statement.setInt(6, ingredient.getId());
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("InventoryDAO.update error: " + e.getMessage());
            return false;
        }
    }

    /** Changes the stock by +delta or -delta and keeps a movement record. */
    public boolean adjustStock(int ingredientId, double delta, String type, String note) {
        String updateSql = "UPDATE ingredients SET stock_qty = stock_qty + ? WHERE id = ?";
        String logSql = "INSERT INTO inventory_movements (ingredient_id, change_qty, "
                      + "movement_type, notes) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.connect()) {
            connection.setAutoCommit(false);

            try (PreparedStatement update = connection.prepareStatement(updateSql);
                 PreparedStatement log = connection.prepareStatement(logSql)) {

                update.setDouble(1, delta);
                update.setInt(2, ingredientId);
                update.executeUpdate();

                log.setInt(1, ingredientId);
                log.setDouble(2, delta);
                log.setString(3, type);
                log.setString(4, note);
                log.executeUpdate();
            }

            connection.commit();
            return true;

        } catch (SQLException e) {
            System.out.println("InventoryDAO.adjustStock error: " + e.getMessage());
            return false;
        }
    }

    /** The most recent stock movements, for the Inventory screen. */
    public List<String[]> recentMovements(int limit) {
        String sql =
                "SELECT m.created_at, i.name, m.change_qty, i.unit, m.movement_type, m.notes "
              + "FROM inventory_movements m JOIN ingredients i ON i.id = m.ingredient_id "
              + "ORDER BY m.id DESC LIMIT ?";
        List<String[]> rows = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, limit);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new String[]{
                        result.getString(1),
                        result.getString(2),
                        String.format("%.2f %s", result.getDouble(3), result.getString(4)),
                        result.getString(5),
                        result.getString(6) == null ? "" : result.getString(6)
                    });
                }
            }
        } catch (SQLException e) {
            System.out.println("InventoryDAO.recentMovements error: " + e.getMessage());
        }
        return rows;
    }

    private Ingredient mapRow(ResultSet result) throws SQLException {
        Ingredient ingredient = new Ingredient();
        ingredient.setId(result.getInt("id"));
        ingredient.setName(result.getString("name"));
        ingredient.setUnit(result.getString("unit"));
        ingredient.setStockQty(result.getDouble("stock_qty"));
        ingredient.setReorderLevel(result.getDouble("reorder_level"));
        ingredient.setCostPerUnit(result.getDouble("cost_per_unit"));
        return ingredient;
    }
}

// ===== CustomerDAO =====

/** All database work for customers and loyalty points. */
class CustomerDAO {

    public List<Customer> findAll() {
        String sql = "SELECT id, name, phone, points FROM customers ORDER BY name";
        List<Customer> customers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                customers.add(mapRow(result));
            }
        } catch (SQLException e) {
            System.out.println("CustomerDAO.findAll error: " + e.getMessage());
        }
        return customers;
    }

    public Customer findById(int id) {
        String sql = "SELECT id, name, phone, points FROM customers WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapRow(result) : null;
            }
        } catch (SQLException e) {
            System.out.println("CustomerDAO.findById error: " + e.getMessage());
            return null;
        }
    }

    public boolean insert(Customer customer) {
        String sql = "INSERT INTO customers (name, phone, points) VALUES (?, ?, ?)";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customer.getName());
            statement.setString(2, customer.getPhone());
            statement.setInt(3, customer.getPoints());
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("CustomerDAO.insert error: " + e.getMessage());
            return false;
        }
    }

    public boolean update(Customer customer) {
        String sql = "UPDATE customers SET name = ?, phone = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customer.getName());
            statement.setString(2, customer.getPhone());
            statement.setInt(3, customer.getId());
            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("CustomerDAO.update error: " + e.getMessage());
            return false;
        }
    }

    /** Adds (or subtracts) points and writes one loyalty history row. */
    public boolean addPoints(int customerId, int change, Integer orderId, String reason) {
        String updateSql = "UPDATE customers SET points = points + ? WHERE id = ?";
        String logSql = "INSERT INTO loyalty_transactions (customer_id, order_id, points_change, "
                      + "reason) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.connect()) {
            connection.setAutoCommit(false);

            try (PreparedStatement update = connection.prepareStatement(updateSql);
                 PreparedStatement log = connection.prepareStatement(logSql)) {

                update.setInt(1, change);
                update.setInt(2, customerId);
                update.executeUpdate();

                log.setInt(1, customerId);
                // A points entry does not always come from an order (for example a promo).
                if (orderId == null || orderId <= 0) {
                    log.setNull(2, java.sql.Types.INTEGER);
                } else {
                    log.setInt(2, orderId);
                }
                log.setInt(3, change);
                log.setString(4, reason);
                log.executeUpdate();
            }

            connection.commit();
            return true;

        } catch (SQLException e) {
            System.out.println("CustomerDAO.addPoints error: " + e.getMessage());
            return false;
        }
    }

    /** Loyalty history for one customer: {date, points, reason}. */
    public List<String[]> findHistory(int customerId) {
        String sql = "SELECT created_at, points_change, reason FROM loyalty_transactions "
                   + "WHERE customer_id = ? ORDER BY id DESC";
        List<String[]> rows = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new String[]{
                        result.getString(1),
                        String.valueOf(result.getInt(2)),
                        result.getString(3) == null ? "" : result.getString(3)
                    });
                }
            }
        } catch (SQLException e) {
            System.out.println("CustomerDAO.findHistory error: " + e.getMessage());
        }
        return rows;
    }

    private Customer mapRow(ResultSet result) throws SQLException {
        Customer customer = new Customer();
        customer.setId(result.getInt("id"));
        customer.setName(result.getString("name"));
        customer.setPhone(result.getString("phone"));
        customer.setPoints(result.getInt("points"));
        return customer;
    }
}

// ===== SettingsDAO =====

/** Reads and writes the key/value rows of system_settings. */
class SettingsDAO {

    public String get(String key, String defaultValue) {
        String sql = "SELECT setting_value FROM system_settings WHERE setting_key = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, key);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : defaultValue;
            }
        } catch (SQLException e) {
            System.out.println("SettingsDAO.get error: " + e.getMessage());
            return defaultValue;
        }
    }

    public boolean set(String key, String value) {
        String sql = "INSERT INTO system_settings (setting_key, setting_value) VALUES (?, ?) "
                   + "ON CONFLICT(setting_key) DO UPDATE SET setting_value = excluded.setting_value";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, key);
            statement.setString(2, value);
            statement.executeUpdate();
            return true;

        } catch (SQLException e) {
            System.out.println("SettingsDAO.set error: " + e.getMessage());
            return false;
        }
    }

    public Map<String, String> all() {
        String sql = "SELECT setting_key, setting_value FROM system_settings ORDER BY setting_key";
        Map<String, String> settings = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                settings.put(result.getString(1), result.getString(2));
            }
        } catch (SQLException e) {
            System.out.println("SettingsDAO.all error: " + e.getMessage());
        }
        return settings;
    }
}

// ===== ReportDAO =====

/** Read-only SQL used by the dashboard cards and the reports screen. */
class ReportDAO {

    /** Total of every order that was not voided. */
    public double totalSales(String fromDate, String toDate) {
        String sql = "SELECT IFNULL(SUM(total), 0) FROM orders "
                   + "WHERE status <> 'Void' AND created_at BETWEEN ? AND ?";
        return scalar(sql, fromDate + " 00:00:00", toDate + " 23:59:59");
    }

    public int orderCount(String fromDate, String toDate) {
        String sql = "SELECT COUNT(*) FROM orders "
                   + "WHERE status <> 'Void' AND created_at BETWEEN ? AND ?";
        return (int) scalar(sql, fromDate + " 00:00:00", toDate + " 23:59:59");
    }

    public int itemsSold(String fromDate, String toDate) {
        String sql = "SELECT IFNULL(SUM(i.quantity), 0) FROM order_items i "
                   + "JOIN orders o ON o.id = i.order_id "
                   + "WHERE o.status <> 'Void' AND o.created_at BETWEEN ? AND ?";
        return (int) scalar(sql, fromDate + " 00:00:00", toDate + " 23:59:59");
    }

    /** Day -> total sales, oldest day first. */
    public Map<String, Double> salesByDay(String fromDate, String toDate) {
        String sql = "SELECT substr(created_at, 1, 10) AS day, SUM(total) AS total FROM orders "
                   + "WHERE status <> 'Void' AND created_at BETWEEN ? AND ? "
                   + "GROUP BY day ORDER BY day";
        Map<String, Double> series = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, fromDate + " 00:00:00");
            statement.setString(2, toDate + " 23:59:59");

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    series.put(result.getString("day"), result.getDouble("total"));
                }
            }
        } catch (SQLException e) {
            System.out.println("ReportDAO.salesByDay error: " + e.getMessage());
        }
        return series;
    }

    /** Rows of {product name, quantity sold, revenue}. */
    public List<String[]> topProducts(String fromDate, String toDate, int limit) {
        String sql = "SELECT i.product_name, SUM(i.quantity) AS qty, SUM(i.line_total) AS revenue "
                   + "FROM order_items i JOIN orders o ON o.id = i.order_id "
                   + "WHERE o.status <> 'Void' AND o.created_at BETWEEN ? AND ? "
                   + "GROUP BY i.product_name ORDER BY qty DESC LIMIT ?";
        List<String[]> rows = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, fromDate + " 00:00:00");
            statement.setString(2, toDate + " 23:59:59");
            statement.setInt(3, limit);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new String[]{
                        result.getString("product_name"),
                        String.valueOf(result.getInt("qty")),
                        String.format("%,.2f", result.getDouble("revenue"))
                    });
                }
            }
        } catch (SQLException e) {
            System.out.println("ReportDAO.topProducts error: " + e.getMessage());
        }
        return rows;
    }

    /** Payment method -> total collected. */
    public Map<String, Double> paymentMix(String fromDate, String toDate) {
        String sql = "SELECT IFNULL(p.method, 'Unpaid') AS method, SUM(o.total) AS total "
                   + "FROM orders o LEFT JOIN payments p ON p.order_id = o.id "
                   + "WHERE o.status <> 'Void' AND o.created_at BETWEEN ? AND ? "
                   + "GROUP BY method ORDER BY total DESC";
        Map<String, Double> mix = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, fromDate + " 00:00:00");
            statement.setString(2, toDate + " 23:59:59");

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    mix.put(result.getString("method"), result.getDouble("total"));
                }
            }
        } catch (SQLException e) {
            System.out.println("ReportDAO.paymentMix error: " + e.getMessage());
        }
        return mix;
    }

    public int lowStockCount() {
        String sql = "SELECT COUNT(*) FROM ingredients WHERE stock_qty <= reorder_level";
        return (int) scalar(sql);
    }

    public int customerCount() {
        String sql = "SELECT COUNT(*) FROM customers";
        return (int) scalar(sql);
    }

    private double scalar(String sql, Object... values) {
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getDouble(1) : 0;
            }
        } catch (SQLException e) {
            System.out.println("ReportDAO.scalar error: " + e.getMessage());
            return 0;
        }
    }
}
