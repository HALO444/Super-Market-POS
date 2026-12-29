import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// All database work for suppliers
public class SupplierDAO {

    public List<Supplier> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM suppliers WHERE name LIKE ? OR phone LIKE ? ORDER BY name";
        List<Supplier> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, "%" + keyword + "%");
            pst.setString(2, "%" + keyword + "%");
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(new Supplier(rs.getInt("supplier_id"), rs.getString("name"),
                            rs.getString("phone"), rs.getString("address")));
                }
            }
        }
        return list;
    }

    public void add(Supplier s) throws SQLException {
        run("INSERT INTO suppliers (name, phone, address) VALUES (?, ?, ?)",
                s.getName(), s.getPhone(), s.getAddress());
    }

    public void update(Supplier s) throws SQLException {
        run("UPDATE suppliers SET name = ?, phone = ?, address = ? WHERE supplier_id = ?",
                s.getName(), s.getPhone(), s.getAddress(), s.getId());
    }

    public void delete(int id) throws SQLException {
        run("DELETE FROM suppliers WHERE supplier_id = ?", id);
    }

    private void run(String sql, Object... values) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                pst.setObject(i + 1, values[i]);
            }
            pst.executeUpdate();
        }
    }
}
