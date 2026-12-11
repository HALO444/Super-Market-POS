package com.supermarket.inventory;

public class Item {
    private int itemId;
    private String barcode;
    private String itemName;
    private String unitType;
    private int baseQty;
    private double unitPrice;
    private double costPrice;
    private double discountPercent;
    private double stockQty;
    private String status;

    public Item(String barcode, String itemName, String unitType, int baseQty, double unitPrice, double costPrice, double discountPercent, double stockQty) {
        this.barcode = barcode;
        this.itemName = itemName;
        this.unitType = unitType;
        this.baseQty = baseQty;
        this.unitPrice = unitPrice;
        this.costPrice = costPrice;
        this.discountPercent = discountPercent;
        this.stockQty = stockQty;
        this.status = "ACTIVE";
    }

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getUnitType() { return unitType; }
    public void setUnitType(String unitType) { this.unitType = unitType; }
    public int getBaseQty() { return baseQty; }
    public void setBaseQty(int baseQty) { this.baseQty = baseQty; }
    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
    public double getCostPrice() { return costPrice; }
    public void setCostPrice(double costPrice) { this.costPrice = costPrice; }
    public double getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(double discountPercent) { this.discountPercent = discountPercent; }
    public double getStockQty() { return stockQty; }
    public void setStockQty(double stockQty) { this.stockQty = stockQty; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isLowStock() {
        return stockQty < 10;
    }
}