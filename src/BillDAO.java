import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Data Access Object for retrieving and saving bills and their line items.
 * Uses the project's existing DBConnection class.
 */
public class BillDAO {

    private static final int MAX_BILL_NO_RETRIES = 5;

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

    /**
     * Saves a bill, its line items, and deducts raw stock quantities in ONE transaction
     * using row locks. Retries automatically if a generated bill_no collides.
     *
     * Custom items (itemId == null) are saved to bill_items but do not affect items.stock_qty.
     * Does not modify item_batches.
     */
    public BillRecord saveBill(List<CartItem> cartItems,
                               String customerPhone,
                               String customerAddress,
                               BigDecimal totalDiscount,
                               BigDecimal totalPrice,
                               BigDecimal amountPaid,
                               BigDecimal balanceAmount) throws SQLException {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new SQLException("Cart is empty.");
        }

        // Sum required raw quantities per item_id (sorted to avoid lock-order deadlocks)
        Map<Integer, BigDecimal> requiredRawQtyByItemId = new TreeMap<>();
        for (CartItem item : cartItems) {
            if (item.getItemId() != null) {
                requiredRawQtyByItemId.merge(item.getItemId(), item.getQty(), BigDecimal::add);
            }
        }

        String lockItemSql = "SELECT item_name, stock_qty, status FROM items WHERE item_id = ? FOR UPDATE";
        String nextBillNoSql = "SELECT COALESCE(MAX(CAST(SUBSTRING(bill_no, 6) AS UNSIGNED)), 0) AS max_no "
                + "FROM bills WHERE bill_no LIKE 'BILL-%' AND SUBSTRING(bill_no, 6) REGEXP '^[0-9]+$' FOR UPDATE";
        String insertBillSql = "INSERT INTO bills "
                + "(bill_no, bill_date, bill_time, customer_phone, customer_address, "
                + "total_discount, total_price, amount_paid, balance_amount) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String insertItemSql = "INSERT INTO bill_items "
                + "(bill_id, item_name, item_qty, unit_price, discount_amount, line_total) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String updateStockSql = "UPDATE items SET stock_qty = stock_qty - ? "
                + "WHERE item_id = ? AND stock_qty >= ?";

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            for (int attempt = 1; attempt <= MAX_BILL_NO_RETRIES; attempt++) {
                try {
                    // 1. Lock and re-check stock summed per item_id
                    try (PreparedStatement lockPst = con.prepareStatement(lockItemSql)) {
                        for (Map.Entry<Integer, BigDecimal> entry : requiredRawQtyByItemId.entrySet()) {
                            int itemId = entry.getKey();
                            BigDecimal requiredQty = entry.getValue();

                            lockPst.setInt(1, itemId);
                            try (ResultSet rs = lockPst.executeQuery()) {
                                if (!rs.next()) {
                                    throw new SQLException("Item not found (ID: " + itemId + ").");
                                }
                                String itemName = rs.getString("item_name");
                                String status = rs.getString("status");
                                BigDecimal stockQty = rs.getBigDecimal("stock_qty");

                                if (status == null || !"ACTIVE".equalsIgnoreCase(status.trim())) {
                                    throw new SQLException("Item is no longer active: " + itemName);
                                }
                                if (stockQty == null || stockQty.compareTo(requiredQty) < 0) {
                                    String availableText = stockQty != null
                                            ? stockQty.stripTrailingZeros().toPlainString()
                                            : "0";
                                    String requiredText = requiredQty.stripTrailingZeros().toPlainString();
                                    throw new SQLException("Insufficient stock for " + itemName
                                            + ". Available: " + availableText + ", Required: " + requiredText);
                                }
                            }
                        }
                    }

                    // 2. Generate next bill_no (format BILL-0001)
                    long maxNo = 0;
                    try (PreparedStatement noPst = con.prepareStatement(nextBillNoSql);
                         ResultSet noRs = noPst.executeQuery()) {
                        if (noRs.next()) {
                            maxNo = noRs.getLong("max_no");
                        }
                    }
                    String billNo = String.format("BILL-%04d", maxNo + 1);
                    LocalDate billDate = LocalDate.now();
                    LocalTime billTime = LocalTime.now().withNano(0);

                    BigDecimal safeDiscount = totalDiscount.setScale(2, RoundingMode.HALF_UP);
                    BigDecimal safeTotal = totalPrice.setScale(2, RoundingMode.HALF_UP);
                    BigDecimal safePaid = amountPaid.setScale(2, RoundingMode.HALF_UP);
                    BigDecimal safeBalance = balanceAmount.setScale(2, RoundingMode.HALF_UP);

                    // 3. Insert bill header
                    int billId;
                    try (PreparedStatement billPst = con.prepareStatement(insertBillSql, Statement.RETURN_GENERATED_KEYS)) {
                        billPst.setString(1, billNo);
                        billPst.setDate(2, Date.valueOf(billDate));
                        billPst.setTime(3, Time.valueOf(billTime));

                        if (customerPhone == null || customerPhone.isEmpty()) {
                            billPst.setNull(4, Types.VARCHAR);
                        } else {
                            billPst.setString(4, customerPhone);
                        }
                        if (customerAddress == null || customerAddress.isEmpty()) {
                            billPst.setNull(5, Types.VARCHAR);
                        } else {
                            billPst.setString(5, customerAddress);
                        }

                        billPst.setBigDecimal(6, safeDiscount);
                        billPst.setBigDecimal(7, safeTotal);
                        billPst.setBigDecimal(8, safePaid);
                        billPst.setBigDecimal(9, safeBalance);
                        billPst.executeUpdate();

                        try (ResultSet keys = billPst.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("Failed to obtain generated bill_id.");
                            }
                            billId = keys.getInt(1);
                        }
                    }

                    // 4. Insert bill items (Option A: item_qty = qty / base_qty)
                    List<BillItemRecord> savedItems = new ArrayList<>();
                    try (PreparedStatement itemPst = con.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS)) {
                        for (CartItem item : cartItems) {
                            BigDecimal billItemQty = item.getQty()
                                    .divide(item.getBaseQty(), 2, RoundingMode.HALF_UP);
                            BigDecimal unitPrice = item.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
                            BigDecimal discountAmt = item.getDiscount().setScale(2, RoundingMode.HALF_UP);
                            BigDecimal lineTotal = item.getFinalPrice().setScale(2, RoundingMode.HALF_UP);

                            itemPst.setInt(1, billId);
                            itemPst.setString(2, item.getItemName());
                            itemPst.setBigDecimal(3, billItemQty);
                            itemPst.setBigDecimal(4, unitPrice);
                            itemPst.setBigDecimal(5, discountAmt);
                            itemPst.setBigDecimal(6, lineTotal);
                            itemPst.executeUpdate();

                            int billItemId = 0;
                            try (ResultSet keys = itemPst.getGeneratedKeys()) {
                                if (keys.next()) {
                                    billItemId = keys.getInt(1);
                                }
                            }

                            savedItems.add(new BillItemRecord(
                                    billItemId,
                                    billId,
                                    item.getItemName(),
                                    billItemQty,
                                    unitPrice,
                                    discountAmt,
                                    lineTotal
                            ));
                        }
                    }

                    // 5. Reduce items.stock_qty by raw qty (DB items only)
                    try (PreparedStatement stockPst = con.prepareStatement(updateStockSql)) {
                        for (Map.Entry<Integer, BigDecimal> entry : requiredRawQtyByItemId.entrySet()) {
                            int itemId = entry.getKey();
                            BigDecimal rawQty = entry.getValue();

                            stockPst.setBigDecimal(1, rawQty);
                            stockPst.setInt(2, itemId);
                            stockPst.setBigDecimal(3, rawQty);

                            if (stockPst.executeUpdate() != 1) {
                                throw new SQLException("Failed to update stock for item ID: " + itemId);
                            }
                        }
                    }

                    con.commit();
                    return new BillRecord(
                            billId,
                            billNo,
                            billDate,
                            billTime,
                            customerPhone,
                            customerAddress,
                            safeDiscount,
                            safeTotal,
                            safePaid,
                            safeBalance,
                            savedItems
                    );

                } catch (SQLException ex) {
                    try {
                        con.rollback();
                    } catch (SQLException rollbackEx) {
                        ex.addSuppressed(rollbackEx);
                    }

                    if (isDuplicateBillNoError(ex) && attempt < MAX_BILL_NO_RETRIES) {
                        continue;
                    }
                    throw ex;
                }
            }

            throw new SQLException("Could not generate a unique bill number after " + MAX_BILL_NO_RETRIES + " attempts.");
        }
    }

    private static boolean isDuplicateBillNoError(SQLException ex) {
        String sqlState = ex.getSQLState();
        int errorCode = ex.getErrorCode();
        String message = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
        return (errorCode == 1062 || "23000".equals(sqlState))
                && (message.contains("bill_no") || message.contains("uk_bills_bill_no"));
    }
}
