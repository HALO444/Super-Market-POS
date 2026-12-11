package service;

import dao.SaleDAO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;
import model.CartItem;
import model.Payment;
import model.Sale;
import util.DBConnection;

public class POSService {

    public static class CompletedSaleResult {
        private final Sale sale;
        private final List<CartItem> items;
        private final Payment payment;
        private final BigDecimal tenderedAmount;
        private final BigDecimal changeAmount;

        public CompletedSaleResult(Sale sale, List<CartItem> items, Payment payment,
                                   BigDecimal tenderedAmount, BigDecimal changeAmount) {
            this.sale = sale;
            this.items = items;
            this.payment = payment;
            this.tenderedAmount = tenderedAmount;
            this.changeAmount = changeAmount;
        }

        public Sale getSale() {
            return sale;
        }

        public List<CartItem> getItems() {
            return items;
        }

        public Payment getPayment() {
            return payment;
        }

        public BigDecimal getTenderedAmount() {
            return tenderedAmount;
        }

        public BigDecimal getChangeAmount() {
            return changeAmount;
        }
    }

    private final SaleDAO saleDAO = new SaleDAO();

    public CompletedSaleResult completeSale(Integer existingHeldSaleId, int cashierId,
                                            String cashierUsername, CartService cart,
                                            String paymentMethod, BigDecimal tenderedAmount,
                                            String referenceNo) throws SQLException {
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("Cannot complete an empty cart.");
        }

        BigDecimal grandTotal = cart.getGrandTotal();
        if (tenderedAmount == null || tenderedAmount.compareTo(grandTotal) < 0) {
            throw new IllegalArgumentException("Paid amount (Rs. " + tenderedAmount
                    + ") cannot be less than Grand Total (Rs. " + grandTotal + ").");
        }

        BigDecimal changeAmount = tenderedAmount.subtract(grandTotal).setScale(2, RoundingMode.HALF_UP);
        List<CartItem> cartItems = List.copyOf(cart.getItems());

        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            // 1. Lock and validate stock for every PRODUCT line (CUSTOM items never deduct stock)
            String lockItemSql = "SELECT item_name, stock_qty, status FROM items WHERE item_id = ? FOR UPDATE";
            String deductStockSql = "UPDATE items SET stock_qty = stock_qty - ? WHERE item_id = ? AND stock_qty >= ?";

            for (CartItem item : cartItems) {
                if (item.isCustom()) {
                    continue;
                }
                try (PreparedStatement psLock = con.prepareStatement(lockItemSql)) {
                    psLock.setInt(1, item.getItemId());
                    try (ResultSet rs = psLock.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Product not found in inventory: " + item.getItemName());
                        }
                        String status = rs.getString("status");
                        BigDecimal currentStock = rs.getBigDecimal("stock_qty");
                        if (!"ACTIVE".equalsIgnoreCase(status)) {
                            throw new SQLException("Product is INACTIVE: " + rs.getString("item_name"));
                        }
                        if (currentStock.compareTo(item.getQuantity()) < 0) {
                            throw new SQLException("Insufficient stock for " + rs.getString("item_name")
                                    + ". Available: " + currentStock + ", Requested: " + item.getQuantity());
                        }
                    }
                }

                try (PreparedStatement psDeduct = con.prepareStatement(deductStockSql)) {
                    psDeduct.setBigDecimal(1, item.getQuantity());
                    psDeduct.setInt(2, item.getItemId());
                    psDeduct.setBigDecimal(3, item.getQuantity());
                    int updated = psDeduct.executeUpdate();
                    if (updated == 0) {
                        throw new SQLException("Stock deduction failed for: " + item.getItemName());
                    }
                }
            }

            // 2. Create or finalize pos_sales row (prevent duplicate completion)
            String receiptNo = SaleDAO.generateReceiptNo("INV");
            int saleId;
            if (existingHeldSaleId != null) {
                String lockSaleSql = "SELECT sale_status, stock_deducted FROM pos_sales WHERE sale_id = ? FOR UPDATE";
                try (PreparedStatement psLockSale = con.prepareStatement(lockSaleSql)) {
                    psLockSale.setInt(1, existingHeldSaleId);
                    try (ResultSet rsSale = psLockSale.executeQuery()) {
                        if (!rsSale.next()) {
                            throw new SQLException("Held sale not found.");
                        }
                        if ("COMPLETED".equalsIgnoreCase(rsSale.getString("sale_status"))
                                || rsSale.getBoolean("stock_deducted")) {
                            throw new SQLException("This sale has already been completed.");
                        }
                    }
                }

                String updateSaleSql = "UPDATE pos_sales SET receipt_no = ?, cashier_id = ?, sale_date = NOW(), "
                        + "sale_status = 'COMPLETED', subtotal = ?, item_discount_total = ?, "
                        + "bill_discount_type = ?, bill_discount_value = ?, bill_discount_amount = ?, "
                        + "grand_total = ?, stock_deducted = 1, completed_at = NOW() "
                        + "WHERE sale_id = ?";
                try (PreparedStatement psUp = con.prepareStatement(updateSaleSql)) {
                    psUp.setString(1, receiptNo);
                    psUp.setInt(2, cashierId);
                    psUp.setBigDecimal(3, cart.getSubtotal());
                    psUp.setBigDecimal(4, cart.getItemDiscountTotal());
                    psUp.setString(5, cart.getBillDiscountType());
                    psUp.setBigDecimal(6, cart.getBillDiscountValue());
                    psUp.setBigDecimal(7, cart.getBillDiscountAmount());
                    psUp.setBigDecimal(8, grandTotal);
                    psUp.setInt(9, existingHeldSaleId);
                    psUp.executeUpdate();
                }
                saleId = existingHeldSaleId;

                try (PreparedStatement psDel = con.prepareStatement("DELETE FROM pos_sale_items WHERE sale_id = ?")) {
                    psDel.setInt(1, saleId);
                    psDel.executeUpdate();
                }
            } else {
                String insertSaleSql = "INSERT INTO pos_sales "
                        + "(receipt_no, cashier_id, sale_status, subtotal, item_discount_total, "
                        + "bill_discount_type, bill_discount_value, bill_discount_amount, grand_total, "
                        + "stock_deducted, completed_at) "
                        + "VALUES (?, ?, 'COMPLETED', ?, ?, ?, ?, ?, ?, 1, NOW())";
                try (PreparedStatement psIns = con.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                    psIns.setString(1, receiptNo);
                    psIns.setInt(2, cashierId);
                    psIns.setBigDecimal(3, cart.getSubtotal());
                    psIns.setBigDecimal(4, cart.getItemDiscountTotal());
                    psIns.setString(5, cart.getBillDiscountType());
                    psIns.setBigDecimal(6, cart.getBillDiscountValue());
                    psIns.setBigDecimal(7, cart.getBillDiscountAmount());
                    psIns.setBigDecimal(8, grandTotal);
                    psIns.executeUpdate();

                    try (ResultSet keys = psIns.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to create sale record.");
                        }
                        saleId = keys.getInt(1);
                    }
                }
            }

            // 3. Insert sale item snapshots
            saleDAO.insertSaleItems(con, saleId, cartItems);

            // 4. Insert payment record (settled amount = grandTotal)
            String paySql = "INSERT INTO pos_payments (sale_id, payment_method, amount, reference_no) VALUES (?, ?, ?, ?)";
            try (PreparedStatement psPay = con.prepareStatement(paySql)) {
                psPay.setInt(1, saleId);
                psPay.setString(2, paymentMethod);
                psPay.setBigDecimal(3, grandTotal);
                if (referenceNo == null || referenceNo.trim().isEmpty()) {
                    psPay.setNull(4, Types.VARCHAR);
                } else {
                    psPay.setString(4, referenceNo.trim());
                }
                psPay.executeUpdate();
            }

            con.commit();

            Sale completedSale = new Sale();
            completedSale.setSaleId(saleId);
            completedSale.setReceiptNo(receiptNo);
            completedSale.setCashierId(cashierId);
            completedSale.setCashierUsername(cashierUsername);
            completedSale.setSaleStatus("COMPLETED");
            completedSale.setSubtotal(cart.getSubtotal());
            completedSale.setItemDiscountTotal(cart.getItemDiscountTotal());
            completedSale.setBillDiscountType(cart.getBillDiscountType());
            completedSale.setBillDiscountValue(cart.getBillDiscountValue());
            completedSale.setBillDiscountAmount(cart.getBillDiscountAmount());
            completedSale.setGrandTotal(grandTotal);
            completedSale.setStockDeducted(true);

            Payment payment = new Payment(paymentMethod, grandTotal, referenceNo);
            payment.setSaleId(saleId);

            return new CompletedSaleResult(completedSale, cartItems, payment, tenderedAmount, changeAmount);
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
}