import java.math.BigDecimal;
import java.sql.*;
import javax.swing.table.DefaultTableModel;

// Database work for low-stock alerts and the restock log
public class RestockDAO {

    public void loadLowStock(DefaultTableModel model) throws SQLException {
        load(model, "SELECT item_id, item_name, unit_type, stock_qty, reorder_level FROM items "
                + "WHERE status = 'ACTIVE' AND stock_qty <= reorder_level ORDER BY item_name");
    }

    public void loadHistory(DefaultTableModel model) throws SQLException {
        load(model, "SELECT i.item_name, r.qty_added, r.old_stock, r.new_stock, r.restocked_at "
                + "FROM restock_log r JOIN items i ON i.item_id = r.item_id "
                + "ORDER BY r.log_id DESC LIMIT 100");
    }

    private void load(DefaultTableModel model, String sql) throws SQLException {
        model.setRowCount(0);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            int columns = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                Object[] row = new Object[columns];
                for (int i = 0; i < columns; i++) {
                    row[i] = rs.getObject(i + 1);
                }
                model.addRow(row);
            }
        }
    }

    // Stock update and log insert succeed together or not at all
    public void restock(int itemId, BigDecimal qty) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                BigDecimal oldStock;
                try (PreparedStatement pst = con.prepareStatement(
                        "SELECT stock_qty FROM items WHERE item_id = ? FOR UPDATE")) {
                    pst.setInt(1, itemId);
                    try (ResultSet rs = pst.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Item not found");
                        }
                        oldStock = rs.getBigDecimal(1);
                    }
                }
                BigDecimal newStock = oldStock.add(qty);
                try (PreparedStatement pst = con.prepareStatement(
                        "UPDATE items SET stock_qty = ? WHERE item_id = ?")) {
                    pst.setBigDecimal(1, newStock);
                    pst.setInt(2, itemId);
                    pst.executeUpdate();
                }
                try (PreparedStatement pst = con.prepareStatement(
                        "INSERT INTO restock_log (item_id, qty_added, old_stock, new_stock) VALUES (?, ?, ?, ?)")) {
                    pst.setInt(1, itemId);
                    pst.setBigDecimal(2, qty);
                    pst.setBigDecimal(3, oldStock);
                    pst.setBigDecimal(4, newStock);
                    pst.executeUpdate();
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
