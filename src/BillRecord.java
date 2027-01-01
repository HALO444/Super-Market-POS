import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data Transfer Object representing a saved bill header from the `bills` table
 * along with its line items from the `bill_items` table.
 */
public class BillRecord {

    private final int billId;
    private final String billNo;
    private final LocalDate billDate;
    private final LocalTime billTime;
    private final String customerPhone;
    private final String customerAddress;
    private final BigDecimal totalDiscount;
    private final BigDecimal totalPrice;
    private final BigDecimal amountPaid;
    private final BigDecimal balanceAmount;
    private final List<BillItemRecord> items;

    public BillRecord(int billId, String billNo, LocalDate billDate, LocalTime billTime,
                      String customerPhone, String customerAddress,
                      BigDecimal totalDiscount, BigDecimal totalPrice,
                      BigDecimal amountPaid, BigDecimal balanceAmount,
                      List<BillItemRecord> items) {
        this.billId = billId;
        this.billNo = billNo;
        this.billDate = billDate;
        this.billTime = billTime;
        this.customerPhone = customerPhone;
        this.customerAddress = customerAddress;
        this.totalDiscount = totalDiscount != null ? totalDiscount : BigDecimal.ZERO;
        this.totalPrice = totalPrice != null ? totalPrice : BigDecimal.ZERO;
        this.amountPaid = amountPaid != null ? amountPaid : BigDecimal.ZERO;
        this.balanceAmount = balanceAmount != null ? balanceAmount : BigDecimal.ZERO;
        this.items = items != null
                ? Collections.unmodifiableList(new ArrayList<>(items))
                : Collections.emptyList();
    }

    public int getBillId() {
        return billId;
    }

    public String getBillNo() {
        return billNo;
    }

    public LocalDate getBillDate() {
        return billDate;
    }

    public LocalTime getBillTime() {
        return billTime;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public String getCustomerAddress() {
        return customerAddress;
    }

    public BigDecimal getTotalDiscount() {
        return totalDiscount;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public BigDecimal getBalanceAmount() {
        return balanceAmount;
    }

    public List<BillItemRecord> getItems() {
        return items;
    }
}
