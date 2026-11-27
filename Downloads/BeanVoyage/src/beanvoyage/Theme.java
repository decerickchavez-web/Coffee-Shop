/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 6 of 10: Theme.java
 * Colours, fonts and the small shared Swing components.
 * Classes in this file: Theme, Components, ScrollablePanel, RoundedPanel, RoundedButton, NavButton, BarChartPanel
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

// ===== Theme =====

/** Every color and font used by Bean Voyage. Edit here to restyle the whole app. */
public final class Theme {

    public static final Color DARK_BROWN   = new Color(0x3E2723);
    public static final Color MEDIUM_BROWN = new Color(0x5D4037);
    public static final Color LIGHT_BROWN  = new Color(0x8D6E63);
    public static final Color CREAM        = new Color(0xFFF7E8);
    public static final Color BEIGE        = new Color(0xE8DCC8);
    public static final Color WHITE        = Color.WHITE;
    public static final Color ACCENT       = new Color(0xE07B39);
    public static final Color ACCENT_DARK  = new Color(0xC2641F);
    public static final Color TEXT_DARK    = new Color(0x2E2A27);
    public static final Color TEXT_MUTED   = new Color(0x7A6E65);
    public static final Color DANGER       = new Color(0xC0392B);
    public static final Color SUCCESS      = new Color(0x2E7D32);
    public static final Color ROW_ALT      = new Color(0xFAF4EA);

    private static final String FAMILY = pickFontFamily();

    public static final Font FONT_TITLE      = new Font(FAMILY, Font.BOLD, 30);
    public static final Font FONT_HEADING    = new Font(FAMILY, Font.BOLD, 20);
    public static final Font FONT_SUBHEADING = new Font(FAMILY, Font.BOLD, 15);
    public static final Font FONT_BODY       = new Font(FAMILY, Font.PLAIN, 14);
    public static final Font FONT_SMALL      = new Font(FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BUTTON     = new Font(FAMILY, Font.BOLD, 13);
    public static final Font FONT_MONO       = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private Theme() {
        // Utility class: no objects needed.
    }

    /** Segoe UI when available (Windows), otherwise Java's guaranteed SansSerif. */
    private static String pickFontFamily() {
        try {
            String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames();
            for (String name : installed) {
                if ("Segoe UI".equalsIgnoreCase(name)) {
                    return "Segoe UI";
                }
            }
        } catch (RuntimeException e) {
            // A broken font configuration must never stop the program.
            System.out.println("Font detection skipped: " + e.getMessage());
        }
        return "SansSerif";
    }
}

// ===== Components =====

/** Little factory methods so every screen looks the same. */
final class Components {

    private Components() {
        // Utility class: no objects needed.
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    public static JLabel heading(String text) {
        return label(text, Theme.FONT_HEADING, Theme.TEXT_DARK);
    }

    public static JLabel muted(String text) {
        return label(text, Theme.FONT_SMALL, Theme.TEXT_MUTED);
    }

    /** A padded text field with a thin brown border. */
    public static JTextField field() {
        JTextField field = new JTextField();
        field.setFont(Theme.FONT_BODY);
        field.setPreferredSize(new Dimension(220, 34));
        field.setBackground(Theme.WHITE);
        field.setForeground(Theme.TEXT_DARK);
        field.setCaretColor(Theme.TEXT_DARK);
        field.setBorder(new CompoundBorder(
                new LineBorder(Theme.BEIGE, 1, true),
                new EmptyBorder(4, 8, 4, 8)));
        return field;
    }

    /** Header colors, row height and alternating rows for every table. */
    public static void styleTable(JTable table) {
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(26);
        table.setShowVerticalLines(false);
        // Share the free width between columns instead of scrolling sideways.
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setGridColor(Theme.BEIGE);
        table.setSelectionBackground(Theme.BEIGE);
        table.setSelectionForeground(Theme.TEXT_DARK);
        table.getTableHeader().setFont(Theme.FONT_SUBHEADING);
        table.getTableHeader().setBackground(Theme.MEDIUM_BROWN);
        table.getTableHeader().setForeground(Theme.WHITE);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new StripedRenderer());
    }

    public static JScrollPane scroll(Component content) {
        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BEIGE));
        scrollPane.getViewport().setBackground(Theme.WHITE);
        return scrollPane;
    }

    /** Alternating cream rows make long lists easier to read. */
    private static class StripedRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {

            Component component = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);

            if (!isSelected) {
                component.setBackground(row % 2 == 0 ? Theme.WHITE : Theme.ROW_ALT);
                component.setForeground(Theme.TEXT_DARK);
            }
            return component;
        }
    }
}

// ===== ScrollablePanel =====

/**
 * A panel that always fits the width of the scroll area around it.
 *
 * Without this, a panel keeps its "preferred" width even when the window is
 * narrower, which makes the scroll pane show a horizontal scrollbar (the thing
 * we do not want). With it, the panel is squeezed to the visible width instead
 * and only ever scrolls up and down.
 */
class ScrollablePanel extends JPanel implements Scrollable {

    public ScrollablePanel() {
        this(new BorderLayout());
    }

    public ScrollablePanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 18;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 90;
    }

    /** true = follow the viewport width, so there is never a horizontal scrollbar. */
    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    /** false = keep our own height, so the vertical scrollbar appears when needed. */
    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}

// ===== RoundedPanel =====

/** A JPanel with rounded corners, used for cards and dialogs. */
class RoundedPanel extends JPanel {

    private final int radius;

    public RoundedPanel(Color backgroundColor, int radius) {
        this.radius = radius;
        setBackground(backgroundColor);
        setOpaque(false);   // we paint the background ourselves
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        g2.dispose();

        super.paintComponent(g);   // children draw on top
    }
}

// ===== RoundedButton =====

/** A JButton with rounded corners and a hover color. */
class RoundedButton extends JButton {

    private final int radius;
    private final Color normalColor;
    private final Color hoverColor;

    public RoundedButton(String text) {
        this(text, Theme.ACCENT, Theme.ACCENT_DARK, 12);
    }

    public RoundedButton(String text, Color normalColor, Color hoverColor, int radius) {
        super(text);
        this.normalColor = normalColor;
        this.hoverColor = hoverColor;
        this.radius = radius;

        setFont(Theme.FONT_BUTTON);
        setForeground(Theme.WHITE);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color color;
        if (!isEnabled()) {
            color = Theme.BEIGE;
        } else if (getModel().isRollover()) {
            color = hoverColor;
        } else {
            color = normalColor;
        }
        g2.setColor(color);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        g2.dispose();

        super.paintComponent(g);   // draws the text
    }
}

// ===== NavButton =====

/** One menu item in the dark sidebar of the dashboard. */
class NavButton extends JButton {

    private boolean active;

    public NavButton(String text) {
        super(text);
        setFont(Theme.FONT_BODY);
        setForeground(Theme.BEIGE);
        setHorizontalAlignment(LEFT);
        setBorder(new EmptyBorder(11, 18, 11, 18));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
    }

    /** Marks this item as the page currently shown. */
    @Override
    public void setSelected(boolean selected) {
        this.active = selected;
        setForeground(selected ? Theme.WHITE : Theme.BEIGE);
        repaint();
    }

    @Override
    public boolean isSelected() {
        return active;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (active) {
            g2.setColor(Theme.MEDIUM_BROWN);
            g2.fillRoundRect(6, 2, getWidth() - 12, getHeight() - 4, 10, 10);
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(6, 6, 4, getHeight() - 12, 4, 4);
        } else if (getModel().isRollover()) {
            g2.setColor(new java.awt.Color(0x4E342E));
            g2.fillRoundRect(6, 2, getWidth() - 12, getHeight() - 4, 10, 10);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}

// ===== BarChartPanel =====

/** A simple vertical bar chart drawn with Java2D (no chart library needed). */
class BarChartPanel extends JPanel {

    private Map<String, Double> data = new LinkedHashMap<>();
    private String caption = "";

    public BarChartPanel() {
        setBackground(Theme.WHITE);
        setOpaque(true);
    }

    public void setData(Map<String, Double> data, String caption) {
        this.data = data == null ? new LinkedHashMap<>() : data;
        this.caption = caption;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int left = 55;
        int right = 20;
        int top = caption.isEmpty() ? 20 : 40;
        int bottom = 45;
        int chartWidth = getWidth() - left - right;
        int chartHeight = getHeight() - top - bottom;

        g2.setColor(Theme.TEXT_DARK);
        g2.setFont(Theme.FONT_SUBHEADING);
        g2.drawString(caption, left, 24);

        if (data.isEmpty() || chartWidth <= 0 || chartHeight <= 0) {
            g2.setColor(Theme.TEXT_MUTED);
            g2.setFont(Theme.FONT_BODY);
            g2.drawString("No sales for this period.", left, 70);
            g2.dispose();
            return;
        }

        double max = 0;
        for (double value : data.values()) {
            max = Math.max(max, value);
        }
        if (max <= 0) {
            max = 1;
        }

        // Baseline and y-axis
        g2.setColor(Theme.BEIGE);
        g2.drawLine(left, top, left, top + chartHeight);
        g2.drawLine(left, top + chartHeight, left + chartWidth, top + chartHeight);

        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString(String.format("%.0f", max), 6, top + 10);
        g2.drawString("0", 30, top + chartHeight);

        int count = data.size();
        int slot = Math.max(1, chartWidth / Math.max(count, 1));
        int barWidth = Math.max(6, slot - 10);

        FontMetrics metrics = g2.getFontMetrics();
        int index = 0;

        for (Map.Entry<String, Double> entry : data.entrySet()) {
            int x = left + index * slot + 5;
            int barHeight = (int) Math.round(entry.getValue() / max * chartHeight);
            int y = top + chartHeight - barHeight;

            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(x, y, barWidth, barHeight, 6, 6);

            // Value on top of the bar
            g2.setColor(Theme.TEXT_MUTED);
            String valueText = String.format("%.0f", entry.getValue());
            g2.drawString(valueText, x + (barWidth - metrics.stringWidth(valueText)) / 2,
                    Math.max(top + 10, y - 4));

            // Short day label under the bar
            String day = entry.getKey();
            if (day.length() >= 10) {
                day = day.substring(5);
            }
            g2.setColor(Theme.TEXT_DARK);
            g2.drawString(day, x + (barWidth - metrics.stringWidth(day)) / 2,
                    top + chartHeight + 16);

            index++;
        }

        g2.dispose();
    }

    /** Used by the reports screen to draw an empty chart. */
    public static BarChartPanel empty(String caption) {
        BarChartPanel panel = new BarChartPanel();
        panel.setData(new LinkedHashMap<String, Double>(), caption);
        return panel;
    }

    public Color getAccentColor() {
        return Theme.ACCENT;
    }
}
