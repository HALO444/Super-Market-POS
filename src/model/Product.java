package model;

import java.math.BigDecimal;

public class Product {

    private int itemId;
    private String barcode;
    private String itemName;
    private String unitType; // UNIT, G, ML
    private int baseQty;
    private BigDecimal unitPrice;
    private BigDecimal costPrice;
    private BigDecimal discountPercent;
    private BigDecimal stockQty;
    private String status; // ACTIVE, INACTIVE

    public Product() {
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getUnitType() {
        return unitType;
    }

    public void setUnitType(String unitType) {
        this.unitType = unitType;
    }

    public int getBaseQty() {
        return baseQty;
    }

    public void setBaseQty(int baseQty) {
        this.baseQty = baseQty;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice;
    }

    public BigDecimal getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(BigDecimal discountPercent) {
        this.discountPercent = discountPercent;
    }

    public BigDecimal getStockQty() {
        return stockQty;
    }

    public void setStockQty(BigDecimal stockQty) {
        this.stockQty = stockQty;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(status);
    }

    public String getDisplayPriceUnit() {
        if ("UNIT".equalsIgnoreCase(unitType)) {
            return "Rs. " + unitPrice + " / UNIT";
        }
        return "Rs. " + unitPrice + " / " + baseQty + unitType;
    }

    @Override
    public String toString() {
        return itemName + " (" + getDisplayPriceUnit() + " | Stock: " + stockQty + " " + unitType + ")";
    }
}