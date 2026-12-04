package model;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class Sale {

    private int saleId;
    private String receiptNo;
    private int cashierId;
    private String cashierUsername;
    private Timestamp saleDate;
    private String saleStatus; // HELD, COMPLETED, CANCELLED
    private BigDecimal subtotal;
    private BigDecimal itemDiscountTotal;
    private String billDiscountType;
    private BigDecimal billDiscountValue;
    private BigDecimal billDiscountAmount;
    private BigDecimal grandTotal;
    private boolean stockDeducted;

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public String getReceiptNo() {
        return receiptNo;
    }

    public void setReceiptNo(String receiptNo) {
        this.receiptNo = receiptNo;
    }

    public int getCashierId() {
        return cashierId;
    }

    public void setCashierId(int cashierId) {
        this.cashierId = cashierId;
    }

    public String getCashierUsername() {
        return cashierUsername;
    }

    public void setCashierUsername(String cashierUsername) {
        this.cashierUsername = cashierUsername;
    }

    public Timestamp getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(Timestamp saleDate) {
        this.saleDate = saleDate;
    }

    public String getSaleStatus() {
        return saleStatus;
    }

    public void setSaleStatus(String saleStatus) {
        this.saleStatus = saleStatus;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getItemDiscountTotal() {
        return itemDiscountTotal;
    }

    public void setItemDiscountTotal(BigDecimal itemDiscountTotal) {
        this.itemDiscountTotal = itemDiscountTotal;
    }

    public String getBillDiscountType() {
        return billDiscountType;
    }

    public void setBillDiscountType(String billDiscountType) {
        this.billDiscountType = billDiscountType;
    }

    public BigDecimal getBillDiscountValue() {
        return billDiscountValue;
    }

    public void setBillDiscountValue(BigDecimal billDiscountValue) {
        this.billDiscountValue = billDiscountValue;
    }

    public BigDecimal getBillDiscountAmount() {
        return billDiscountAmount;
    }

    public void setBillDiscountAmount(BigDecimal billDiscountAmount) {
        this.billDiscountAmount = billDiscountAmount;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public void setGrandTotal(BigDecimal grandTotal) {
        this.grandTotal = grandTotal;
    }

    public boolean isStockDeducted() {
        return stockDeducted;
    }

    public void setStockDeducted(boolean stockDeducted) {
        this.stockDeducted = stockDeducted;
    }

    @Override
    public String toString() {
        return receiptNo + " | Rs. " + grandTotal + " | " + saleDate + " (" + cashierUsername + ")";
    }
}