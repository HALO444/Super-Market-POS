package util;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private static final String PROPERTIES_FILE = "db.properties";

    public static Connection getConnection() throws SQLException {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(PROPERTIES_FILE)) {
            props.load(fis);
        } catch (IOException e) {
            throw new SQLException(
                    "Missing or unreadable db.properties file in project root.", e
            );
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String password = props.getProperty("db.password", "");

        if (url == null || url.isBlank() || user == null || user.isBlank()) {
            throw new SQLException("db.url or db.user is missing in db.properties.");
        }

        return DriverManager.getConnection(url.trim(), user.trim(), password);
    }

    public static void main(String[] args) {
        String testSql = "SELECT 1";
        String countSql = "SELECT COUNT(*) AS active_count FROM items WHERE status = ?";

        try (Connection con = getConnection();
             PreparedStatement psTest = con.prepareStatement(testSql);
             ResultSet rsTest = psTest.executeQuery()) {

            if (rsTest.next()) {
                System.out.println("DB Connection SUCCESS! (SELECT 1 = " + rsTest.getInt(1) + ")");
            }

            try (PreparedStatement psCount = con.prepareStatement(countSql)) {
                psCount.setString(1, "ACTIVE");
                try (ResultSet rsCount = psCount.executeQuery()) {
                    if (rsCount.next()) {
                        System.out.println("Active items in database: " + rsCount.getInt("active_count"));
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("DB Connection FAILED: " + e.getMessage());
            e.printStackTrace();
        }
    }
}