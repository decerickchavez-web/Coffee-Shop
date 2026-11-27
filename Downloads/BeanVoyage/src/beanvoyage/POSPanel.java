/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 7 of 10: POSPanel.java
 * The selling screen: product grid, cart, payment and receipt dialogs.
 * Classes in this file: POSPanel, CustomizeDialog, PaymentDialog, ReceiptDialog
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

// ===== POSPanel =====

/**
 * The selling screen: product cards on the left, the current order on the right.
 *
 * The product grid has no picture - only the coffee name, its category and the
 * price - so the cards stay narrow and the text is never cut off.
 */
public class POSPanel extends JPanel {

    /** The narrowest a product card may become before the grid drops a column. */
    private static final int MIN_CARD_WIDTH = 180;
    private static final int GAP = 12;

    private final User cashier;
    private final ProductService productService;
    private final OrderService orderService;
    private final CustomerService customerService;
    private final SettingsService settingsService;

    private final List<CartItem> cart = new ArrayList<>();
    private List<Product> allProducts = new ArrayList<>();

    private final JTextField searchField = Components.field();
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final ScrollablePanel productGrid = new ScrollablePanel(new GridLayout(0, 3, GAP, GAP));
    private final JScrollPane productScroll = new JScrollPane(productGrid);
    private int gridColumns = 3;

    private final JComboBox<Object> customerBox = new JComboBox<>();
    private final JComboBox<String> orderTypeBox =
            new JComboBox<>(new String[]{"Dine-in", "Take-out", "Delivery"});

    private final DefaultTableModel cartModel = new DefaultTableModel(
            new Object[]{"Item", "Options", "Qty", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable cartTable = new JTable(cartModel);
    private final JLabel subtotalLabel = Components.label("", Theme.FONT_BODY, Theme.TEXT_DARK);
    private final JLabel taxLabel = Components.label("", Theme.FONT_BODY, Theme.TEXT_DARK);
    private final JLabel totalLabel = Components.label("", Theme.FONT_HEADING, Theme.ACCENT);

    public POSPanel(User cashier, ProductService productService, OrderService orderService,
                    CustomerService customerService, SettingsService settingsService) {
        this.cashier = cashier;
        this.productService = productService;
        this.orderService = orderService;
        this.customerService = customerService;
        this.settingsService = settingsService;

        setLayout(new BorderLayout(16, 0));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(createProductsArea(), BorderLayout.CENTER);
        add(createCartArea(), BorderLayout.EAST);

        refresh();

        // Choose the number of columns once the window has its real width.
        SwingUtilities.invokeLater(this::updateColumns);
    }

    // ------------------------------------------------------------------
    //  LEFT: products
    // ------------------------------------------------------------------
    private JPanel createProductsArea() {
        JPanel area = new JPanel(new BorderLayout(0, 12));
        area.setOpaque(false);

        area.add(createFilters(), BorderLayout.NORTH);
        area.add(createProductScroll(), BorderLayout.CENTER);
        return area;
    }

    private JPanel createFilters() {
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);

        searchField.setPreferredSize(new Dimension(200, 34));
        searchField.addCaretListener(e -> rebuildGrid());

        categoryBox.setPreferredSize(new Dimension(165, 34));
        categoryBox.setFont(Theme.FONT_BODY);
        categoryBox.addActionListener(e -> rebuildGrid());

        filters.add(Components.label("Search", Theme.FONT_BODY, Theme.TEXT_DARK));
        filters.add(searchField);
        filters.add(Components.label("Category", Theme.FONT_BODY, Theme.TEXT_DARK));
        filters.add(categoryBox);
        return filters;
    }

    private JScrollPane createProductScroll() {
        productScroll.setBorder(null);
        productScroll.getViewport().setOpaque(false);
        productScroll.getVerticalScrollBar().setUnitIncrement(18);

        // Never a horizontal bar: the grid always fits the visible width.
        productScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        productScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateColumns();
            }
        });
        return productScroll;
    }

    /** Fits as many cards side by side as the window allows (1, 2, 3 or more). */
    private void updateColumns() {
        int visibleWidth = productScroll.getViewport().getWidth();
        if (visibleWidth <= 0) {
            return;
        }

        int fits = Math.max(1, (visibleWidth + GAP) / (MIN_CARD_WIDTH + GAP));
        if (fits != gridColumns) {
            gridColumns = fits;
            productGrid.setLayout(new GridLayout(0, gridColumns, GAP, GAP));
            productGrid.revalidate();
        }
    }

    /** One card = name, category, price. No picture, so the name always has room. */
    private JPanel createProductCard(Product product) {
        RoundedPanel card = new RoundedPanel(Theme.WHITE, 14);
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setPreferredSize(new Dimension(MIN_CARD_WIDTH, 96));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel name = Components.label(product.getName(), Theme.FONT_SUBHEADING, Theme.TEXT_DARK);
        name.setToolTipText(product.getName() + " - " + Money.format(product.getPrice()));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(name);
        texts.add(Box.createVerticalStrut(2));
        texts.add(Components.muted(product.getCategoryName()));

        JLabel price = Components.label(Money.format(product.getPrice()),
                Theme.FONT_SUBHEADING, Theme.ACCENT);

        card.add(texts, BorderLayout.CENTER);
        card.add(price, BorderLayout.SOUTH);

        addClickAction(card, () -> chooseProduct(product));
        return card;
    }

    /** Makes the whole card clickable, including its labels. */
    private void addClickAction(Component component, Runnable action) {
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        });
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                addClickAction(child, action);
            }
        }
    }

    private void chooseProduct(Product product) {
        List<OptionGroup> options = productService.optionsFor(product.getId());

        if (options.isEmpty()) {
            cart.add(new CartItem(product));
            refreshCart();
            return;
        }

        CustomizeDialog dialog = new CustomizeDialog(
                SwingUtilities.getWindowAncestor(this), product, options);
        dialog.setVisible(true);

        CartItem item = dialog.getCartItem();
        if (item != null) {
            cart.add(item);
            refreshCart();
        }
    }

    // ------------------------------------------------------------------
    //  RIGHT: cart
    // ------------------------------------------------------------------
    private JPanel createCartArea() {
        RoundedPanel area = new RoundedPanel(Theme.WHITE, 16);
        area.setLayout(new BorderLayout(0, 10));
        area.setPreferredSize(new Dimension(380, 0));
        area.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.add(Components.label("Current order", Theme.FONT_HEADING, Theme.TEXT_DARK),
                BorderLayout.NORTH);

        JPanel customerRow = new JPanel(new BorderLayout(6, 0));
        customerRow.setOpaque(false);
        customerBox.setFont(Theme.FONT_BODY);
        customerRow.add(customerBox, BorderLayout.CENTER);

        JButton addCustomer = new JButton("New");
        addCustomer.setFont(Theme.FONT_SMALL);
        addCustomer.addActionListener(e -> addCustomer());
        customerRow.add(addCustomer, BorderLayout.EAST);

        JPanel typeRow = new JPanel(new BorderLayout(6, 0));
        typeRow.setOpaque(false);
        typeRow.add(Components.label("Type", Theme.FONT_SMALL, Theme.TEXT_MUTED),
                BorderLayout.WEST);
        orderTypeBox.setFont(Theme.FONT_BODY);
        typeRow.add(orderTypeBox, BorderLayout.EAST);

        header.add(customerRow, BorderLayout.CENTER);
        header.add(typeRow, BorderLayout.SOUTH);

        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setOpaque(false);
        centre.add(createCartTable(), BorderLayout.CENTER);
        centre.add(createCartButtons(), BorderLayout.SOUTH);

        area.add(header, BorderLayout.NORTH);
        area.add(centre, BorderLayout.CENTER);
        area.add(createTotalsPanel(), BorderLayout.SOUTH);

        return area;
    }

    private JScrollPane createCartTable() {
        cartTable.setRowHeight(28);
        Components.styleTable(cartTable);
        // Share the free width between the columns instead of scrolling sideways.
        cartTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(130);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(105);
        cartTable.getColumnModel().getColumn(2).setPreferredWidth(38);
        cartTable.getColumnModel().getColumn(3).setPreferredWidth(72);

        JScrollPane scrollPane = Components.scroll(cartTable);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scrollPane;
    }

    private JPanel createCartButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        buttons.add(smallButton("+1", e -> changeQuantity(1)));
        buttons.add(smallButton("-1", e -> changeQuantity(-1)));
        buttons.add(smallButton("Remove", e -> removeSelected()));
        buttons.add(smallButton("Clear", e -> {
            cart.clear();
            refreshCart();
        }));
        return buttons;
    }

    private JButton smallButton(String text, java.awt.event.ActionListener listener) {
        JButton button = new JButton(text);
        button.setFont(Theme.FONT_SMALL);
        button.addActionListener(listener);
        return button;
    }

    private JPanel createTotalsPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.add(totalsRow("Subtotal", subtotalLabel));
        panel.add(totalsRow("Tax", taxLabel));
        panel.add(Box.createVerticalStrut(6));
        panel.add(totalsRow("TOTAL", totalLabel));
        panel.add(Box.createVerticalStrut(10));

        RoundedButton payButton = new RoundedButton("PLACE ORDER / PAY");
        payButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        payButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        payButton.addActionListener(e -> placeOrder());

        panel.add(payButton);
        return panel;
    }

    private JPanel totalsRow(String label, JLabel valueLabel) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        row.add(Components.label(label, Theme.FONT_BODY, Theme.TEXT_MUTED), BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------
    //  ACTIONS
    // ------------------------------------------------------------------
    private void changeQuantity(int change) {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            row = cart.size() - 1;
        }
        if (row < 0 || row >= cart.size()) {
            return;
        }

        CartItem item = cart.get(row);
        item.setQuantity(item.getQuantity() + change);

        if (item.getQuantity() <= 0) {
            cart.remove(row);
        }
        refreshCart();
    }

    private void removeSelected() {
        int row = cartTable.getSelectedRow();
        if (row >= 0 && row < cart.size()) {
            cart.remove(row);
            refreshCart();
        }
    }

    private void addCustomer() {
        JTextField nameField = new JTextField();
        JTextField phoneField = new JTextField();

        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("Name"));
        panel.add(nameField);
        panel.add(new JLabel("Mobile number"));
        panel.add(phoneField);

        int answer = JOptionPane.showConfirmDialog(this, panel, "New customer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (answer != JOptionPane.OK_OPTION) {
            return;
        }

        Customer customer = new Customer(nameField.getText().trim(), phoneField.getText().trim());
        if (customerService.save(customer)) {
            refresh();
        } else {
            JOptionPane.showMessageDialog(this, customerService.getLastMessage(),
                    "Customer", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void placeOrder() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "The cart is empty.",
                    "Order Taking", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Customer customer = selectedCustomer();
        double subtotal = 0;
        for (CartItem item : cart) {
            subtotal += item.getLineTotal();
        }

        Window owner = SwingUtilities.getWindowAncestor(this);
        PaymentDialog payment = new PaymentDialog(owner, subtotal,
                settingsService.taxRate(), customer, settingsService.pointValue());
        payment.setVisible(true);

        if (!payment.isConfirmed()) {
            return;
        }

        Order order = orderService.placeOrder(cart, customer, cashier,
                (String) orderTypeBox.getSelectedItem(), payment.getMethod(),
                payment.getTendered(), payment.getDiscount(), payment.getPointsUsed());

        if (order == null) {
            JOptionPane.showMessageDialog(this, orderService.getLastMessage(),
                    "Order failed", JOptionPane.ERROR_MESSAGE);
            return;
        }

        new ReceiptDialog(owner, order, settingsService).setVisible(true);

        cart.clear();
        refresh();
    }

    private Customer selectedCustomer() {
        Object selected = customerBox.getSelectedItem();
        return selected instanceof Customer customer ? customer : null;
    }

    // ------------------------------------------------------------------
    //  REFRESH
    // ------------------------------------------------------------------
    public void refresh() {
        allProducts = productService.availableProducts();

        String selectedCategory = (String) categoryBox.getSelectedItem();
        categoryBox.removeAllItems();
        categoryBox.addItem("All categories");
        for (var category : productService.categories()) {
            categoryBox.addItem(category.getName());
        }
        if (selectedCategory != null) {
            categoryBox.setSelectedItem(selectedCategory);
        }

        customerBox.removeAllItems();
        customerBox.addItem("Walk-in");
        for (Customer customer : customerService.allCustomers()) {
            customerBox.addItem(customer);
        }

        rebuildGrid();
        refreshCart();
    }

    private void rebuildGrid() {
        productGrid.removeAll();

        String category = (String) categoryBox.getSelectedItem();
        String search = searchField.getText().trim().toLowerCase();

        int shown = 0;
        for (Product product : allProducts) {
            if (category != null && !"All categories".equals(category)
                    && !category.equals(product.getCategoryName())) {
                continue;
            }
            if (!search.isEmpty() && !product.getName().toLowerCase().contains(search)) {
                continue;
            }
            productGrid.add(createProductCard(product));
            shown++;
        }

        if (shown == 0) {
            productGrid.add(Components.muted("No products match this filter."));
        }

        productGrid.revalidate();
        productGrid.repaint();
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        double subtotal = 0;

        for (CartItem item : cart) {
            cartModel.addRow(new Object[]{
                item.getProduct().getName(),
                item.customizationText(),
                item.getQuantity(),
                Money.format(item.getLineTotal())
            });
            subtotal += item.getLineTotal();
        }

        double tax = subtotal * settingsService.taxRate() / 100;

        subtotalLabel.setText(Money.format(subtotal));
        taxLabel.setText(Money.format(tax));
        totalLabel.setText(Money.format(subtotal + tax));
    }
}

// ===== CustomizeDialog =====

/**
 * Lets the cashier pick size, sugar, ice and add-ons before adding to the cart.
 *
 * The dialog has a fixed width: the options stretch to fill it and the add-on
 * checkboxes sit in two columns, so nothing is ever cut off at the right edge.
 */
class CustomizeDialog extends JDialog {

    private static final int DIALOG_WIDTH = 440;
    private static final int SIDE_PADDING = 22;

    private final Product product;
    private final List<OptionGroup> groups;

    private final Map<OptionGroup, JComboBox<OptionGroup.OptionValue>> combos = new LinkedHashMap<>();
    private final Map<OptionGroup, List<JCheckBox>> checkboxGroups = new LinkedHashMap<>();

    private final JLabel totalLabel = Components.label("", Theme.FONT_HEADING, Theme.ACCENT);

    private CartItem cartItem;

    public CustomizeDialog(Window owner, Product product, List<OptionGroup> groups) {
        super(owner, "Customize - " + product.getName(), ModalityType.APPLICATION_MODAL);
        this.product = product;
        this.groups = groups;

        setLayout(new BorderLayout());
        setResizable(false);

        add(createHeader(), BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);

        setSize(DIALOG_WIDTH, Math.min(640, Math.max(460, groups.size() * 96 + 210)));
        setLocationRelativeTo(owner);

        updateTotal();
    }

    /** Product name and base price stay visible; they never scroll away. */
    private JPanel createHeader() {
        JPanel header = new JPanel();
        header.setBackground(Theme.WHITE);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(18, SIDE_PADDING, 6, SIDE_PADDING));

        JLabel title = Components.heading(product.getName());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel basePrice = Components.muted("Base price " + Money.format(product.getPrice()));
        basePrice.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(basePrice);
        return header;
    }

    private JScrollPane createBody() {
        ScrollablePanel content = new ScrollablePanel(null);
        content.setBackground(Theme.WHITE);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(8, SIDE_PADDING, 8, SIDE_PADDING));

        for (OptionGroup group : groups) {
            content.add(createGroupPanel(group));
            content.add(Box.createVerticalStrut(14));
        }

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(Theme.WHITE);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private JPanel createGroupPanel(OptionGroup group) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel name = Components.label(group.getName() + (group.isRequired() ? " *" : ""),
                Theme.FONT_SUBHEADING, Theme.TEXT_DARK);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(name);
        panel.add(Box.createVerticalStrut(5));

        if (group.isMultiple()) {
            panel.add(createCheckboxGrid(group));
        } else {
            panel.add(createCombo(group));
        }
        return panel;
    }

    /** Two columns of add-ons, so long labels still fit inside the dialog. */
    private JPanel createCheckboxGrid(OptionGroup group) {
        JPanel grid = new JPanel(new GridLayout(0, 2, 6, 4));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);

        List<JCheckBox> list = new ArrayList<>();
        for (OptionGroup.OptionValue value : group.getValues()) {
            JCheckBox box = new JCheckBox(value.toString());
            box.setOpaque(false);
            box.setFont(Theme.FONT_SMALL);
            box.setToolTipText(value.toString());
            box.putClientProperty("value", value);
            box.addItemListener(e -> updateTotal());
            grid.add(box);
            list.add(box);
        }
        checkboxGroups.put(group, list);
        return grid;
    }

    /** A drop-down that fills the dialog width instead of forcing it wider. */
    private JComboBox<OptionGroup.OptionValue> createCombo(OptionGroup group) {
        JComboBox<OptionGroup.OptionValue> combo = new JComboBox<>();
        for (OptionGroup.OptionValue value : group.getValues()) {
            combo.addItem(value);
        }
        combo.setSelectedItem(group.defaultChoice());
        combo.setFont(Theme.FONT_BODY);
        combo.setAlignmentX(Component.LEFT_ALIGNMENT);
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        combo.setMinimumSize(new Dimension(120, 32));
        combo.setPreferredSize(new Dimension(120, 32));
        combo.addActionListener(e -> updateTotal());
        combos.put(group, combo);
        return combo;
    }

    private JPanel createFooter() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBackground(Theme.CREAM);
        panel.setBorder(new EmptyBorder(12, SIDE_PADDING, 14, SIDE_PADDING));

        panel.add(totalLabel, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        RoundedButton cancel = new RoundedButton("Cancel",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        cancel.addActionListener(e -> dispose());

        RoundedButton add = new RoundedButton("Add to cart");
        add.addActionListener(e -> confirm());

        buttons.add(cancel);
        buttons.add(add);
        panel.add(buttons, BorderLayout.EAST);

        return panel;
    }

    private void updateTotal() {
        double total = product.getPrice();

        for (Map.Entry<OptionGroup, JComboBox<OptionGroup.OptionValue>> entry : combos.entrySet()) {
            OptionGroup.OptionValue value =
                    (OptionGroup.OptionValue) entry.getValue().getSelectedItem();
            if (value != null) {
                total += value.getExtraPrice();
            }
        }

        for (List<JCheckBox> boxes : checkboxGroups.values()) {
            for (JCheckBox box : boxes) {
                if (box.isSelected()) {
                    OptionGroup.OptionValue value =
                            (OptionGroup.OptionValue) box.getClientProperty("value");
                    total += value.getExtraPrice();
                }
            }
        }

        totalLabel.setText(Money.format(total));
    }

    private void confirm() {
        CartItem item = new CartItem(product);

        for (Map.Entry<OptionGroup, JComboBox<OptionGroup.OptionValue>> entry : combos.entrySet()) {
            OptionGroup.OptionValue value =
                    (OptionGroup.OptionValue) entry.getValue().getSelectedItem();
            if (value != null) {
                item.addCustomization(entry.getKey().getName(), value.getName(),
                        value.getExtraPrice());
            }
        }

        for (Map.Entry<OptionGroup, List<JCheckBox>> entry : checkboxGroups.entrySet()) {
            for (JCheckBox box : entry.getValue()) {
                if (box.isSelected()) {
                    OptionGroup.OptionValue value =
                            (OptionGroup.OptionValue) box.getClientProperty("value");
                    item.addCustomization(entry.getKey().getName(), value.getName(),
                            value.getExtraPrice());
                }
            }
        }

        cartItem = item;
        dispose();
    }

    /** Null when the cashier pressed Cancel. */
    public CartItem getCartItem() {
        return cartItem;
    }
}

// ===== PaymentDialog =====

/** Collects the payment method, the cash tendered, discounts and loyalty points. */
class PaymentDialog extends JDialog {

    private final double subtotal;
    private final double taxRate;
    private final Customer customer;
    private final double pointValue;

    private final JTextField discountField = Components.field();
    private final JTextField pointsField = Components.field();
    private final JTextField tenderedField = Components.field();

    private final JLabel totalLabel = Components.label("", Theme.FONT_TITLE, Theme.TEXT_DARK);
    private final JLabel changeLabel = Components.label("", Theme.FONT_SUBHEADING, Theme.SUCCESS);
    private final JLabel pointsInfoLabel = Components.label("", Theme.FONT_SMALL, Theme.TEXT_MUTED);

    private final JRadioButton cashButton = new JRadioButton("Cash", true);
    private final JRadioButton gcashButton = new JRadioButton("GCash");
    private final JRadioButton cardButton = new JRadioButton("Debit / Credit Card");

    private boolean confirmed;
    private String method = "Cash";
    private double tendered;
    private double discount;
    private int pointsUsed;

    public PaymentDialog(Window owner, double subtotal, double taxRate,
                         Customer customer, double pointValue) {
        super(owner, "Payment", ModalityType.APPLICATION_MODAL);
        this.subtotal = subtotal;
        this.taxRate = taxRate;
        this.customer = customer;
        this.pointValue = pointValue;

        setSize(430, 580);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());

        add(createContent(), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);

        discountField.setText("0");
        pointsField.setText("0");
        tenderedField.setText("0");

        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateTotals();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateTotals();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateTotals();
            }
        };
        discountField.getDocument().addDocumentListener(listener);
        pointsField.getDocument().addDocumentListener(listener);
        tenderedField.getDocument().addDocumentListener(listener);

        updateTotals();
    }

    private JPanel createContent() {
        JPanel content = new JPanel();
        content.setBackground(Theme.WHITE);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 24, 10, 24));

        JLabel title = Components.heading("Payment");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(4));
        JLabel subtotalLabel = Components.muted("Subtotal " + Money.format(subtotal));
        subtotalLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(subtotalLabel);
        content.add(Box.createVerticalStrut(16));

        content.add(row("Discount (manual)", discountField));
        content.add(Box.createVerticalStrut(10));

        pointsInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (customer == null) {
            pointsInfoLabel.setText("No customer selected - loyalty is skipped.");
            pointsField.setEnabled(false);
        } else {
            pointsInfoLabel.setText("Loyalty: " + customer.getName() + " has "
                    + customer.getPoints() + " points (1 pt = "
                    + Money.format(pointValue) + ")");
        }
        content.add(pointsInfoLabel);
        content.add(Box.createVerticalStrut(6));
        content.add(row("Points to redeem", pointsField));
        content.add(Box.createVerticalStrut(16));

        content.add(Components.label("Payment method", Theme.FONT_SUBHEADING, Theme.TEXT_DARK));
        content.add(Box.createVerticalStrut(6));

        ButtonGroup group = new ButtonGroup();
        for (JRadioButton button : new JRadioButton[]{cashButton, gcashButton, cardButton}) {
            button.setBackground(Theme.WHITE);
            button.setFont(Theme.FONT_BODY);
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            group.add(button);
            content.add(button);
        }
        cashButton.addActionListener(e -> updateTotals());
        gcashButton.addActionListener(e -> updateTotals());
        cardButton.addActionListener(e -> updateTotals());

        content.add(Box.createVerticalStrut(14));
        content.add(row("Cash tendered", tenderedField));
        content.add(Box.createVerticalStrut(12));

        changeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(changeLabel);

        return content;
    }

    private JPanel row(String text, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setBackground(Theme.WHITE);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        panel.add(Components.label(text, Theme.FONT_BODY, Theme.TEXT_DARK), BorderLayout.WEST);
        field.setPreferredSize(new Dimension(120, 32));
        field.setHorizontalAlignment(JTextField.RIGHT);
        panel.add(field, BorderLayout.EAST);
        return panel;
    }

    private JPanel createButtons() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.CREAM);
        panel.setBorder(new EmptyBorder(12, 24, 16, 24));

        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        labels.add(Components.label("TOTAL DUE", Theme.FONT_SMALL, Theme.TEXT_MUTED));
        labels.add(totalLabel);
        panel.add(labels, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        RoundedButton cancel = new RoundedButton("Cancel",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        cancel.addActionListener(e -> dispose());

        RoundedButton confirm = new RoundedButton("Complete sale");
        confirm.addActionListener(e -> confirm());

        buttons.add(cancel);
        buttons.add(confirm);
        panel.add(buttons, BorderLayout.EAST);

        return panel;
    }

    private void updateTotals() {
        double grandTotal = grandTotal();

        totalLabel.setText(Money.format(grandTotal));

        if (cashButton.isSelected()) {
            double tenderedValue = Money.parse(tenderedField.getText());
            double change = tenderedValue - grandTotal;
            changeLabel.setForeground(change < 0 ? Theme.DANGER : Theme.SUCCESS);
            changeLabel.setText(change < 0
                    ? "Short by " + Money.format(-change)
                    : "Change " + Money.format(change));
            tenderedField.setEnabled(true);
        } else {
            changeLabel.setForeground(Theme.TEXT_MUTED);
            changeLabel.setText("Exact amount will be recorded.");
            tenderedField.setEnabled(false);
        }
    }

    /** subtotal - manual discount - loyalty points + tax. */
    private double grandTotal() {
        double discountValue = Math.max(0, Money.parse(discountField.getText()));
        int points = (int) Math.max(0, Money.parse(pointsField.getText()));
        double pointsDiscount = customer == null ? 0 : Math.min(points, customer.getPoints()) * pointValue;

        double afterDiscount = subtotal - discountValue - pointsDiscount;
        if (afterDiscount < 0) {
            afterDiscount = 0;
        }
        double tax = afterDiscount * taxRate / 100;
        return Money.round(afterDiscount + tax);
    }

    private void confirm() {
        double discountValue = Math.max(0, Money.parse(discountField.getText()));
        int points = (int) Math.max(0, Money.parse(pointsField.getText()));

        if (customer == null) {
            points = 0;
        } else if (points > customer.getPoints()) {
            JOptionPane.showMessageDialog(this,
                    "The customer only has " + customer.getPoints() + " points.",
                    "Not enough points", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (cashButton.isSelected()) {
            method = "Cash";
            tendered = Money.parse(tenderedField.getText());
            if (tendered < grandTotal()) {
                JOptionPane.showMessageDialog(this,
                        "The cash tendered is less than the total due.",
                        "Not enough cash", JOptionPane.WARNING_MESSAGE);
                return;
            }
        } else if (gcashButton.isSelected()) {
            method = "GCash";
            tendered = grandTotal();
        } else {
            method = "Card";
            tendered = grandTotal();
        }

        discount = discountValue;
        pointsUsed = points;
        confirmed = true;
        dispose();
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getMethod() {
        return method;
    }

    public double getTendered() {
        return tendered;
    }

    public double getDiscount() {
        return discount;
    }

    public int getPointsUsed() {
        return pointsUsed;
    }
}

// ===== ReceiptDialog =====

/** Shows the receipt after a sale, with Print and Save as Text. */
class ReceiptDialog extends JDialog {

    private final JTextArea receiptArea = new JTextArea();
    private final Order order;
    private final String receiptText;

    public ReceiptDialog(Window owner, Order order, SettingsService settingsService) {
        super(owner, "Receipt - " + order.getOrderNumber(), ModalityType.APPLICATION_MODAL);
        this.order = order;
        this.receiptText = ReceiptBuilder.build(order, settingsService);

        setSize(420, 620);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.WHITE);

        receiptArea.setFont(Theme.FONT_MONO);
        receiptArea.setEditable(false);
        receiptArea.setBackground(Theme.WHITE);
        receiptArea.setForeground(Theme.TEXT_DARK);
        receiptArea.setText(receiptText);
        receiptArea.setBorder(new EmptyBorder(16, 16, 16, 16));

        add(new JScrollPane(receiptArea), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);
    }

    private JPanel createButtons() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        panel.setBackground(Theme.CREAM);

        RoundedButton print = new RoundedButton("Print",
                Theme.MEDIUM_BROWN, Theme.LIGHT_BROWN, 10);
        print.addActionListener(e -> printReceipt());

        RoundedButton save = new RoundedButton("Save as Text");
        save.addActionListener(e -> saveReceipt());

        RoundedButton close = new RoundedButton("Close",
                Theme.LIGHT_BROWN, Theme.MEDIUM_BROWN, 10);
        close.addActionListener(e -> dispose());

        panel.add(print);
        panel.add(save);
        panel.add(close);
        return panel;
    }

    private void printReceipt() {
        try {
            receiptArea.print();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Printing failed: " + e.getMessage(),
                    "Print error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveReceipt() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save receipt");
        chooser.setSelectedFile(new File(order.getOrderNumber() + ".txt"));
        chooser.setFileFilter(new FileNameExtensionFilter("Text files", "txt"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            Files.writeString(chooser.getSelectedFile().toPath(), receiptText);
            JOptionPane.showMessageDialog(this,
                    "Receipt saved to " + chooser.getSelectedFile().getName());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Could not save the file: " + e.getMessage(),
                    "Save error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
