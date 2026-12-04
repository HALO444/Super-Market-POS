package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Product;
import util.DBConnection;

public class ProductDAO {

    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setItemId(rs.getInt("item_id"));
        p.setBarcode(rs.getString("barcode"));
        p.setItemName(rs.getString("item_name"));
        p.setUnitType(rs.getString("unit_type"));
        p.setBaseQty(rs.getInt("base_qty"));
        p.setUnitPrice(rs.getBigDecimal("unit_price"));
        p.setCostPrice(rs.getBigDecimal("cost_price"));
        p.setDiscountPercent(rs.getBigDecimal("discount_percent"));
        p.setStockQty(rs.getBigDecimal("stock_qty"));
        p.setStatus(rs.getString("status"));
        return p;
    }

    public List<Product> searchActiveByName(String keyword) throws SQLException {
        List<Product> results = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return results;
        }

        String sql = "SELECT item_id, barcode, item_name, unit_type, base_qty, unit_price, "
                + "cost_price, discount_percent, stock_qty, status "
                + "FROM items WHERE status = ? AND item_name LIKE ? "
                + "ORDER BY item_name ASC LIMIT 30";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "ACTIVE");
            ps.setString(2, "%" + keyword.trim() + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        }
        return results;
    }

    public Product findByBarcode(String barcode) throws SQLException {
        if (barcode == null || barcode.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT item_id, barcode, item_name, unit_type, base_qty, unit_price, "
                + "cost_price, discount_percent, stock_qty, status "
                + "FROM items WHERE barcode = ? LIMIT 1";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, barcode.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public Product findById(int itemId) throws SQLException {
        String sql = "SELECT item_id, barcode, item_name, unit_type, base_qty, unit_price, "
                + "cost_price, discount_percent, stock_qty, status "
                + "FROM items WHERE item_id = ? LIMIT 1";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public static void main(String[] args) {
        ProductDAO dao = new ProductDAO();
        try {
            System.out.println("=== Search 'Red Kekulu' ===");
            List<Product> list = dao.searchActiveByName("Red Kekulu");
            for (Product p : list) {
                System.out.println(p);
            }

            System.out.println("=== Barcode '0001234567895' ===");
            Product inactiveTest = dao.findByBarcode("0001234567895");
            System.out.println(inactiveTest != null
                    ? inactiveTest.getItemName() + " | status=" + inactiveTest.getStatus()
                    : "Not found");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}