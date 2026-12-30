import java.math.BigDecimal;
import java.time.LocalDate;

// One received batch of an item (data only)
public class ItemBatch {
    private final int itemId;
    private final int supplierId;
    private final BigDecimal quantity;
    private final LocalDate expiryDate;

    public ItemBatch(int itemId, int supplierId, BigDecimal quantity, LocalDate expiryDate) {
        this.itemId = itemId;
        this.supplierId = supplierId;
        this.quantity = quantity;
        this.expiryDate = expiryDate;
    }

    public int getItemId() { return itemId; }
    public int getSupplierId() { return supplierId; }
    public BigDecimal getQuantity() { return quantity; }
    public LocalDate getExpiryDate() { return expiryDate; }
}
