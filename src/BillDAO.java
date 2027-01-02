import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;
import java.sql.Statement;
import java.sql.Types;

/**
 * Data Access Object for retrieving previously saved bills and their line items.
 * Uses the project's existing DBConnection class (read-only operations).
 */
public class BillDAO {

    /**
     * Finds a bill by exact `bill_no` along with all of its line items.
     *
     * @param billNo exact bill number to search for
     * @return the matching BillRecord, or null if no bill was found
     * @throws SQLException if a database connection or query error occurs
     */
    public BillRecord findBillByNo(String billNo) throws SQLException {
        if (billNo == null || billNo.trim().isEmpty()) {
            return null;
        }

        String headerSql = "SELECT bill_id, bill_no, bill_date, bill_time, "
                + "customer_phone, customer_address, "
                + "total_discount, total_price, amount_paid, balance_amount "
                + "FROM bills WHERE bill_no = ?";

        String itemsSql = "SELECT bill_item_id, bill_id, item_name, item_qty, "
                + "unit_price, discount_amount, line_total "
                + "FROM bill_items WHERE bill_id = ? ORDER BY bill_item_id ASC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement headerPst = con.prepareStatement(headerSql)) {

            headerPst.setString(1, billNo.trim());

            try (ResultSet headerRs = headerPst.executeQuery()) {
                if (!headerRs.next()) {
                    return null;
                }

                int billId = headerRs.getInt("bill_id");
                Date sqlDate = headerRs.getDate("bill_date");
                Time sqlTime = headerRs.getTime("bill_time");
                LocalDate billDate = sqlDate != null ? sqlDate.toLocalDate() : null;
                LocalTime billTime = sqlTime != null ? sqlTime.toLocalTime() : null;

                List<BillItemRecord> items = new ArrayList<>();
                try (PreparedStatement itemsPst = con.prepareStatement(itemsSql)) {
                    itemsPst.setInt(1, billId);
                    try (ResultSet itemsRs = itemsPst.executeQuery()) {
                        while (itemsRs.next()) {
                            items.add(new BillItemRecord(
                                    itemsRs.getInt("bill_item_id"),
                                    itemsRs.getInt("bill_id"),
                                    itemsRs.getString("item_name"),
                                    itemsRs.getBigDecimal("item_qty"),
                                    itemsRs.getBigDecimal("unit_price"),
                                    itemsRs.getBigDecimal("discount_amount"),
                                    itemsRs.getBigDecimal("line_total")
                            ));
                        }
                    }
                }

                return new BillRecord(
                        billId,
                        headerRs.getString("bill_no"),
                        billDate,
                        billTime,
                        headerRs.getString("customer_phone"),
                        headerRs.getString("customer_address"),
                        headerRs.getBigDecimal("total_discount"),
                        headerRs.getBigDecimal("total_price"),
                        headerRs.getBigDecimal("amount_paid"),
                        headerRs.getBigDecimal("balance_amount"),
                        items
                );
            }
        }
    }

    /**
     * Loads a short list of recent bill headers (newest first) for convenience
     * when the cashier opens Search without typing a Bill No.
     *
     * @param limit maximum number of recent bills to return (must be >= 1)
     * @return list of BillRecord headers (with empty item lists)
     * @throws SQLException if a database connection or query error occurs
     */
    public List<BillRecord> getRecentBills(int limit) throws SQLException {
        int safeLimit = Math.max(1, limit);
        String sql = "SELECT bill_id, bill_no, bill_date, bill_time, "
                + "customer_phone, customer_address, "
                + "total_discount, total_price, amount_paid, balance_amount "
                + "FROM bills "
                + "ORDER BY bill_date DESC, bill_time DESC, bill_id DESC "
                + "LIMIT ?";

        List<BillRecord> bills = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, safeLimit);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Date sqlDate = rs.getDate("bill_date");
                    Time sqlTime = rs.getTime("bill_time");
                    bills.add(new BillRecord(
                            rs.getInt("bill_id"),
                            rs.getString("bill_no"),
                            sqlDate != null ? sqlDate.toLocalDate() : null,
                            sqlTime != null ? sqlTime.toLocalTime() : null,
                            rs.getString("customer_phone"),
                            rs.getString("customer_address"),
                            rs.getBigDecimal("total_discount"),
                            rs.getBigDecimal("total_price"),
                            rs.getBigDecimal("amount_paid"),
                            rs.getBigDecimal("balance_amount"),
                            null
                    ));
                }
            }
        }

        return bills;
    }
}
public BillRecord saveBill(String customerPhone, String customerAddress,
                               BigDecimal amountPaid, List<CartItem> cartItems) throws SQLException {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Cannot save an empty bill.");
        }

        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalPrice = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            totalDiscount = totalDiscount.add(item.getDiscount());
            totalPrice = totalPrice.add(item.getFinalPrice());
        }

        if (amountPaid == null || amountPaid.compareTo(totalPrice) < 0) {
            throw new IllegalArgumentException("Amount paid cannot be less than total price.");
        }

        BigDecimal balanceAmount = amountPaid.subtract(totalPrice);
        LocalDate billDate = LocalDate.now();
        LocalTime billTime = LocalTime.now().withNano(0);

        String cleanPhone = (customerPhone != null && !customerPhone.trim().isEmpty())
                ? customerPhone.trim() : null;
        String cleanAddress = (customerAddress != null && !customerAddress.trim().isEmpty())
                ? customerAddress.trim() : null;

        String insertBillSql = "INSERT INTO bills "
                + "(bill_no, bill_date, bill_time, customer_phone, customer_address, "
                + "total_discount, total_price, amount_paid, balance_amount) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateBillNoSql = "UPDATE bills SET bill_no = ? WHERE bill_id = ?";
        String insertItemSql = "INSERT INTO bill_items "
                + "(bill_id, item_name, item_qty, unit_price, discount_amount, line_total) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String deductStockSql = "UPDATE items SET stock_qty = GREATEST(stock_qty - ?, 0) WHERE item_name = ?";

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int billId;
                String tempBillNo = "TMP-" + System.nanoTime();

                try (PreparedStatement pst = con.prepareStatement(insertBillSql, Statement.RETURN_GENERATED_KEYS)) {
                    pst.setString(1, tempBillNo);
                    pst.setDate(2, Date.valueOf(billDate));
                    pst.setTime(3, Time.valueOf(billTime));
                    if (cleanPhone != null) {
                        pst.setString(4, cleanPhone);
                    } else {
                        pst.setNull(4, Types.VARCHAR);
                    }
                    if (cleanAddress != null) {
                        pst.setString(5, cleanAddress);
                    } else {
                        pst.setNull(5, Types.VARCHAR);
                    }
                    pst.setBigDecimal(6, totalDiscount);
                    pst.setBigDecimal(7, totalPrice);
                    pst.setBigDecimal(8, amountPaid);
                    pst.setBigDecimal(9, balanceAmount);
                    pst.executeUpdate();

                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to get generated bill_id.");
                        }
                        billId = keys.getInt(1);
                    }
                }

                String billNo = String.format("BILL-%04d", billId);
                try (PreparedStatement pst = con.prepareStatement(updateBillNoSql)) {
                    pst.setString(1, billNo);
                    pst.setInt(2, billId);
                    pst.executeUpdate();
                }

                List<BillItemRecord> savedItems = new ArrayList<>();
                try (PreparedStatement itemPst = con.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS);
                     PreparedStatement stockPst = con.prepareStatement(deductStockSql)) {

                    for (CartItem item : cartItems) {
                        itemPst.setInt(1, billId);
                        itemPst.setString(2, item.getItemName());
                        itemPst.setBigDecimal(3, item.getQty());
                        itemPst.setBigDecimal(4, item.getUnitPrice());
                        itemPst.setBigDecimal(5, item.getDiscount());
                        itemPst.setBigDecimal(6, item.getFinalPrice());
                        itemPst.executeUpdate();

                        int billItemId = 0;
                        try (ResultSet itemKeys = itemPst.getGeneratedKeys()) {
                            if (itemKeys.next()) {
                                billItemId = itemKeys.getInt(1);
                            }
                        }

                        savedItems.add(new BillItemRecord(
                                billItemId,
                                billId,
                                item.getItemName(),
                                item.getQty(),
                                item.getUnitPrice(),
                                item.getDiscount(),
                                item.getFinalPrice()
                        ));

                        // Deducts stock for DB items; safely affects 0 rows for custom items
                        stockPst.setBigDecimal(1, item.getQty());
                        stockPst.setString(2, item.getItemName());
                        stockPst.executeUpdate();
                    }
                }

                con.commit();
                return new BillRecord(
                        billId, billNo, billDate, billTime,
                        cleanPhone, cleanAddress,
                        totalDiscount, totalPrice, amountPaid, balanceAmount,
                        savedItems
                );

            } catch (SQLException ex) {
                try {
                    con.rollback();
                } catch (SQLException rbEx) {
                    ex.addSuppressed(rbEx);
                }
                throw ex;
            }
        }
    }