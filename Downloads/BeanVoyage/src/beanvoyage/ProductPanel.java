/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 8 of 10: ProductPanel.java
 * Product management, recipes, inventory and customers.
 * Classes in this file: ProductPanel, RecipeDialog, InventoryPanel, CustomersPanel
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

// ===== ProductPanel =====

/** Add, edit and delete menu products, and open the recipe editor. */
public class ProductPanel extends JPanel {

    private final ProductService productService;
    private final InventoryService inventoryService;

    private final List<Product> products = new ArrayList<>();
    private Product editing;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Product", "Category", "Price", "Available"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    private final JTextField nameField = Components.field();
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JTextField priceField = Components.field();
    private final JTextArea descriptionArea = new JTextArea(3, 18);
    private final JTextField imageField = Components.field();
    private final JCheckBox availableBox = new JCheckBox("Available for sale", true);
    private final JLabel formTitle = Components.label("New product", Theme.FONT_SUBHEADING, Theme.TEXT_DARK);

    public ProductPanel(ProductService productService, InventoryService inventoryService) {
        this.productService = productService;
        this.inventoryService = inventoryService;

        setLayout(new BorderLayout(16, 0));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(createTableArea(), BorderLayout.CENTER);
        add(createFormArea(), BorderLayout.EAST);

        refresh();
    }

    private JPanel createTableArea() {
        JPanel area = new JPanel(new BorderLayout(0, 10));
        area.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Components.heading("Menu products"), BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        RoundedButton newButton = new RoundedButton("New", Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        newButton.addActionListener(e -> clearForm());

        RoundedButton recipeButton = new RoundedButton("Edit recipe",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        recipeButton.addActionListener(e -> openRecipe());

        RoundedButton deleteButton = new RoundedButton("Delete",
                Theme.DANGER, new Color(0x8E1B12), 10);
        deleteButton.addActionListener(e -> deleteProduct());

        buttons.add(recipeButton);
        buttons.add(deleteButton);
        buttons.add(newButton);
        header.add(buttons, BorderLayout.EAST);

        Components.styleTable(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelection();
            }
        });

        area.add(header, BorderLayout.NORTH);
        area.add(Components.scroll(table), BorderLayout.CENTER);
        return area;
    }

    private JPanel createFormArea() {
        RoundedPanel card = new RoundedPanel(Theme.WHITE, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.setPreferredSize(new Dimension(330, 0));

        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(formTitle);
        card.add(Box.createVerticalStrut(12));

        card.add(formRow("Product name", nameField));
        card.add(Box.createVerticalStrut(8));

        categoryBox.setFont(Theme.FONT_BODY);
        categoryBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        categoryBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Components.label("Category", Theme.FONT_SMALL, Theme.TEXT_MUTED));
        card.add(categoryBox);
        card.add(Box.createVerticalStrut(8));

        card.add(formRow("Price", priceField));
        card.add(Box.createVerticalStrut(8));

        JLabel descriptionLabel = Components.label("Description", Theme.FONT_SMALL, Theme.TEXT_MUTED);
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(descriptionLabel);
        descriptionArea.setFont(Theme.FONT_BODY);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(new EmptyBorder(6, 6, 6, 6));
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        descriptionScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(descriptionScroll);
        card.add(Box.createVerticalStrut(8));

        card.add(formRow("Image path", imageField));
        RoundedButton browse = new RoundedButton("Browse image",
                Theme.LIGHT_BROWN, Theme.MEDIUM_BROWN, 10);
        browse.setAlignmentX(Component.LEFT_ALIGNMENT);
        browse.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        browse.addActionListener(e -> browseImage());
        card.add(Box.createVerticalStrut(6));
        card.add(browse);

        availableBox.setBackground(Theme.WHITE);
        availableBox.setFont(Theme.FONT_BODY);
        availableBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(12));
        card.add(availableBox);
        card.add(Box.createVerticalStrut(14));

        RoundedButton save = new RoundedButton("SAVE PRODUCT");
        save.setAlignmentX(Component.LEFT_ALIGNMENT);
        save.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        save.setPreferredSize(new Dimension(290, 42));
        save.addActionListener(e -> saveProduct());
        card.add(save);
        card.add(Box.createVerticalGlue());

        return card;
    }

    private JPanel formRow(String label, JTextField field) {
        JPanel panel = new JPanel();
        panel.setBackground(Theme.WHITE);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel text = Components.label(label, Theme.FONT_SMALL, Theme.TEXT_MUTED);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(text);
        panel.add(field);
        return panel;
    }

    // ------------------------------------------------------------------
    //  ACTIONS
    // ------------------------------------------------------------------
    private void loadSelection() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= products.size()) {
            return;
        }

        editing = products.get(row);
        formTitle.setText("Editing: " + editing.getName());
        nameField.setText(editing.getName());
        priceField.setText(String.valueOf(editing.getPrice()));
        descriptionArea.setText(editing.getDescription());
        imageField.setText(editing.getImagePath());
        availableBox.setSelected(editing.isAvailable());

        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            if (categoryBox.getItemAt(i).getId() == editing.getCategoryId()) {
                categoryBox.setSelectedIndex(i);
                break;
            }
        }
    }

    private void clearForm() {
        editing = null;
        formTitle.setText("New product");
        nameField.setText("");
        priceField.setText("");
        descriptionArea.setText("");
        imageField.setText("");
        availableBox.setSelected(true);
        table.clearSelection();
    }

    private void saveProduct() {
        Product product = new Product();
        product.setName(nameField.getText().trim());
        product.setPrice(Money.parse(priceField.getText()));
        product.setDescription(descriptionArea.getText().trim());
        product.setImagePath(imageField.getText().trim());
        product.setAvailable(availableBox.isSelected());

        Category category = (Category) categoryBox.getSelectedItem();
        product.setCategoryId(category == null ? 0 : category.getId());

        if (editing != null) {
            product.setId(editing.getId());
        }

        if (productService.save(product)) {
            JOptionPane.showMessageDialog(this, "Product saved.");
            refresh();
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, productService.getLastMessage(),
                    "Product", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void deleteProduct() {
        if (editing == null) {
            JOptionPane.showMessageDialog(this, "Select a product first.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete " + editing.getName() + "?\nPast orders keep their own copy of this item.",
                "Delete product", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        if (productService.delete(editing.getId())) {
            refresh();
            clearForm();
        } else {
            JOptionPane.showMessageDialog(this, productService.getLastMessage(),
                    "Product", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRecipe() {
        if (editing == null) {
            JOptionPane.showMessageDialog(this, "Select a product first.");
            return;
        }
        new RecipeDialog(SwingUtilities.getWindowAncestor(this), editing,
                productService, inventoryService.allIngredients()).setVisible(true);
    }

    private void browseImage() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            imageField.setText(file.getAbsolutePath());
        }
    }

    // ------------------------------------------------------------------
    //  REFRESH
    // ------------------------------------------------------------------
    public void refresh() {
        products.clear();
        products.addAll(productService.allProducts());

        model.setRowCount(0);
        for (Product product : products) {
            model.addRow(new Object[]{
                product.getName(),
                product.getCategoryName(),
                Money.format(product.getPrice()),
                product.isAvailable() ? "Yes" : "No"
            });
        }

        categoryBox.removeAllItems();
        for (Category category : productService.categories()) {
            categoryBox.addItem(category);
        }
    }
}

// ===== RecipeDialog =====

/** Tells the system how much of each ingredient one product uses. */
class RecipeDialog extends JDialog {

    private final Product product;
    private final ProductService productService;
    private final List<Ingredient> ingredients;
    private final JTable table;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Ingredient", "Unit", "Quantity used"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 2;
        }
    };

    public RecipeDialog(Window owner, Product product, ProductService productService,
                        List<Ingredient> ingredients) {
        super(owner, "Recipe - " + product.getName(), ModalityType.APPLICATION_MODAL);
        this.product = product;
        this.productService = productService;
        this.ingredients = ingredients;

        setSize(520, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.WHITE);

        Map<Integer, Double> existing = new HashMap<>();
        for (RecipeLine line : productService.recipeFor(product.getId())) {
            existing.put(line.getIngredientId(), line.getQuantityUsed());
        }

        for (Ingredient ingredient : ingredients) {
            double quantity = existing.getOrDefault(ingredient.getId(), 0.0);
            model.addRow(new Object[]{ingredient.getName(), ingredient.getUnit(), quantity});
        }

        table = new JTable(model);
        Components.styleTable(table);

        JPanel header = new JPanel();
        header.setBackground(Theme.WHITE);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(16, 20, 10, 20));
        header.add(Components.heading(product.getName()));
        header.add(Components.muted("Type how much one serving uses. 0 means the ingredient is not used."));

        add(header, BorderLayout.NORTH);
        add(Components.scroll(table), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);
    }

    private JPanel createButtons() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        panel.setBackground(Theme.CREAM);

        RoundedButton cancel = new RoundedButton("Cancel",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        cancel.addActionListener(e -> dispose());

        RoundedButton save = new RoundedButton("Save recipe");
        save.addActionListener(e -> save());

        panel.add(cancel);
        panel.add(save);
        return panel;
    }

    private void save() {
        // The cell the user is typing in must be committed first.
        if (table.isEditing() && table.getCellEditor() != null) {
            table.getCellEditor().stopCellEditing();
        }

        List<RecipeLine> lines = new ArrayList<>();
        for (int row = 0; row < model.getRowCount(); row++) {
            String ingredientName = String.valueOf(model.getValueAt(row, 0));
            String unit = String.valueOf(model.getValueAt(row, 1));

            double quantity;
            try {
                quantity = Double.parseDouble(String.valueOf(model.getValueAt(row, 2)).trim());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this,
                        "The quantity for " + ingredientName + " must be a number.",
                        "Recipe", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (quantity > 0) {
                int ingredientId = findIngredientId(ingredientName);
                lines.add(new RecipeLine(ingredientId, ingredientName, unit, quantity));
            }
        }

        if (productService.saveRecipe(product.getId(), lines)) {
            JOptionPane.showMessageDialog(this, "Recipe saved.");
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "The recipe could not be saved.",
                    "Recipe", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Ingredients are matched by name because the table shows names. */
    private int findIngredientId(String name) {
        for (Ingredient ingredient : ingredients) {
            if (ingredient.getName().equals(name)) {
                return ingredient.getId();
            }
        }
        return 0;
    }
}

// ===== InventoryPanel =====

/** Ingredients, stock in / stock out and the latest stock movements. */
class InventoryPanel extends JPanel {

    private final InventoryService inventoryService;

    private final List<Ingredient> ingredients = new ArrayList<>();
    private Ingredient editing;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Ingredient", "Unit", "Stock", "Reorder at", "Cost / unit", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    private final DefaultTableModel movementModel = new DefaultTableModel(
            new Object[]{"Date", "Ingredient", "Change", "Type", "Note"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public InventoryPanel(InventoryService inventoryService) {
        this.inventoryService = inventoryService;

        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(createTop(), BorderLayout.NORTH);
        add(createTables(), BorderLayout.CENTER);

        refresh();
    }

    private JPanel createTop() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        panel.add(Components.heading("Ingredients and stock"), BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        RoundedButton addButton = new RoundedButton("New ingredient",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        addButton.addActionListener(e -> openForm(null));

        RoundedButton editButton = new RoundedButton("Edit",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        editButton.addActionListener(e -> {
            Ingredient selected = selectedIngredient();
            if (selected != null) {
                openForm(selected);
            }
        });

        RoundedButton stockIn = new RoundedButton("Stock In");
        stockIn.addActionListener(e -> moveStock(true));

        RoundedButton stockOut = new RoundedButton("Stock Out",
                Theme.DANGER, new Color(0x8E1B12), 10);
        stockOut.addActionListener(e -> moveStock(false));

        buttons.add(stockOut);
        buttons.add(stockIn);
        buttons.add(editButton);
        buttons.add(addButton);

        panel.add(buttons, BorderLayout.EAST);
        return panel;
    }

    private JPanel createTables() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 14));
        panel.setOpaque(false);

        Components.styleTable(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            int row = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0 && row < ingredients.size()) {
                editing = ingredients.get(row);
            }
        });

        JTable movements = new JTable(movementModel);
        Components.styleTable(movements);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(Components.label("Current stock", Theme.FONT_SUBHEADING, Theme.TEXT_DARK),
                BorderLayout.NORTH);
        top.add(Components.scroll(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(Components.label("Recent stock movements",
                Theme.FONT_SUBHEADING, Theme.TEXT_DARK), BorderLayout.NORTH);
        bottom.add(Components.scroll(movements), BorderLayout.CENTER);

        panel.add(top);
        panel.add(bottom);
        return panel;
    }

    private Ingredient selectedIngredient() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= ingredients.size()) {
            JOptionPane.showMessageDialog(this, "Select an ingredient first.");
            return null;
        }
        return ingredients.get(row);
    }

    private void moveStock(boolean stockIn) {
        Ingredient ingredient = selectedIngredient();
        if (ingredient == null) {
            return;
        }

        String answer = JOptionPane.showInputDialog(this,
                (stockIn ? "How many " : "How many ")
                        + ingredient.getUnit() + " of " + ingredient.getName()
                        + (stockIn ? " arrived?" : " were used or wasted?"),
                stockIn ? "Stock In" : "Stock Out", JOptionPane.QUESTION_MESSAGE);

        if (answer == null || answer.trim().isEmpty()) {
            return;
        }

        double quantity;
        try {
            quantity = Math.abs(Double.parseDouble(answer.trim()));
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please type a number.",
                    "Stock", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double change = stockIn ? quantity : -quantity;
        String type = stockIn ? "Stock In" : "Stock Out";

        if (inventoryService.adjustStock(ingredient.getId(), change, type, "Manual " + type.toLowerCase())) {
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, inventoryService.getLastMessage(),
                    "Stock", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Small modal form for adding or editing an ingredient. */
    private void openForm(Ingredient existing) {
        JTextField nameField = new JTextField(existing == null ? "" : existing.getName());
        JComboBox<String> unitBox = new JComboBox<>(new String[]{"g", "ml", "pcs"});
        JTextField stockField = new JTextField(existing == null ? "0" : String.valueOf(existing.getStockQty()));
        JTextField reorderField = new JTextField(existing == null ? "0" : String.valueOf(existing.getReorderLevel()));
        JTextField costField = new JTextField(existing == null ? "0" : String.valueOf(existing.getCostPerUnit()));

        if (existing != null) {
            unitBox.setSelectedItem(existing.getUnit());
        }

        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Name"));
        form.add(nameField);
        form.add(new JLabel("Unit"));
        form.add(unitBox);
        form.add(new JLabel("Stock on hand"));
        form.add(stockField);
        form.add(new JLabel("Reorder level"));
        form.add(reorderField);
        form.add(new JLabel("Cost per unit"));
        form.add(costField);

        int answer = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "New ingredient" : "Edit ingredient",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (answer != JOptionPane.OK_OPTION) {
            return;
        }

        Ingredient ingredient = new Ingredient();
        ingredient.setId(existing == null ? 0 : existing.getId());
        ingredient.setName(nameField.getText().trim());
        ingredient.setUnit((String) unitBox.getSelectedItem());
        ingredient.setStockQty(Money.parse(stockField.getText()));
        ingredient.setReorderLevel(Money.parse(reorderField.getText()));
        ingredient.setCostPerUnit(Money.parse(costField.getText()));

        if (inventoryService.save(ingredient)) {
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, inventoryService.getLastMessage(),
                    "Ingredient", JOptionPane.WARNING_MESSAGE);
        }
    }

    public void refresh() {
        ingredients.clear();
        ingredients.addAll(inventoryService.allIngredients());

        model.setRowCount(0);
        for (Ingredient ingredient : ingredients) {
            model.addRow(new Object[]{
                ingredient.getName(),
                ingredient.getUnit(),
                String.format("%.2f", ingredient.getStockQty()),
                String.format("%.2f", ingredient.getReorderLevel()),
                Money.format(ingredient.getCostPerUnit()),
                ingredient.isLowStock() ? "LOW STOCK" : "OK"
            });
        }

        movementModel.setRowCount(0);
        for (String[] row : inventoryService.recentMovements(20)) {
            movementModel.addRow(row);
        }
    }
}

// ===== CustomersPanel =====

/** Loyalty members, their points and their point history. */
class CustomersPanel extends JPanel {

    private final CustomerService customerService;
    private final List<Customer> customers = new ArrayList<>();

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Customer", "Mobile number", "Loyalty points"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public CustomersPanel(CustomerService customerService) {
        this.customerService = customerService;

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
        texts.add(Components.heading("Customers & loyalty"));
        texts.add(Components.muted("Earn 1 point per \u20B150 spent. Points can be redeemed at the counter."));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        RoundedButton history = new RoundedButton("Point history",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        history.addActionListener(e -> showHistory());

        RoundedButton edit = new RoundedButton("Edit",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        edit.addActionListener(e -> openForm(selectedCustomer()));

        RoundedButton add = new RoundedButton("New customer");
        add.addActionListener(e -> openForm(null));

        buttons.add(history);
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

    private Customer selectedCustomer() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= customers.size()) {
            JOptionPane.showMessageDialog(this, "Select a customer first.");
            return null;
        }
        return customers.get(row);
    }

    private void openForm(Customer existing) {
        JTextField nameField = new JTextField(existing == null ? "" : existing.getName());
        JTextField phoneField = new JTextField(existing == null ? "" : existing.getPhone());

        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Full name"));
        form.add(nameField);
        form.add(new JLabel("Mobile number"));
        form.add(phoneField);

        int answer = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "New customer" : "Edit customer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (answer != JOptionPane.OK_OPTION) {
            return;
        }

        Customer customer = new Customer(nameField.getText().trim(), phoneField.getText().trim());
        if (existing != null) {
            customer.setId(existing.getId());
            customer.setPoints(existing.getPoints());
        }

        if (customerService.save(customer)) {
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, customerService.getLastMessage(),
                    "Customer", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showHistory() {
        Customer customer = selectedCustomer();
        if (customer == null) {
            return;
        }

        DefaultTableModel historyModel = new DefaultTableModel(
                new Object[]{"Date", "Points", "Reason"}, 0);
        for (String[] row : customerService.history(customer.getId())) {
            historyModel.addRow(row);
        }

        JTable historyTable = new JTable(historyModel);
        Components.styleTable(historyTable);

        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.setPreferredSize(new Dimension(480, 260));

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(Components.label(customer.getName() + " - " + customer.getPoints() + " points",
                Theme.FONT_SUBHEADING, Theme.TEXT_DARK), BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(this, panel, "Loyalty history",
                JOptionPane.PLAIN_MESSAGE);
    }

    public void refresh() {
        customers.clear();
        customers.addAll(customerService.allCustomers());

        model.setRowCount(0);
        for (Customer customer : customers) {
            model.addRow(new Object[]{
                customer.getName(),
                customer.getPhone(),
                customer.getPoints()
            });
        }
    }
}
