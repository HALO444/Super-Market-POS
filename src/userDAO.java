import java.sql.*;

public class userDAO {

    private Connection getConnection() throws SQLException {
        String url = "jdbc:mysql://localhost:3306/supermarket";
        String user = "root";
        String pass = "";
        return DriverManager.getConnection(url, user, pass);
    }

    // Adding a new user
    public boolean addUser(String username, String password, int role) {
        String sql = "INSERT INTO user (username, password_hash, role) VALUES (?, ?, ?)";
        try (Connection con = getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            String hashed = PasswordHash.hashPassword(password);

            pst.setString(1, username);
            pst.setString(2, hashed);
            pst.setInt(3, role);
            pst.executeUpdate();
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Selecting all users
    public ResultSet getAllUsers() {
        try {
            Connection con = getConnection();
            Statement st = con.createStatement();
            return st.executeQuery("SELECT user_id, username, role FROM user");
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Deleting a user
    public boolean deleteUser(int userId) {
        String sql = "DELETE FROM user WHERE user_id = ?";
        try (Connection con = getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, userId);
            pst.executeUpdate();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}