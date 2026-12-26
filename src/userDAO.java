import java.sql.*;

public class userDAO {

    // Adding a new user
    public boolean addUser(String username, String password, int role) {
        String sql = "INSERT INTO user (username, password_hash, role) VALUES (?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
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
            Connection con = DBConnection.getConnection();
            Statement st = con.createStatement();

            return st.executeQuery(
                "SELECT user_id, username, role FROM user"
            );

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Deleting a user
    public boolean deleteUser(int userId) {
        String sql = "DELETE FROM user WHERE user_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, userId);
            pst.executeUpdate();
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Search users by username
    public ResultSet searchUser(String searchText) {
        try {
            Connection con = DBConnection.getConnection();

            String sql = "SELECT user_id, username, role, account_status "
                       + "FROM user WHERE username LIKE ?";

            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, "%" + searchText + "%");

            return pst.executeQuery();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Get all users with account status
    public ResultSet getAllUsersWithStatus() {
        try {
            Connection con = DBConnection.getConnection();
            Statement st = con.createStatement();

            return st.executeQuery(
                "SELECT user_id, username, role, account_status FROM user"
            );

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Activate or deactivate a user account
    public boolean updateAccountStatus(int userId, String status) {

        if (!"ACTIVE".equals(status) && !"DEACTIVE".equals(status)) {
            return false;
        }

        String sql = "UPDATE user SET account_status = ? WHERE user_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, status);
            pst.setInt(2, userId);

            return pst.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}