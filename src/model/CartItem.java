package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CartItem {

    private Integer itemId; // null for CUSTOM items
    private String sourceType; // PRODUCT or CUSTOM
    private String itemName;
    private String unitType; // UNIT, G, ML
    private int baseQty;
    private BigDecimal unitPrice;
    private BigDecimal quantity;
    private BigDecimal availableStock; // null for CUSTOM
    private String discountType; // NONE, PERCENT, FIXED
    private BigDecimal discountValue;

    public CartItem(Product product, BigDecimal quantity) {
        this.itemId = product.getItemId();
        this.sourceType = "PRODUCT";
        this.itemName = product.getItemName();
        this.unitType = product.getUnitType();
        this.baseQty = product.getBaseQty();
        this.unitPrice = product.getUnitPrice();
        this.quantity = quantity;
        this.availableStock = product.getStockQty();

        BigDecimal defaultPct = product.getDiscountPercent() != null
                ? product.getDiscountPercent()
                : BigDecimal.ZERO;
        if (defaultPct.compareTo(BigDecimal.ZERO) > 0) {
            this.discountType = "PERCENT";
            this.discountValue = defaultPct;
        } else {
            this.discountType = "NONE";
            this.discountValue = BigDecimal.ZERO;
        }
    }

    public CartItem(String itemName, String unitType, int baseQty, BigDecimal unitPrice,
                    BigDecimal quantity, String discountType, BigDecimal discountValue) {
        this.itemId = null;
        this.sourceType = "CUSTOM";
        this.itemName = itemName;
        this.unitType = unitType;
        this.baseQty = baseQty;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.availableStock = null;
        this.discountType = discountType == null ? "NONE" : discountType;
        this.discountValue = discountValue == null ? BigDecimal.ZERO : discountValue;
    }

    public BigDecimal getLineGross() {
        return quantity.multiply(unitPrice)
                .divide(BigDecimal.valueOf(baseQty), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getLineDiscountAmount() {
        BigDecimal gross = getLineGross();
        if ("PERCENT".equalsIgnoreCase(discountType)) {
            return gross.multiply(discountValue)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else if ("FIXED".equalsIgnoreCase(discountType)) {
            BigDecimal amt = discountValue.setScale(2, RoundingMode.HALF_UP);
            return amt.compareTo(gross) > 0 ? gross : amt;
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getLineTotal() {
        return getLineGross().subtract(getLineDiscountAmount()).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isCustom() {
        return "CUSTOM".equalsIgnoreCase(sourceType) || itemId == null;
    }

    public Integer getItemId() {
        return itemId;
    }

    public String getSourceType() {
        return sourceType;
    }

    public String getItemName() {
        return itemName;
    }

    public String getUnitType() {
        return unitType;
    }

    public int getBaseQty() {
        return baseQty;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getAvailableStock() {
        return availableStock;
    }

    public String getDiscountType() {
        return discountType;
    }

    public void setDiscountType(String discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }
}
