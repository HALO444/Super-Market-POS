package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import model.CartItem;
import model.Product;
import model.Sale;
import service.CartService;
import util.DBConnection;
import model.Payment;

public class SaleDAO {

    private static final DateTimeFormatter RECEIPT_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    public static String generateReceiptNo(String prefix) {
        return prefix + "-" + LocalDateTime.now().format(RECEIPT_FMT);
    }

    public int saveHeldSale(Integer existingHeldSaleId, int cashierId, CartService cart) throws SQLException {
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("Cannot hold an empty cart.");
        }

        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            int saleId;
            if (existingHeldSaleId != null) {
                String updateSql = "UPDATE pos_sales SET cashier_id = ?, sale_date = NOW(), "
                        + "subtotal = ?, item_discount_total = ?, bill_discount_type = ?, "
                        + "bill_discount_value = ?, bill_discount_amount = ?, grand_total = ? "
                        + "WHERE sale_id = ? AND sale_status = 'HELD'";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, cashierId);
                    ps.setBigDecimal(2, cart.getSubtotal());
                    ps.setBigDecimal(3, cart.getItemDiscountTotal());
                    ps.setString(4, cart.getBillDiscountType());
                    ps.setBigDecimal(5, cart.getBillDiscountValue());
                    ps.setBigDecimal(6, cart.getBillDiscountAmount());
                    ps.setBigDecimal(7, cart.getGrandTotal());
                    ps.setInt(8, existingHeldSaleId);
                    int updated = ps.executeUpdate();
                    if (updated == 0) {
                        throw new SQLException("Held sale no longer exists or was already completed.");
                    }
                }
                saleId = existingHeldSaleId;

                try (PreparedStatement psDel = con.prepareStatement("DELETE FROM pos_sale_items WHERE sale_id = ?")) {
                    psDel.setInt(1, saleId);
                    psDel.executeUpdate();
                }
            } else {
                String receiptNo = generateReceiptNo("HOLD");
                String insertSql = "INSERT INTO pos_sales "
                        + "(receipt_no, cashier_id, sale_status, subtotal, item_discount_total, "
                        + "bill_discount_type, bill_discount_value, bill_discount_amount, grand_total, stock_deducted) "
                        + "VALUES (?, ?, 'HELD', ?, ?, ?, ?, ?, ?, 0)";
                try (PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, receiptNo);
                    ps.setInt(2, cashierId);
                    ps.setBigDecimal(3, cart.getSubtotal());
                    ps.setBigDecimal(4, cart.getItemDiscountTotal());
                    ps.setString(5, cart.getBillDiscountType());
                    ps.setBigDecimal(6, cart.getBillDiscountValue());
                    ps.setBigDecimal(7, cart.getBillDiscountAmount());
                    ps.setBigDecimal(8, cart.getGrandTotal());
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve held sale ID.");
                        }
                        saleId = keys.getInt(1);
                    }
                }
            }

            insertSaleItems(con, saleId, cart.getItems());
            con.commit();
            return saleId;
        } catch (SQLException ex) {
            if (con != null) {
                try {
                    con.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw ex;
        } finally {
            if (con != null) {
                try {
                    con.setAutoCommit(true);
                    con.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public void insertSaleItems(Connection con, int saleId, List<CartItem> items) throws SQLException {
        String sql = "INSERT INTO pos_sale_items "
                + "(sale_id, item_id, source_type, item_name_snapshot, quantity, unit_type, "
                + "base_qty_snapshot, unit_price_snapshot, discount_type, discount_value, discount_amount, line_total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (CartItem item : items) {
                ps.setInt(1, saleId);
                if (item.isCustom() || item.getItemId() == null) {
                    ps.setNull(2, Types.INTEGER);
                } else {
                    ps.setInt(2, item.getItemId());
                }
                ps.setString(3, item.getSourceType());
                ps.setString(4, item.getItemName());
                ps.setBigDecimal(5, item.getQuantity());
                ps.setString(6, item.getUnitType());
                ps.setInt(7, item.getBaseQty());
                ps.setBigDecimal(8, item.getUnitPrice());
                ps.setString(9, item.getDiscountType());
                ps.setBigDecimal(10, item.getDiscountValue());
                ps.setBigDecimal(11, item.getLineDiscountAmount());
                ps.setBigDecimal(12, item.getLineTotal());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<Sale> listHeldSales() throws SQLException {
        List<Sale> list = new ArrayList<>();
        String sql = "SELECT s.sale_id, s.receipt_no, s.cashier_id, u.username AS cashier_username, "
                + "s.sale_date, s.sale_status, s.subtotal, s.item_discount_total, "
                + "s.bill_discount_type, s.bill_discount_value, s.bill_discount_amount, "
                + "s.grand_total, s.stock_deducted "
                + "FROM pos_sales s "
                + "JOIN user u ON s.cashier_id = u.user_id "
                + "WHERE s.sale_status = 'HELD' "
                + "ORDER BY s.sale_date DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapSaleRow(rs));
            }
        }
        return list;
    }

    public List<CartItem> loadSaleItemsForCart(int saleId) throws SQLException {
        List<CartItem> items = new ArrayList<>();
        String sql = "SELECT si.item_id, si.source_type, si.item_name_snapshot, si.quantity, "
                + "si.unit_type, si.base_qty_snapshot, si.unit_price_snapshot, "
                + "si.discount_type, si.discount_value, "
                + "i.stock_qty, i.status AS product_status, i.barcode, i.cost_price, i.discount_percent "
                + "FROM pos_sale_items si "
                + "LEFT JOIN items i ON si.item_id = i.item_id "
                + "WHERE si.sale_id = ? "
                + "ORDER BY si.sale_item_id ASC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String sourceType = rs.getString("source_type");
                    int itemIdObj = rs.getInt("item_id");
                    boolean hasItemId = !rs.wasNull();

                    String itemName = rs.getString("item_name_snapshot");
                    BigDecimal qty = rs.getBigDecimal("quantity");
                    String unitType = rs.getString("unit_type");
                    int baseQty = rs.getInt("base_qty_snapshot");
                    BigDecimal unitPrice = rs.getBigDecimal("unit_price_snapshot");
                    String discType = rs.getString("discount_type");
                    BigDecimal discVal = rs.getBigDecimal("discount_value");

                    CartItem cartItem;
                    if ("PRODUCT".equalsIgnoreCase(sourceType) && hasItemId) {
                        Product p = new Product();
                        p.setItemId(itemIdObj);
                        p.setBarcode(rs.getString("barcode"));
                        p.setItemName(itemName);
                        p.setUnitType(unitType);
                        p.setBaseQty(baseQty);
                        p.setUnitPrice(unitPrice);
                        p.setCostPrice(rs.getBigDecimal("cost_price"));
                        p.setDiscountPercent(rs.getBigDecimal("discount_percent"));
                        p.setStockQty(rs.getBigDecimal("stock_qty"));
                        p.setStatus(rs.getString("product_status"));

                        cartItem = new CartItem(p, qty);
                        cartItem.setDiscountType(discType);
                        cartItem.setDiscountValue(discVal);
                    } else {
                        cartItem = new CartItem(itemName, unitType, baseQty, unitPrice, qty, discType, discVal);
                    }
                    items.add(cartItem);
                }
            }
        }
        return items;
    }
public List<Sale> listCompletedSales(String receiptKeyword) throws SQLException {
        List<Sale> list = new ArrayList<>();
        String keyword = receiptKeyword == null ? "" : receiptKeyword.trim();
        String sql = "SELECT s.sale_id, s.receipt_no, s.cashier_id, u.username AS cashier_username, "
                + "s.sale_date, s.sale_status, s.subtotal, s.item_discount_total, "
                + "s.bill_discount_type, s.bill_discount_value, s.bill_discount_amount, "
                + "s.grand_total, s.stock_deducted "
                + "FROM pos_sales s "
                + "JOIN user u ON s.cashier_id = u.user_id "
                + "WHERE s.sale_status = 'COMPLETED' "
                + (keyword.isEmpty() ? "" : "AND s.receipt_no LIKE ? ")
                + "ORDER BY s.completed_at DESC, s.sale_id DESC LIMIT 50";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (!keyword.isEmpty()) {
                ps.setString(1, "%" + keyword + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSaleRow(rs));
                }
            }
        }
        return list;
    }

    public Payment findPaymentBySaleId(int saleId) throws SQLException {
        String sql = "SELECT payment_id, sale_id, payment_method, amount, reference_no, payment_date "
                + "FROM pos_payments WHERE sale_id = ? ORDER BY payment_id ASC LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Payment p = new Payment();
                    p.setPaymentId(rs.getInt("payment_id"));
                    p.setSaleId(rs.getInt("sale_id"));
                    p.setPaymentMethod(rs.getString("payment_method"));
                    p.setAmount(rs.getBigDecimal("amount"));
                    p.setReferenceNo(rs.getString("reference_no"));
                    p.setPaymentDate(rs.getTimestamp("payment_date"));
                    return p;
                }
            }
        }
        return null;
    }
    protected Sale mapSaleRow(ResultSet rs) throws SQLException {
        Sale s = new Sale();
        s.setSaleId(rs.getInt("sale_id"));
        s.setReceiptNo(rs.getString("receipt_no"));
        s.setCashierId(rs.getInt("cashier_id"));
        s.setCashierUsername(rs.getString("cashier_username"));
        s.setSaleDate(rs.getTimestamp("sale_date"));
        s.setSaleStatus(rs.getString("sale_status"));
        s.setSubtotal(rs.getBigDecimal("subtotal"));
        s.setItemDiscountTotal(rs.getBigDecimal("item_discount_total"));
        s.setBillDiscountType(rs.getString("bill_discount_type"));
        s.setBillDiscountValue(rs.getBigDecimal("bill_discount_value"));
        s.setBillDiscountAmount(rs.getBigDecimal("bill_discount_amount"));
        s.setGrandTotal(rs.getBigDecimal("grand_total"));
        s.setStockDeducted(rs.getBoolean("stock_deducted"));
        return s;
    }
}