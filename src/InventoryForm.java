//package com.supermarket.inventory;

import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class InventoryForm extends JFrame {

    private JTextField txtBarcode, txtItemName, txtBaseQty, txtUnitPrice, txtCostPrice, txtDiscount, txtStockQty, txtSearch;
    private JComboBox<String> cmbUnitType;
    private JButton btnAdd, btnUpdate, btnDeactivate, btnClear, btnSearch;
    private JTable tblItems;
    private DefaultTableModel model;

    public InventoryForm() {
        setTitle("Inventory Management - SuperMarketPOS");
        setSize(1050, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(240, 245, 250));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(0, 102, 204));
        headerPanel.setPreferredSize(new Dimension(1050, 70));

        JLabel lblTitle = new JLabel("  INVENTORY MANAGEMENT");
        lblTitle.setFont(new Font("Arial", Font.BOLD, 22));
        lblTitle.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("SuperMarket POS  ");
        lblSub.setFont(new Font("Arial", Font.PLAIN, 13));
        lblSub.setForeground(new Color(200, 225, 255));

        headerPanel.add(lblTitle, BorderLayout.WEST);
        headerPanel.add(lblSub, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(8, 2, 10, 12));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));

        txtBarcode = new JTextField();
        txtItemName = new JTextField();
        cmbUnitType = new JComboBox<>(new String[]{"UNIT", "G", "ML"});
        txtBaseQty = new JTextField("1");
        txtUnitPrice = new JTextField();
        txtCostPrice = new JTextField();
        txtDiscount = new JTextField("0");
        txtStockQty = new JTextField();

        JTextField[] allFields = {txtBarcode, txtItemName, txtBaseQty, txtUnitPrice, txtCostPrice, txtDiscount, txtStockQty};
        for (JTextField f : allFields) {
            f.setFont(new Font("Arial", Font.PLAIN, 14));
            f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(200, 200, 200)),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        }
        cmbUnitType.setFont(new Font("Arial", Font.PLAIN, 14));
        cmbUnitType.setBackground(Color.WHITE);

        Font lblFont = new Font("Arial", Font.BOLD, 13);
        JLabel[] labels = {
            new JLabel("Barcode:"), new JLabel("Item Name:"),
            new JLabel("Unit Type:"), new JLabel("Base Qty:"),
            new JLabel("Unit Price:"), new JLabel("Cost Price:"),
            new JLabel("Discount %:"), new JLabel("Stock Qty:")
        };
        for (JLabel l : labels) {
            l.setFont(lblFont);
        }

        formPanel.add(labels[0]);
        formPanel.add(txtBarcode);
        formPanel.add(labels[1]);
        formPanel.add(txtItemName);
        formPanel.add(labels[2]);
        formPanel.add(cmbUnitType);
        formPanel.add(labels[3]);
        formPanel.add(txtBaseQty);
        formPanel.add(labels[4]);
        formPanel.add(txtUnitPrice);
        formPanel.add(labels[5]);
        formPanel.add(txtCostPrice);
        formPanel.add(labels[6]);
        formPanel.add(txtDiscount);
        formPanel.add(labels[7]);
        formPanel.add(txtStockQty);

        JPanel btnPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        btnPanel.setBackground(Color.WHITE);
        btnPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 15, 20));
        btnAdd = new JButton("Add");
        btnUpdate = new JButton("Update");
        btnDeactivate = new JButton("Deactivate");
        btnClear = new JButton("Clear");

        styleButton(btnAdd, new Color(0, 180, 100));
        styleButton(btnUpdate, new Color(255, 140, 0));
        styleButton(btnDeactivate, new Color(220, 50, 50));
        styleButton(btnClear, new Color(120, 120, 120));

        btnPanel.add(btnAdd);
        btnPanel.add(btnUpdate);
        btnPanel.add(btnDeactivate);
        btnPanel.add(btnClear);

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(Color.WHITE);
        leftPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 5));
        leftPanel.add(formPanel, BorderLayout.CENTER);
        leftPanel.add(btnPanel, BorderLayout.SOUTH);

        JPanel rightPanel = new JPanel(new BorderLayout(5, 10));
        rightPanel.setBackground(Color.WHITE);
        rightPanel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 10));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBackground(Color.WHITE);
        txtSearch = new JTextField(18);
        txtSearch.setFont(new Font("Arial", Font.PLAIN, 14));
        btnSearch = new JButton("Search");
        styleButton(btnSearch, new Color(0, 102, 204));
        btnSearch.setPreferredSize(new Dimension(110, 38));

        JLabel lblSearch = new JLabel("Search:");
        lblSearch.setFont(lblFont);
        searchPanel.add(lblSearch);
        searchPanel.add(txtSearch);
        searchPanel.add(btnSearch);

        String[] columns = {"Item ID", "Barcode", "Item Name", "Unit Type", "Unit Price", "Stock Qty", "Status"};
        model = new DefaultTableModel(columns, 0);
        tblItems = new JTable(model);

        tblItems.getTableHeader().setBackground(new Color(0, 102, 204));
        tblItems.getTableHeader().setForeground(Color.WHITE);
        tblItems.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        tblItems.setRowHeight(28);
        tblItems.setFont(new Font("Arial", Font.PLAIN, 13));
        tblItems.setSelectionBackground(new Color(200, 225, 255));
        tblItems.setGridColor(new Color(230, 230, 230));
        tblItems.setShowGrid(true);

        JScrollPane scroll = new JScrollPane(tblItems);

        rightPanel.add(searchPanel, BorderLayout.NORTH);
        rightPanel.add(scroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        split.setDividerLocation(380);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        btnAdd.addActionListener(e -> addItem());
        btnUpdate.addActionListener(e -> updateItem());
        btnDeactivate.addActionListener(e -> deactivateItem());
        btnClear.addActionListener(e -> clearFields());
        btnSearch.addActionListener(e -> searchItem());

        tblItems.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int row = tblItems.getSelectedRow();
                if (row != -1) {
                    // Check Item ID (column 0) instead of Barcode (column 1)
                    if (model.getValueAt(row, 0) == null) {
                        return;
                    }

                    txtBarcode.setText(getCellValue(row, 1));
                    txtItemName.setText(getCellValue(row, 2));
                    cmbUnitType.setSelectedItem(getCellValue(row, 3));
                    txtUnitPrice.setText(getCellValue(row, 4));
                    txtStockQty.setText(getCellValue(row, 5));
                    txtBaseQty.setText("1");
                    txtCostPrice.setText("0");
                    txtDiscount.setText("0");
                }
            }
        });

        loadTable();

        tblItems.getColumnModel().getColumn(0).setPreferredWidth(60);
        tblItems.getColumnModel().getColumn(1).setPreferredWidth(120);
        tblItems.getColumnModel().getColumn(2).setPreferredWidth(200);
        tblItems.getColumnModel().getColumn(3).setPreferredWidth(70);
        tblItems.getColumnModel().getColumn(4).setPreferredWidth(90);
        tblItems.getColumnModel().getColumn(5).setPreferredWidth(90);
        tblItems.getColumnModel().getColumn(6).setPreferredWidth(80);
        tblItems.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    }

    private String getCellValue(int row, int col) {
        Object val = model.getValueAt(row, col);
        return (val == null) ? "" : val.toString();
    }

    private void styleButton(JButton btn, Color bg) {
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Arial", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(130, 38));
    }

    private void loadTable() {
        try {
            Connection con = DBConnection.getConnection();
            String sql = "SELECT item_id, barcode, item_name, unit_type, unit_price, stock_qty, status FROM items WHERE status='ACTIVE'";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();
            model.setRowCount(0);
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("item_id"),
                    rs.getString("barcode"),
                    rs.getString("item_name"),
                    rs.getString("unit_type"),
                    rs.getDouble("unit_price"),
                    rs.getDouble("stock_qty"),
                    rs.getString("status")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load table: " + e.getMessage());
        }
    }

    private void clearFields() {
        txtBarcode.setText("");
        txtItemName.setText("");
        txtBaseQty.setText("1");
        txtUnitPrice.setText("");
        txtCostPrice.setText("");
        txtDiscount.setText("0");
        txtStockQty.setText("");
        txtSearch.setText("");
    }

    private void addItem() {
        try {
            if (txtItemName.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter Item Name!");
                return;
            }
            String barcode = txtBarcode.getText().trim();
            String name = txtItemName.getText().trim();
            String unitType = cmbUnitType.getSelectedItem().toString();
            int baseQty = Integer.parseInt(txtBaseQty.getText().trim());
            double unitPrice = Double.parseDouble(txtUnitPrice.getText().trim());
            double costPrice = txtCostPrice.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtCostPrice.getText().trim());
            double discount = txtDiscount.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtDiscount.getText().trim());
            double stock = Double.parseDouble(txtStockQty.getText().trim());

            if (unitPrice < 0 || stock < 0) {
                JOptionPane.showMessageDialog(this, "Price / Stock cannot be negative!");
                return;
            }

            Connection con = DBConnection.getConnection();
            String sql = "INSERT INTO items (barcode, item_name, unit_type, base_qty, unit_price, cost_price, discount_percent, stock_qty, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, barcode);
            pst.setString(2, name);
            pst.setString(3, unitType);
            pst.setInt(4, baseQty);
            pst.setDouble(5, unitPrice);
            pst.setDouble(6, costPrice);
            pst.setDouble(7, discount);
            pst.setDouble(8, stock);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "Item added successfully!");
            loadTable();
            clearFields();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter numbers only in numeric fields!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void updateItem() {
        try {
            int row = tblItems.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select an item from the table!");
                return;
            }
            int id = Integer.parseInt(model.getValueAt(row, 0).toString());

            int baseQty = txtBaseQty.getText().trim().isEmpty() ? 1 : Integer.parseInt(txtBaseQty.getText().trim());
            double unitPrice = txtUnitPrice.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtUnitPrice.getText().trim());
            double costPrice = txtCostPrice.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtCostPrice.getText().trim());
            double discount = txtDiscount.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtDiscount.getText().trim());
            double stock = txtStockQty.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtStockQty.getText().trim());

            Connection con = DBConnection.getConnection();
            String sql = "UPDATE items SET barcode=?, item_name=?, unit_type=?, base_qty=?, unit_price=?, cost_price=?, discount_percent=?, stock_qty=? WHERE item_id=?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, txtBarcode.getText().trim());
            pst.setString(2, txtItemName.getText().trim());
            pst.setString(3, cmbUnitType.getSelectedItem().toString());
            pst.setInt(4, baseQty);
            pst.setDouble(5, unitPrice);
            pst.setDouble(6, costPrice);
            pst.setDouble(7, discount);
            pst.setDouble(8, stock);
            pst.setInt(9, id);
            pst.executeUpdate();
            JOptionPane.showMessageDialog(this, "Updated successfully!");
            loadTable();
            clearFields();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void deactivateItem() {
        try {
            int row = tblItems.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select an item from the table!");
                return;
            }
            int id = Integer.parseInt(model.getValueAt(row, 0).toString());
            Connection con = DBConnection.getConnection();
            String sql = "UPDATE items SET status='INACTIVE' WHERE item_id=?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, id);
            pst.executeUpdate();
            JOptionPane.showMessageDialog(this, "Deactivated successfully!");
            loadTable();
            clearFields();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void searchItem() {
        try {
            String keyword = txtSearch.getText().trim();
            Connection con = DBConnection.getConnection();
            String sql = "SELECT item_id, barcode, item_name, unit_type, unit_price, stock_qty, status FROM items WHERE item_name LIKE ? AND status='ACTIVE'";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, "%" + keyword + "%");
            ResultSet rs = pst.executeQuery();
            model.setRowCount(0);
            while (rs.next()) {
                model.addRow(new Object[]{rs.getInt("item_id"), rs.getString("barcode"), rs.getString("item_name"), rs.getString("unit_type"), rs.getDouble("unit_price"), rs.getDouble("stock_qty"), rs.getString("status")});
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new InventoryForm().setVisible(true);
        });
    }
}
