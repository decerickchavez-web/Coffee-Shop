/*
 * Bean Voyage - Coffee Shop Management System
 *
 * File 1 of 10: BeanVoyage.java
 * Program entry point, the login window and password hashing.
 * Classes in this file: BeanVoyage, LoginFrame, PasswordUtil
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

// ===== BeanVoyage =====

/**
 * Bean Voyage - Coffee Shop Management System.
 * Entry point: prepare the database, then show the login screen.
 */
public class BeanVoyage {

    public static void main(String[] args) {
        System.out.println("Starting Bean Voyage...");

        try {
            DatabaseSetup.setup();
        } catch (Exception e) {
            System.out.println("Database error: " + e.getMessage());
            e.printStackTrace();
            JOptionPane.showMessageDialog(null,
                    "Bean Voyage could not open the database.\n\n" + e.getMessage(),
                    "Startup error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Swing windows must be created on the Event Dispatch Thread.
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

// ===== LoginFrame =====

/** The login window: brand panel on the left, sign-in card on the right. */
class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();
    private final SettingsService settingsService = new SettingsService();

    private final JTextField usernameField = Components.field();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel messageLabel = Components.label(" ", Theme.FONT_SMALL, Theme.DANGER);

    public LoginFrame() {
        setTitle("Bean Voyage - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 580);
        setResizable(false);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(1, 2));

        add(createBrandPanel());
        add(createFormPanel());
    }

    // ------------------------------------------------------------------
    //  LEFT: branding
    // ------------------------------------------------------------------
    private JPanel createBrandPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.DARK_BROWN);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel accentLine = new JPanel();
        accentLine.setBackground(Theme.ACCENT);
        accentLine.setMaximumSize(new Dimension(64, 4));
        accentLine.setPreferredSize(new Dimension(64, 4));
        accentLine.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel name = Components.label(settingsService.shopName().toUpperCase(),
                Theme.FONT_TITLE, Theme.CREAM);
        name.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel tagline = Components.label("Coffee Shop Management System",
                Theme.FONT_BODY, Theme.BEIGE);
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hint = Components.label("Coffee with Love",
                Theme.FONT_SMALL, Theme.LIGHT_BROWN);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(accentLine);
        content.add(Box.createVerticalStrut(20));
        content.add(name);
        content.add(Box.createVerticalStrut(10));
        content.add(tagline);
        content.add(Box.createVerticalStrut(28));
        content.add(hint);

        panel.add(content);
        return panel;
    }

    // ------------------------------------------------------------------
    //  RIGHT: login form
    // ------------------------------------------------------------------
    private JPanel createFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.CREAM);

        RoundedPanel card = new RoundedPanel(Theme.WHITE, 26);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(32, 36, 32, 36));
        card.setPreferredSize(new Dimension(400, 430));

        JLabel welcome = Components.heading("Welcome back");
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hint = Components.muted("Sign in to continue");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel userLabel = Components.label("Username", Theme.FONT_SUBHEADING, Theme.TEXT_DARK);
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        usernameField.setMaximumSize(new Dimension(328, 38));
        usernameField.setPreferredSize(new Dimension(328, 38));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLabel = Components.label("Password", Theme.FONT_SUBHEADING, Theme.TEXT_DARK);
        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        passwordField.setFont(Theme.FONT_BODY);
        passwordField.setPreferredSize(new Dimension(328, 38));
        passwordField.setMaximumSize(new Dimension(328, 38));
        passwordField.setBorder(usernameField.getBorder());
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.addActionListener((ActionEvent e) -> handleLogin());

        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedButton loginButton = new RoundedButton("SIGN IN");
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(328, 44));
        loginButton.setPreferredSize(new Dimension(328, 44));
        loginButton.addActionListener((ActionEvent e) -> handleLogin());

        JLabel footer = Components.muted("Demo: manager / manager123   |   cashier / cashier123");
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(welcome);
        card.add(Box.createVerticalStrut(6));
        card.add(hint);
        card.add(Box.createVerticalStrut(26));
        card.add(userLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(14));
        card.add(passLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(8));
        card.add(messageLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(loginButton);
        card.add(Box.createVerticalStrut(16));
        card.add(footer);

        panel.add(card);
        return panel;
    }

    // ------------------------------------------------------------------
    //  LOGIN
    // ------------------------------------------------------------------
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        User user = authService.login(username, password);

        if (user == null) {
            messageLabel.setForeground(Theme.DANGER);
            messageLabel.setText(authService.getLastMessage());
            return;
        }

        new DashboardFrame(user).setVisible(true);
        dispose();
    }
}

// ===== PasswordUtil =====

/** Turns a plain password into a SHA-256 hash (64 hex characters). */
final class PasswordUtil {

    private PasswordUtil() {
        // Utility class: no objects needed.
    }

    public static String hash(String plainPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
