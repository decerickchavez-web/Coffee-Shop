/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 3 of 10: Product.java
 * The data classes (models) - plain objects that only hold values.
 * Classes in this file: Product, Category, Ingredient, Customer, User, Order, OrderItem, CartItem, OptionGroup, RecipeLine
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

// ===== Product =====

/** One menu item (coffee, tea, pastry, snack). */
public class Product {

    private int id;
    private String name;
    private int categoryId;
    private String categoryName = "";
    private double price;
    private String description = "";
    private String imagePath = "";
    private boolean available = true;

    public Product() {
    }

    public Product(String name, int categoryId, double price) {
        this.name = name;
        this.categoryId = categoryId;
        this.price = price;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath == null ? "" : imagePath;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public String toString() {
        return name;
    }
}

// ===== Category =====

/** A product group such as Hot Coffee or Pastries. */
class Category {

    private int id;
    private String name;

    public Category() {
    }

    public Category(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}

// ===== Ingredient =====

/** A stock item such as espresso beans or milk. */
class Ingredient {

    private int id;
    private String name;
    private String unit = "pcs";
    private double stockQty;
    private double reorderLevel;
    private double costPerUnit;

    public Ingredient() {
    }

    public Ingredient(String name, String unit, double stockQty, double reorderLevel,
                      double costPerUnit) {
        this.name = name;
        this.unit = unit;
        this.stockQty = stockQty;
        this.reorderLevel = reorderLevel;
        this.costPerUnit = costPerUnit;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public double getStockQty() {
        return stockQty;
    }

    public void setStockQty(double stockQty) {
        this.stockQty = stockQty;
    }

    public double getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(double reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public double getCostPerUnit() {
        return costPerUnit;
    }

    public void setCostPerUnit(double costPerUnit) {
        this.costPerUnit = costPerUnit;
    }

    /** True when the stock is at or below the reorder level. */
    public boolean isLowStock() {
        return stockQty <= reorderLevel;
    }

    @Override
    public String toString() {
        return name;
    }
}

// ===== Customer =====

/** A loyalty member. One point is earned per ₱50 spent. */
class Customer {

    private int id;
    private String name;
    private String phone = "";
    private int points;

    public Customer() {
    }

    public Customer(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? "" : phone;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    @Override
    public String toString() {
        return name + " (" + points + " pts)";
    }
}

// ===== User =====

/** One row of the "users" table. Holds data only. */
class User {

    private int id;
    private String fullName;
    private String username;
    private String passwordHash;
    private String role;          // "Manager" or "Cashier"
    private boolean active = true;

    public User() {
    }

    public User(String fullName, String username, String passwordHash, String role) {
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /** Managers see every menu; cashiers see only the selling screens. */
    public boolean isManager() {
        return "Manager".equalsIgnoreCase(role);
    }

    @Override
    public String toString() {
        return fullName + " (" + role + ")";
    }
}

// ===== Order =====

/** One customer order (a receipt in progress or finished). */
class Order {

    private int id;
    private String orderNumber = "";
    private int customerId;
    private String customerName = "";
    private int userId;
    private String cashierName = "";
    private String orderType = "Dine-in";
    private String status = "Pending";
    private double subtotal;
    private double discount;
    private double tax;
    private double total;
    private String notes = "";
    private String createdAt = "";
    private String paymentMethod = "";
    private double amountTendered;
    private double changeAmount;

    private final List<OrderItem> items = new ArrayList<>();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName == null ? "" : customerName;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getCashierName() {
        return cashierName;
    }

    public void setCashierName(String cashierName) {
        this.cashierName = cashierName == null ? "" : cashierName;
    }

    public String getOrderType() {
        return orderType;
    }

    public void setOrderType(String orderType) {
        this.orderType = orderType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(double subtotal) {
        this.subtotal = subtotal;
    }

    public double getDiscount() {
        return discount;
    }

    public void setDiscount(double discount) {
        this.discount = discount;
    }

    public double getTax() {
        return tax;
    }

    public void setTax(double tax) {
        this.tax = tax;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt == null ? "" : createdAt;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod == null ? "" : paymentMethod;
    }

    public double getAmountTendered() {
        return amountTendered;
    }

    public void setAmountTendered(double amountTendered) {
        this.amountTendered = amountTendered;
    }

    public double getChangeAmount() {
        return changeAmount;
    }

    public void setChangeAmount(double changeAmount) {
        this.changeAmount = changeAmount;
    }

    public List<OrderItem> getItems() {
        return items;
    }
}

// ===== OrderItem =====

/** One line of an order. Keeps its customizations as small text triples. */
class OrderItem {

    private int id;
    private int orderId;
    private int productId;
    private String productName;
    private double unitPrice;
    private int quantity = 1;
    private String notes = "";

    /** Each entry is {optionName, valueName, extraPrice}. */
    private final List<String[]> customizations = new ArrayList<>();

    public OrderItem() {
    }

    public OrderItem(int productId, String productName, double unitPrice, int quantity) {
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public List<String[]> getCustomizations() {
        return customizations;
    }

    public void addCustomization(String optionName, String valueName, double extraPrice) {
        customizations.add(new String[]{optionName, valueName, String.valueOf(extraPrice)});
    }

    public double getLineTotal() {
        return unitPrice * quantity;
    }

    /** "Size: Large, Sugar Level: 50%" - used on receipts and kitchen tickets. */
    public String customizationText() {
        if (customizations.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (String[] entry : customizations) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(entry[0]).append(": ").append(entry[1]);
        }
        return text.toString();
    }
}

// ===== CartItem =====

/** One line in the POS cart (not yet saved to the database). */
class CartItem {

    private final Product product;
    private int quantity = 1;
    private double extraPrice;

    /** Each entry is {optionName, valueName, extraPrice}. */
    private final List<String[]> customizations = new ArrayList<>();

    public CartItem(Product product) {
        this.product = product;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getExtraPrice() {
        return extraPrice;
    }

    public void setExtraPrice(double extraPrice) {
        this.extraPrice = extraPrice;
    }

    public List<String[]> getCustomizations() {
        return customizations;
    }

    public void addCustomization(String optionName, String valueName, double price) {
        customizations.add(new String[]{optionName, valueName, String.valueOf(price)});
        extraPrice += price;
    }

    /** Product price plus every chosen extra. */
    public double getUnitPrice() {
        return product.getPrice() + extraPrice;
    }

    public double getLineTotal() {
        return getUnitPrice() * quantity;
    }

    /** "Large, 50%, Oat Milk" - shown in the cart table. */
    public String customizationText() {
        if (customizations.isEmpty()) {
            return "-";
        }
        StringBuilder text = new StringBuilder();
        for (String[] entry : customizations) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(entry[1]);
        }
        return text.toString();
    }

    /** Converts the cart line into a database ready OrderItem. */
    public OrderItem toOrderItem() {
        OrderItem item = new OrderItem(product.getId(), product.getName(), getUnitPrice(), quantity);
        for (String[] entry : customizations) {
            item.addCustomization(entry[0], entry[1], Double.parseDouble(entry[2]));
        }
        return item;
    }
}

// ===== OptionGroup =====

/** One customization group (Size, Sugar Level, Add-ons...) with its values. */
class OptionGroup {

    private int id;
    private String name;
    private boolean required;
    private boolean multiple;      // true when the customer may tick several values
    private final List<OptionValue> values = new ArrayList<>();

    /** A single choice inside a group, for example "Large" with +₱20. */
    public static class OptionValue {

        private final int id;
        private final String name;
        private final double extraPrice;
        private final boolean isDefault;

        public OptionValue(int id, String name, double extraPrice, boolean isDefault) {
            this.id = id;
            this.name = name;
            this.extraPrice = extraPrice;
            this.isDefault = isDefault;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public double getExtraPrice() {
            return extraPrice;
        }

        public boolean isDefault() {
            return isDefault;
        }

        @Override
        public String toString() {
            if (extraPrice > 0) {
                return name + " (+" + String.format("%.0f", extraPrice) + ")";
            }
            return name;
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public boolean isMultiple() {
        return multiple;
    }

    public void setMultiple(boolean multiple) {
        this.multiple = multiple;
    }

    public List<OptionValue> getValues() {
        return values;
    }

    /** Value flagged as the default one, or the first value when none is flagged. */
    public OptionValue defaultChoice() {
        for (OptionValue value : values) {
            if (value.isDefault()) {
                return value;
            }
        }
        return values.isEmpty() ? null : values.get(0);
    }
}

// ===== RecipeLine =====

/** How much of one ingredient a product uses. */
class RecipeLine {

    private int ingredientId;
    private String ingredientName;
    private String unit;
    private double quantityUsed;

    public RecipeLine() {
    }

    public RecipeLine(int ingredientId, String ingredientName, String unit, double quantityUsed) {
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.unit = unit;
        this.quantityUsed = quantityUsed;
    }

    public int getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(int ingredientId) {
        this.ingredientId = ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public double getQuantityUsed() {
        return quantityUsed;
    }

    public void setQuantityUsed(double quantityUsed) {
        this.quantityUsed = quantityUsed;
    }
}
