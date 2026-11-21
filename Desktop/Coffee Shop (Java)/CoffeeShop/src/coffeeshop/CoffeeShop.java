
package coffeeshop;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.BorderLayout;
import java.awt.Component;
import javax.swing.JLabel;
import java.awt.GridLayout;
import javax.swing.JButton;

public class CoffeeShop {

    public static void main(String[] args) {

        JFrame frame = new JFrame();
        JPanel mainPanel = new JPanel();
        JPanel header = new JPanel(new BorderLayout());
        JPanel sidebar = new JPanel();

        sidebar.setLayout(new GridLayout(5, 1, 5, 15));
        sidebar.setBackground(new Color(65, 42, 30));
        sidebar.setPreferredSize(new java.awt.Dimension(200, 0));

        JButton orderTakingButton = new JButton("Order Taking");
        JButton orderHistoryButton = new JButton("Order History");
        JButton inventoryButton = new JButton("Inventory");
        JButton salesReportButton = new JButton("Sales Report");
        JButton aboutButton = new JButton("About the System");

        sidebar.add(orderTakingButton);
        sidebar.add(orderHistoryButton);
        sidebar.add(inventoryButton);
        sidebar.add(salesReportButton);
        sidebar.add(aboutButton);

        header.setBackground(new Color(65, 42, 30));
        header.setPreferredSize(new java.awt.Dimension(1000, 70));

        JLabel logo = new JLabel("  BREW HAVEN");
        logo.setForeground(Color.WHITE);
        logo.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 24));

        JLabel tagline = new JLabel("Coffee made with love ");
        tagline.setForeground(Color.WHITE);
        tagline.setFont(new java.awt.Font("Arial", java.awt.Font.PLAIN, 14));

        header.add(logo, BorderLayout.WEST);
        header.add(tagline, BorderLayout.EAST);

        mainPanel.setBackground(new Color(250, 246, 238));
        mainPanel.setLayout(new BorderLayout());

        mainPanel.add(header, BorderLayout.NORTH);
        mainPanel.add(sidebar, BorderLayout.WEST);

        JPanel contentPanel = new JPanel();
        contentPanel.setBackground(new Color(250, 246, 238));
        contentPanel.setBorder(
        javax.swing.BorderFactory.createEmptyBorder(25, 25 , 25, 25)
        );
        contentPanel.setLayout(new BorderLayout());

        JLabel heading = new JLabel("Order Taking");
        heading.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 28));
        heading.setForeground(new Color(65, 42, 30));

        JLabel description = new JLabel("Select your favorite coffee and start taking orders.");
        description.setFont(new java.awt.Font("Arial", java.awt.Font.PLAIN, 14));
        description.setForeground(new Color(145, 103, 75));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1));
        titlePanel.setBackground(new Color(250, 246, 238));

        titlePanel.add(heading);
        titlePanel.add(description);

        contentPanel.add(titlePanel, BorderLayout.NORTH);
       
        JPanel productsPanel = new JPanel();
        productsPanel.setBackground(new Color(250, 246, 238));
        productsPanel.setLayout(new GridLayout(2, 3, 15, 15));

        contentPanel.add(productsPanel, BorderLayout.CENTER);
        JPanel espressoPanel = new JPanel();
        espressoPanel.setBackground(Color.WHITE);
        espressoPanel.setLayout(new GridLayout(3, 1, 5, 5));

        JLabel espressoName = new JLabel("Espresso");
        espressoName.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 18));
        espressoName.setForeground(new Color(65, 42, 30));

        JLabel espressoPrice = new JLabel("₱80.00");
        espressoPrice.setFont(new java.awt.Font("Arial", java.awt.Font.PLAIN, 14));
        espressoPrice.setForeground(new Color(145, 103, 75));

        JButton espressoButton = new JButton("Add to Order");

        espressoPanel.add(espressoName);
        espressoPanel.add(espressoPrice);
        espressoPanel.add(espressoButton);
        productsPanel.add(espressoPanel);
        mainPanel.add(contentPanel, BorderLayout.CENTER);

        frame.add(mainPanel);

        frame.setTitle("Brew Haven Coffee Shop");
        frame.setSize(1000, 650);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        frame.setVisible(true);

    }

}
