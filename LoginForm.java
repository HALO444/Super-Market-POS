package com.supermarket.inventory;

import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginForm extends JFrame {

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin;

    public LoginForm() {
        setTitle("Login - SuperMarket POS");
        setSize(420, 480);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        add(mainPanel);

        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(new Color(0, 102, 204));
        headerPanel.setPreferredSize(new Dimension(420, 120));
        headerPanel.setLayout(new GridLayout(2, 1));

        JLabel lblTitle = new JLabel("SuperMarket POS", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Arial", Font.BOLD, 28));
        lblTitle.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("Inventory Management System", SwingConstants.CENTER);
        lblSub.setFont(new Font("Arial", Font.PLAIN, 14));
        lblSub.setForeground(Color.WHITE);

        headerPanel.add(lblTitle);
        headerPanel.add(lblSub);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new GridLayout(5, 1, 10, 10));
        centerPanel.setBorder(new EmptyBorder(30, 40, 20, 40));
        centerPanel.setBackground(Color.WHITE);

        JLabel lblUser = new JLabel("Username");
        lblUser.setFont(new Font("Arial", Font.BOLD, 13));
        txtUsername = new JTextField();
        txtUsername.setFont(new Font("Arial", Font.PLAIN, 15));

        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(new Font("Arial", Font.BOLD, 13));
        txtPassword = new JPasswordField();
        txtPassword.setFont(new Font("Arial", Font.PLAIN, 15));

        btnLogin = new JButton("LOGIN");
        btnLogin.setFont(new Font("Arial", Font.BOLD, 16));
        btnLogin.setBackground(new Color(0, 180, 100));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setFocusPainted(false);
        btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));

        centerPanel.add(lblUser);
        centerPanel.add(txtUsername);
        centerPanel.add(lblPass);
        centerPanel.add(txtPassword);
        centerPanel.add(btnLogin);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        JLabel lblFooter = new JLabel("Admin & Manager Only | Inventory Access", SwingConstants.CENTER);
        lblFooter.setFont(new Font("Arial", Font.ITALIC, 11));
        lblFooter.setForeground(Color.GRAY);
        lblFooter.setBorder(new EmptyBorder(0, 0, 20, 0));
        mainPanel.add(lblFooter, BorderLayout.SOUTH);

        btnLogin.addActionListener(e -> checkLogin());
        txtPassword.addActionListener(e -> checkLogin());
    }

    private void checkLogin() {
        try {
            String username = txtUsername.getText().trim();
            String password = new String(txtPassword.getPassword()).trim();

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter username and password!");
                return;
            }

            Connection con = DBConnection.getConnection();
            String sql = "SELECT * FROM user WHERE username=? AND password_hash=?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, username);
            pst.setString(2, password);
            ResultSet rs = pst.executeQuery();

            if (rs.next()) {
                int role = rs.getInt("role");
                if (role == 1 || role == 2) {
                    JOptionPane.showMessageDialog(this, "Welcome " + username + "!");
                    this.dispose();
                    new InventoryForm().setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(this, "You are not allowed to access Inventory! You are Staff.");
                }
            } else {
                JOptionPane.showMessageDialog(this, "Username or Password is incorrect!");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new LoginForm().setVisible(true);
        });
    }
}