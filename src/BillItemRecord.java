import java.math.BigDecimal;

/**
 * Data Transfer Object representing a single line item from the `bill_items` table.
 */
public class BillItemRecord {

    private final int billItemId;
    private final int billId;
    private final String itemName;
    private final BigDecimal itemQty;
    private final BigDecimal unitPrice;
    private final BigDecimal discountAmount;
    private final BigDecimal lineTotal;

    public BillItemRecord(int billItemId, int billId, String itemName,
                          BigDecimal itemQty, BigDecimal unitPrice,
                          BigDecimal discountAmount, BigDecimal lineTotal) {
        this.billItemId = billItemId;
        this.billId = billId;
        this.itemName = itemName;
        this.itemQty = itemQty != null ? itemQty : BigDecimal.ZERO;
        this.unitPrice = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        this.discountAmount = discountAmount != null ? discountAmount : BigDecimal.ZERO;
        this.lineTotal = lineTotal != null ? lineTotal : BigDecimal.ZERO;
    }

    public int getBillItemId() {
        return billItemId;
    }

    public int getBillId() {
        return billId;
    }

    public String getItemName() {
        return itemName;
    }

    public BigDecimal getItemQty() {
        return itemQty;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
