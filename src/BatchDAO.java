import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// All database work for item batches
public class BatchDAO {

    // Each entry is shown as "id - name" in a drop-down list
    public List<String> itemChoices() throws SQLException {
        return choices("SELECT item_id, item_name FROM items WHERE status = 'ACTIVE' ORDER BY item_name");
    }

    public List<String> supplierChoices() throws SQLException {
        return choices("SELECT supplier_id, name FROM suppliers ORDER BY name");
    }

    private List<String> choices(String sql) throws SQLException {
        List<String> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getInt(1) + " - " + rs.getString(2));
            }
        }
        return list;
    }

    // days = null shows every batch, otherwise only expired or expiring within that many days
    public List<Object[]> find(Integer days) throws SQLException {
        String sql = "SELECT b.batch_id, i.item_name, s.name, b.quantity, b.expiry_date, "
                + "DATEDIFF(b.expiry_date, CURDATE()) "
                + "FROM item_batches b JOIN items i ON i.item_id = b.item_id "
                + "LEFT JOIN suppliers s ON s.supplier_id = b.supplier_id "
                + (days == null ? "" : "WHERE DATEDIFF(b.expiry_date, CURDATE()) <= ? ")
                + "ORDER BY b.expiry_date";
        List<Object[]> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            if (days != null) {
                pst.setInt(1, days);
            }
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    int left = rs.getInt(6);
                    String status = left < 0 ? "EXPIRED" : left <= 30 ? "EXPIRING SOON" : "OK";
                    rows.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3),
                            rs.getBigDecimal(4), rs.getDate(5), left, status});
                }
            }
        }
        return rows;
    }

    public void add(ItemBatch batch) throws SQLException {
        String insertSql = "INSERT INTO item_batches (item_id, supplier_id, quantity, expiry_date) VALUES (?, ?, ?, ?)";
        String updateStockSql = "UPDATE items SET stock_qty = stock_qty + ? WHERE item_id = ?";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement pst = con.prepareStatement(insertSql)) {
                    pst.setInt(1, batch.getItemId());
                    pst.setInt(2, batch.getSupplierId());
                    pst.setBigDecimal(3, batch.getQuantity());
                    pst.setDate(4, Date.valueOf(batch.getExpiryDate()));
                    pst.executeUpdate();
                }
                try (PreparedStatement pst = con.prepareStatement(updateStockSql)) {
                    pst.setBigDecimal(1, batch.getQuantity());
                    pst.setInt(2, batch.getItemId());
                    pst.executeUpdate();
                }
                con.commit();
            } catch (SQLException e) {
                try {
                    con.rollback();
                } catch (SQLException rbEx) {
                    e.addSuppressed(rbEx);
                }
                throw e;
            }
        }
    }

    public boolean delete(int batchId) throws SQLException {
        String selectSql = "SELECT item_id, quantity FROM item_batches WHERE batch_id = ? FOR UPDATE";
        String deleteSql = "DELETE FROM item_batches WHERE batch_id = ?";
        String updateStockSql = "UPDATE items SET stock_qty = GREATEST(stock_qty - ?, 0) WHERE item_id = ?";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int itemId;
                BigDecimal quantity;
                try (PreparedStatement pst = con.prepareStatement(selectSql)) {
                    pst.setInt(1, batchId);
                    try (ResultSet rs = pst.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return false;
                        }
                        itemId = rs.getInt("item_id");
                        quantity = rs.getBigDecimal("quantity");
                    }
                }
                try (PreparedStatement pst = con.prepareStatement(deleteSql)) {
                    pst.setInt(1, batchId);
                    pst.executeUpdate();
                }
                try (PreparedStatement pst = con.prepareStatement(updateStockSql)) {
                    pst.setBigDecimal(1, quantity);
                    pst.setInt(2, itemId);
                    pst.executeUpdate();
                }
                con.commit();
                return true;
            } catch (SQLException e) {
                try {
                    con.rollback();
                } catch (SQLException rbEx) {
                    e.addSuppressed(rbEx);
                }
                throw e;
            }
        }
    }
}
