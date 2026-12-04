package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import model.CartItem;
import model.Product;
import util.DBConnection;

public class DraftDAO {

    public static class DraftTemplateInfo {
        private final int templateId;
        private final String templateName;
        private final String createdByUsername;
        private final Timestamp createdAt;

        public DraftTemplateInfo(int templateId, String templateName, String createdByUsername, Timestamp createdAt) {
            this.templateId = templateId;
            this.templateName = templateName;
            this.createdByUsername = createdByUsername;
            this.createdAt = createdAt;
        }

        public int getTemplateId() {
            return templateId;
        }

        public String getTemplateName() {
            return templateName;
        }

        @Override
        public String toString() {
            return templateName + " (by " + createdByUsername + " | " + createdAt + ")";
        }
    }

    public int saveDraftTemplate(int createdBy, String templateName, List<CartItem> items) throws SQLException {
        if (templateName == null || templateName.trim().isEmpty()) {
            throw new IllegalArgumentException("Template name is required.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Cannot save an empty cart as a draft template.");
        }

        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            int templateId;
            String insertHeader = "INSERT INTO pos_draft_templates (created_by, template_name) VALUES (?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertHeader, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, createdBy);
                ps.setString(2, templateName.trim());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Failed to get draft template ID.");
                    }
                    templateId = keys.getInt(1);
                }
            }

            String insertItem = "INSERT INTO pos_draft_items "
                    + "(template_id, item_id, source_type, item_name_snapshot, quantity, unit_type, "
                    + "base_qty_snapshot, unit_price_snapshot, discount_type, discount_value) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement psItem = con.prepareStatement(insertItem)) {
                for (CartItem item : items) {
                    psItem.setInt(1, templateId);
                    if (item.isCustom() || item.getItemId() == null) {
                        psItem.setNull(2, Types.INTEGER);
                    } else {
                        psItem.setInt(2, item.getItemId());
                    }
                    psItem.setString(3, item.getSourceType());
                    psItem.setString(4, item.getItemName());
                    psItem.setBigDecimal(5, item.getQuantity());
                    psItem.setString(6, item.getUnitType());
                    psItem.setInt(7, item.getBaseQty());
                    psItem.setBigDecimal(8, item.getUnitPrice());
                    psItem.setString(9, item.getDiscountType());
                    psItem.setBigDecimal(10, item.getDiscountValue());
                    psItem.addBatch();
                }
                psItem.executeBatch();
            }

            con.commit();
            return templateId;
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

    public List<DraftTemplateInfo> listDraftTemplates() throws SQLException {
        List<DraftTemplateInfo> list = new ArrayList<>();
        String sql = "SELECT t.template_id, t.template_name, u.username, t.created_at "
                + "FROM pos_draft_templates t "
                + "JOIN user u ON t.created_by = u.user_id "
                + "ORDER BY t.created_at DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new DraftTemplateInfo(
                        rs.getInt("template_id"),
                        rs.getString("template_name"),
                        rs.getString("username"),
                        rs.getTimestamp("created_at")
                ));
            }
        }
        return list;
    }

    public List<CartItem> loadDraftItems(int templateId) throws SQLException {
        List<CartItem> items = new ArrayList<>();
        String sql = "SELECT di.item_id, di.source_type, di.item_name_snapshot, di.quantity, "
                + "di.unit_type, di.base_qty_snapshot, di.unit_price_snapshot, "
                + "di.discount_type, di.discount_value, "
                + "i.stock_qty, i.status AS product_status, i.barcode, i.cost_price, i.discount_percent "
                + "FROM pos_draft_items di "
                + "LEFT JOIN items i ON di.item_id = i.item_id "
                + "WHERE di.template_id = ? "
                + "ORDER BY di.draft_item_id ASC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, templateId);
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
}