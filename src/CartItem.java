import java.math.BigDecimal;
import java.math.RoundingMode;

public class CartItem {
    private final String itemName;
    private final String unitType;   
    private final BigDecimal unitPrice;
    private final BigDecimal baseQty;  
    private BigDecimal qty;
    private BigDecimal discount;      

    public CartItem(String itemName, String unitType, BigDecimal unitPrice,
                    BigDecimal qty, BigDecimal discount) {
        this.itemName = itemName;
        this.unitType = unitType;
        this.unitPrice = unitPrice;
        this.baseQty = (unitType.equalsIgnoreCase("G") || unitType.equalsIgnoreCase("ML"))
                ? new BigDecimal("100")
                : BigDecimal.ONE;
        this.qty = qty;
        this.discount = discount;
    }

    public BigDecimal getGrossPrice() {
        return unitPrice.multiply(qty).divide(baseQty, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getFinalPrice() {
        BigDecimal net = getGrossPrice().subtract(discount);
        return net.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : net;
    }

    public void addQuantity(BigDecimal extraQty, BigDecimal extraDiscount) {
        this.qty = this.qty.add(extraQty);
        this.discount = this.discount.add(extraDiscount);
    }

    public String getItemName() { 
        return itemName;
    }
    public String getUnitType() {
        return unitType;
    }
    public BigDecimal getQty() {
        return qty;
    }
    public BigDecimal getDiscount() { 
        return discount;
    }
}