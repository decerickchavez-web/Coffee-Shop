/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 2 of 10: DatabaseConnection.java
 * The single database connection plus the 18 tables and the demo data.
 * Classes in this file: DatabaseConnection, DatabaseSetup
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

// ===== DatabaseConnection =====

/**
 * The single place that opens the SQLite database file.
 * Every DAO calls DatabaseConnection.connect().
 */
public class DatabaseConnection {

    // The "database" folder sits inside the BeanVoyage project folder.
    public static final String DATABASE_FOLDER = "database";
    public static final String DATABASE_FILE = "beanvoyage.db";

    // jdbc:sqlite:<path to the file>
    private static final String URL =
            "jdbc:sqlite:" + DATABASE_FOLDER + "/" + DATABASE_FILE;

    private DatabaseConnection() {
        // Utility class: no objects needed.
    }

    /** Opens a connection. The database file is created on first use. */
    public static Connection connect() throws SQLException {
        createFolderIfMissing();

        Connection connection = DriverManager.getConnection(URL);

        // SQLite ignores foreign keys unless we switch them on per connection.
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    /** Used by the backup/restore feature in Settings. */
    public static File databaseFile() {
        return new File(DATABASE_FOLDER, DATABASE_FILE);
    }

    private static void createFolderIfMissing() {
        File folder = new File(DATABASE_FOLDER);
        if (!folder.exists()) {
            folder.mkdirs();
        }
    }
}

// ===== DatabaseSetup =====

/**
 * Creates every table and fills the demo data the first time the program runs.
 * Every statement is safe to run again: nothing is duplicated or deleted.
 */
class DatabaseSetup {

    private static final String[] TABLES = {

        """
        CREATE TABLE IF NOT EXISTS users (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            full_name     TEXT    NOT NULL,
            username      TEXT    NOT NULL UNIQUE,
            password_hash TEXT    NOT NULL,
            role          TEXT    NOT NULL CHECK (role IN ('Manager', 'Cashier')),
            is_active     INTEGER NOT NULL DEFAULT 1,
            created_at    TEXT    NOT NULL DEFAULT (datetime('now', 'localtime'))
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS employees (
            id        INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id   INTEGER UNIQUE,
            position  TEXT,
            phone     TEXT,
            address   TEXT,
            hire_date TEXT,
            salary    REAL NOT NULL DEFAULT 0,
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS categories (
            id         INTEGER PRIMARY KEY AUTOINCREMENT,
            name       TEXT NOT NULL UNIQUE,
            sort_order INTEGER NOT NULL DEFAULT 0
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS products (
            id           INTEGER PRIMARY KEY AUTOINCREMENT,
            name         TEXT    NOT NULL,
            category_id  INTEGER,
            price        REAL    NOT NULL DEFAULT 0,
            description  TEXT,
            image_path   TEXT,
            is_available INTEGER NOT NULL DEFAULT 1,
            created_at   TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
            FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS product_options (
            id             INTEGER PRIMARY KEY AUTOINCREMENT,
            name           TEXT    NOT NULL UNIQUE,
            selection_type TEXT    NOT NULL DEFAULT 'Single'
                           CHECK (selection_type IN ('Single', 'Multiple')),
            is_required    INTEGER NOT NULL DEFAULT 0
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS product_option_values (
            id          INTEGER PRIMARY KEY AUTOINCREMENT,
            option_id   INTEGER NOT NULL,
            value_name  TEXT    NOT NULL,
            extra_price REAL    NOT NULL DEFAULT 0,
            is_default  INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY (option_id) REFERENCES product_options(id) ON DELETE CASCADE
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS product_option_links (
            product_id INTEGER NOT NULL,
            option_id  INTEGER NOT NULL,
            PRIMARY KEY (product_id, option_id),
            FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
            FOREIGN KEY (option_id)  REFERENCES product_options(id) ON DELETE CASCADE
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS ingredients (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            name          TEXT NOT NULL UNIQUE,
            unit          TEXT NOT NULL DEFAULT 'pcs',
            stock_qty     REAL NOT NULL DEFAULT 0,
            reorder_level REAL NOT NULL DEFAULT 0,
            cost_per_unit REAL NOT NULL DEFAULT 0
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS product_recipes (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            product_id    INTEGER NOT NULL,
            ingredient_id INTEGER NOT NULL,
            quantity_used REAL    NOT NULL DEFAULT 0,
            UNIQUE (product_id, ingredient_id),
            FOREIGN KEY (product_id)    REFERENCES products(id) ON DELETE CASCADE,
            FOREIGN KEY (ingredient_id) REFERENCES ingredients(id) ON DELETE CASCADE
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS inventory_movements (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            ingredient_id INTEGER NOT NULL,
            change_qty    REAL    NOT NULL,
            movement_type TEXT    NOT NULL,
            notes         TEXT,
            created_at    TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
            FOREIGN KEY (ingredient_id) REFERENCES ingredients(id) ON DELETE CASCADE
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS customers (
            id         INTEGER PRIMARY KEY AUTOINCREMENT,
            name       TEXT NOT NULL,
            phone      TEXT UNIQUE,
            points     INTEGER NOT NULL DEFAULT 0,
            created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS orders (
            id           INTEGER PRIMARY KEY AUTOINCREMENT,
            order_number TEXT    NOT NULL UNIQUE,
            customer_id  INTEGER,
            user_id      INTEGER,
            order_type   TEXT    NOT NULL DEFAULT 'Dine-in',
            status       TEXT    NOT NULL DEFAULT 'Pending'
                         CHECK (status IN ('Pending', 'Preparing', 'Ready', 'Completed', 'Void')),
            subtotal     REAL    NOT NULL DEFAULT 0,
            discount     REAL    NOT NULL DEFAULT 0,
            tax          REAL    NOT NULL DEFAULT 0,
            total        REAL    NOT NULL DEFAULT 0,
            notes        TEXT,
            created_at   TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
            FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL,
            FOREIGN KEY (user_id)     REFERENCES users(id)     ON DELETE SET NULL
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS order_items (
            id           INTEGER PRIMARY KEY AUTOINCREMENT,
            order_id     INTEGER NOT NULL,
            product_id   INTEGER,
            product_name TEXT    NOT NULL,
            unit_price   REAL    NOT NULL DEFAULT 0,
            quantity     INTEGER NOT NULL DEFAULT 1,
            line_total   REAL    NOT NULL DEFAULT 0,
            notes        TEXT,
            FOREIGN KEY (order_id)   REFERENCES orders(id)   ON DELETE CASCADE,
            FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE SET NULL
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS order_customizations (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            order_item_id INTEGER NOT NULL,
            option_name   TEXT    NOT NULL,
            value_name    TEXT    NOT NULL,
            extra_price   REAL    NOT NULL DEFAULT 0,
            FOREIGN KEY (order_item_id) REFERENCES order_items(id) ON DELETE CASCADE
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS payments (
            id              INTEGER PRIMARY KEY AUTOINCREMENT,
            order_id        INTEGER NOT NULL,
            method          TEXT    NOT NULL CHECK (method IN ('Cash', 'GCash', 'Card')),
            amount_tendered REAL    NOT NULL DEFAULT 0,
            change_amount   REAL    NOT NULL DEFAULT 0,
            paid_at         TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
            FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS loyalty_transactions (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            customer_id   INTEGER NOT NULL,
            order_id      INTEGER,
            points_change INTEGER NOT NULL,
            reason        TEXT,
            created_at    TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
            FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
            FOREIGN KEY (order_id)    REFERENCES orders(id)    ON DELETE SET NULL
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS activity_logs (
            id         INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id    INTEGER,
            action     TEXT NOT NULL,
            details    TEXT,
            created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
        )
        """,

        """
        CREATE TABLE IF NOT EXISTS system_settings (
            setting_key   TEXT PRIMARY KEY,
            setting_value TEXT
        )
        """
    };

    private DatabaseSetup() {
        // Utility class: no objects needed.
    }

    // ------------------------------------------------------------------
    //  START UP
    // ------------------------------------------------------------------

    /** Called once from BeanVoyage.main(). */
    public static void setup() throws SQLException {
        createTables();

        try (Connection connection = DatabaseConnection.connect()) {
            seedSettings(connection);
            seedUsers(connection);
            seedCatalog(connection);
        }

        System.out.println("Bean Voyage database is ready.");
    }

    public static void createTables() throws SQLException {
        try (Connection connection = DatabaseConnection.connect();
             Statement statement = connection.createStatement()) {

            for (String sql : TABLES) {
                statement.execute(sql);
            }
        }
        System.out.println("Connected to database/" + DatabaseConnection.DATABASE_FILE);
        System.out.println("All " + TABLES.length + " tables are ready.");
    }

    // ------------------------------------------------------------------
    //  DEMO DATA
    // ------------------------------------------------------------------

    private static void seedSettings(Connection connection) throws SQLException {
        if (count(connection, "system_settings") > 0) {
            return;
        }
        exec(connection, "INSERT INTO system_settings VALUES (?, ?)", "shop_name", "Bean Voyage");
        exec(connection, "INSERT INTO system_settings VALUES (?, ?)", "shop_address", "12 Harbor Lane, Seaside District, Manila");
        exec(connection, "INSERT INTO system_settings VALUES (?, ?)", "shop_contact", "0917 555 0142");
        exec(connection, "INSERT INTO system_settings VALUES (?, ?)", "tax_rate", "0");
        exec(connection, "INSERT INTO system_settings VALUES (?, ?)", "receipt_footer", "Thank you for sailing with Bean Voyage!");
        exec(connection, "INSERT INTO system_settings VALUES (?, ?)", "points_per_50", "1");
        exec(connection, "INSERT INTO system_settings VALUES (?, ?)", "point_value", "1.00");
        System.out.println("Shop settings created.");
    }

    private static void seedUsers(Connection connection) throws SQLException {
        if (count(connection, "users") > 0) {
            return;
        }

        String sql = "INSERT INTO users (full_name, username, password_hash, role) VALUES (?, ?, ?, ?)";

        exec(connection, sql, "Maria Santos", "manager", PasswordUtil.hash("manager123"), "Manager");
        exec(connection, sql, "Juan Dela Cruz", "cashier", PasswordUtil.hash("cashier123"), "Cashier");

        // A little staff information for the Employee module.
        exec(connection,
                "INSERT INTO employees (user_id, position, phone, hire_date, salary) "
              + "SELECT id, 'Store Manager', '0917 555 0100', '2024-01-15', 32000 FROM users WHERE username = 'manager'");
        exec(connection,
                "INSERT INTO employees (user_id, position, phone, hire_date, salary) "
              + "SELECT id, 'Barista / Cashier', '0917 555 0101', '2024-06-01', 21000 FROM users WHERE username = 'cashier'");

        System.out.println("Demo accounts created (manager / cashier).");
    }

    private static void seedCatalog(Connection connection) throws SQLException {
        if (count(connection, "categories") > 0) {
            return;
        }

        int hotCoffee  = insertCategory(connection, "Hot Coffee", 1);
        int icedCoffee = insertCategory(connection, "Iced Coffee", 2);
        int nonCoffee  = insertCategory(connection, "Non-Coffee", 3);
        int tea        = insertCategory(connection, "Tea", 4);
        int pastries   = insertCategory(connection, "Pastries", 5);
        int snacks     = insertCategory(connection, "Snacks", 6);

        Map<String, Integer> products = new LinkedHashMap<>();

        products.put("Espresso", insertProduct(connection, "Espresso", hotCoffee, 95.00,
                "Double shot of our house blend"));
        products.put("Americano", insertProduct(connection, "Americano", hotCoffee, 105.00,
                "Espresso lengthened with hot water"));
        products.put("Cappuccino", insertProduct(connection, "Cappuccino", hotCoffee, 135.00,
                "Espresso with steamed milk foam"));
        products.put("Caramel Latte", insertProduct(connection, "Caramel Latte", hotCoffee, 155.00,
                "Latte finished with caramel syrup"));
        products.put("Iced Americano", insertProduct(connection, "Iced Americano", icedCoffee, 115.00,
                "Chilled espresso over ice"));
        products.put("Iced Latte", insertProduct(connection, "Iced Latte", icedCoffee, 145.00,
                "Espresso and cold milk"));
        products.put("Cold Brew", insertProduct(connection, "Cold Brew", icedCoffee, 150.00,
                "Steeped for eighteen hours"));
        products.put("Matcha Latte", insertProduct(connection, "Matcha Latte", nonCoffee, 165.00,
                "Japanese matcha with milk"));
        products.put("Hot Chocolate", insertProduct(connection, "Hot Chocolate", nonCoffee, 140.00,
                "Rich cocoa with steamed milk"));
        products.put("Peach Tea", insertProduct(connection, "Peach Tea", tea, 120.00,
                "Peach infused black tea"));
        products.put("Butter Croissant", insertProduct(connection, "Butter Croissant", pastries, 95.00,
                "Flaky, baked fresh daily"));
        products.put("Blueberry Muffin", insertProduct(connection, "Blueberry Muffin", pastries, 85.00,
                "Soft muffin with real blueberries"));
        products.put("Club Sandwich", insertProduct(connection, "Club Sandwich", snacks, 160.00,
                "Ham, cheese and fresh greens"));

        // Only drinks get the drink customization menus.
        List<Integer> drinkIds = new ArrayList<>();
        String[] drinkNames = {"Espresso", "Americano", "Cappuccino", "Caramel Latte",
            "Iced Americano", "Iced Latte", "Cold Brew", "Matcha Latte", "Hot Chocolate", "Peach Tea"};
        for (String drinkName : drinkNames) {
            drinkIds.add(products.get(drinkName));
        }

        int size = insertOption(connection, "Size", "Single", true);
        insertOptionValue(connection, size, "Regular", 0.00, true);
        insertOptionValue(connection, size, "Large", 20.00, false);

        int sugar = insertOption(connection, "Sugar Level", "Single", true);
        insertOptionValue(connection, sugar, "0%", 0.00, true);
        insertOptionValue(connection, sugar, "25%", 0.00, false);
        insertOptionValue(connection, sugar, "50%", 0.00, false);
        insertOptionValue(connection, sugar, "100%", 0.00, false);

        int ice = insertOption(connection, "Ice Level", "Single", true);
        insertOptionValue(connection, ice, "Hot", 0.00, true);
        insertOptionValue(connection, ice, "Less Ice", 0.00, false);
        insertOptionValue(connection, ice, "Normal Ice", 0.00, false);

        int milk = insertOption(connection, "Milk", "Single", true);
        insertOptionValue(connection, milk, "Whole Milk", 0.00, true);
        insertOptionValue(connection, milk, "Oat Milk", 25.00, false);
        insertOptionValue(connection, milk, "Almond Milk", 25.00, false);

        int shots = insertOption(connection, "Extra Shots", "Single", false);
        insertOptionValue(connection, shots, "None", 0.00, true);
        insertOptionValue(connection, shots, "Extra Shot", 25.00, false);

        int addons = insertOption(connection, "Add-ons", "Multiple", false);
        insertOptionValue(connection, addons, "Extra Caramel", 15.00, false);
        insertOptionValue(connection, addons, "Whipped Cream", 20.00, false);
        insertOptionValue(connection, addons, "Vanilla Syrup", 15.00, false);

        int[] optionIds = {size, sugar, ice, milk, shots, addons};
        for (Integer productId : drinkIds) {
            for (int optionId : optionIds) {
                exec(connection,
                        "INSERT INTO product_option_links (product_id, option_id) VALUES (?, ?)",
                        productId, optionId);
            }
        }

        seedInventory(connection, products);
        System.out.println("Menu, options and ingredients created.");
    }

    private static void seedInventory(Connection connection, Map<String, Integer> products)
            throws SQLException {

        if (count(connection, "ingredients") > 0) {
            return;
        }

        Map<String, Integer> items = new LinkedHashMap<>();
        items.put("Espresso Beans", insertIngredient(connection, "Espresso Beans", "g", 5000, 1000, 1.20));
        items.put("Milk", insertIngredient(connection, "Milk", "ml", 10000, 2000, 0.12));
        items.put("Sugar Syrup", insertIngredient(connection, "Sugar Syrup", "ml", 3000, 500, 0.15));
        items.put("Caramel Syrup", insertIngredient(connection, "Caramel Syrup", "ml", 2000, 400, 0.35));
        items.put("Matcha Powder", insertIngredient(connection, "Matcha Powder", "g", 1000, 200, 2.50));
        items.put("Cocoa Powder", insertIngredient(connection, "Cocoa Powder", "g", 800, 150, 2.20));
        items.put("Tea Bags", insertIngredient(connection, "Tea Bags", "pcs", 200, 50, 8.00));
        items.put("Croissant", insertIngredient(connection, "Croissant", "pcs", 40, 10, 45.00));
        items.put("Muffin", insertIngredient(connection, "Muffin", "pcs", 40, 10, 38.00));
        items.put("Bread", insertIngredient(connection, "Bread", "pcs", 30, 10, 30.00));
        items.put("Ham", insertIngredient(connection, "Ham", "g", 1500, 300, 1.80));
        items.put("Cheese", insertIngredient(connection, "Cheese", "g", 1200, 250, 2.10));

        addRecipe(connection, products.get("Espresso"), items.get("Espresso Beans"), 18);
        addRecipe(connection, products.get("Americano"), items.get("Espresso Beans"), 18);
        addRecipe(connection, products.get("Cappuccino"), items.get("Espresso Beans"), 18);
        addRecipe(connection, products.get("Cappuccino"), items.get("Milk"), 150);
        addRecipe(connection, products.get("Caramel Latte"), items.get("Espresso Beans"), 18);
        addRecipe(connection, products.get("Caramel Latte"), items.get("Milk"), 150);
        addRecipe(connection, products.get("Caramel Latte"), items.get("Caramel Syrup"), 20);
        addRecipe(connection, products.get("Iced Americano"), items.get("Espresso Beans"), 18);
        addRecipe(connection, products.get("Iced Latte"), items.get("Espresso Beans"), 18);
        addRecipe(connection, products.get("Iced Latte"), items.get("Milk"), 150);
        addRecipe(connection, products.get("Cold Brew"), items.get("Espresso Beans"), 25);
        addRecipe(connection, products.get("Matcha Latte"), items.get("Matcha Powder"), 8);
        addRecipe(connection, products.get("Matcha Latte"), items.get("Milk"), 200);
        addRecipe(connection, products.get("Hot Chocolate"), items.get("Cocoa Powder"), 20);
        addRecipe(connection, products.get("Hot Chocolate"), items.get("Milk"), 180);
        addRecipe(connection, products.get("Peach Tea"), items.get("Tea Bags"), 1);
        addRecipe(connection, products.get("Butter Croissant"), items.get("Croissant"), 1);
        addRecipe(connection, products.get("Blueberry Muffin"), items.get("Muffin"), 1);
        addRecipe(connection, products.get("Club Sandwich"), items.get("Bread"), 2);
        addRecipe(connection, products.get("Club Sandwich"), items.get("Ham"), 60);
        addRecipe(connection, products.get("Club Sandwich"), items.get("Cheese"), 30);
    }

    // ------------------------------------------------------------------
    //  SMALL HELPERS
    // ------------------------------------------------------------------

    private static int insertCategory(Connection connection, String name, int sortOrder)
            throws SQLException {
        exec(connection, "INSERT INTO categories (name, sort_order) VALUES (?, ?)", name, sortOrder);
        return lastId(connection);
    }

    private static int insertProduct(Connection connection, String name, int categoryId,
                                     double price, String description) throws SQLException {
        exec(connection,
                "INSERT INTO products (name, category_id, price, description) VALUES (?, ?, ?, ?)",
                name, categoryId, price, description);
        return lastId(connection);
    }

    private static int insertOption(Connection connection, String name, String type, boolean required)
            throws SQLException {
        exec(connection,
                "INSERT INTO product_options (name, selection_type, is_required) VALUES (?, ?, ?)",
                name, type, required ? 1 : 0);
        return lastId(connection);
    }

    private static void insertOptionValue(Connection connection, int optionId, String value,
                                          double extraPrice, boolean isDefault) throws SQLException {
        exec(connection,
                "INSERT INTO product_option_values (option_id, value_name, extra_price, is_default) "
              + "VALUES (?, ?, ?, ?)",
                optionId, value, extraPrice, isDefault ? 1 : 0);
    }

    private static int insertIngredient(Connection connection, String name, String unit,
                                        double stock, double reorder, double cost)
            throws SQLException {
        exec(connection,
                "INSERT INTO ingredients (name, unit, stock_qty, reorder_level, cost_per_unit) "
              + "VALUES (?, ?, ?, ?, ?)",
                name, unit, stock, reorder, cost);
        return lastId(connection);
    }

    private static void addRecipe(Connection connection, Integer productId, Integer ingredientId,
                                  double quantity) throws SQLException {
        if (productId == null || ingredientId == null) {
            return;
        }
        exec(connection,
                "INSERT INTO product_recipes (product_id, ingredient_id, quantity_used) "
              + "VALUES (?, ?, ?)",
                productId, ingredientId, quantity);
    }

    private static void exec(Connection connection, String sql, Object... values)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    private static int lastId(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    private static int count(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return result.next() ? result.getInt(1) : 0;
        }
    }
}
