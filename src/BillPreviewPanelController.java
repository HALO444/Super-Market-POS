import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

public class BillPreviewPanelController {

    // Table column indexes: 0 = Item, 1 = Qty, 2 = Price, 3 = Discount, 4 = Total
    public static final int COL_ITEM = 0;
    public static final int COL_QTY = 1;
    public static final int COL_PRICE = 2;
    public static final int COL_DISCOUNT = 3;
    public static final int COL_TOTAL = 4;

    // Model class representing one item inside both the cart list and the preview table
    public static class BillItem {
        private String itemName;
        private double quantity;
        private String unitType;
        private double unitPrice;
        private double discountPercent;

        public BillItem(String itemName, double quantity, String unitType, double unitPrice, double discountPercent) {
            this.itemName = itemName;
            this.quantity = quantity;
            this.unitType = (unitType == null) ? "" : unitType.trim();
            this.unitPrice = unitPrice;
            this.discountPercent = discountPercent;
        }

        public BillItem copy() {
            return new BillItem(itemName, quantity, unitType, unitPrice, discountPercent);
        }

        public String getItemName() {
            return itemName;
        }

        public void setItemName(String itemName) {
            this.itemName = itemName;
        }

        public double getQuantity() {
            return quantity;
        }

        public void setQuantity(double quantity) {
            this.quantity = quantity;
        }

        public String getUnitType() {
            return unitType;
        }

        public void setUnitType(String unitType) {
            this.unitType = (unitType == null) ? "" : unitType.trim();
        }

        public double getUnitPrice() {
            return unitPrice;
        }

        public void setUnitPrice(double unitPrice) {
            this.unitPrice = unitPrice;
        }

        public double getDiscountPercent() {
            return discountPercent;
        }

        public void setDiscountPercent(double discountPercent) {
            this.discountPercent = discountPercent;
        }

        public double getGrossAmount() {
            return Math.max(0.0, quantity * unitPrice);
        }

        public double getSafeDiscountPercent() {
            return Math.max(0.0, Math.min(100.0, discountPercent));
        }

        public double getDiscountAmount() {
            return getGrossAmount() * (getSafeDiscountPercent() / 100.0);
        }

        public double getNetTotal() {
            return Math.max(0.0, getGrossAmount() - getDiscountAmount());
        }
    }

    private final JPanel previewContainer;
    private final JTable billPreviewTable;
    private final DefaultTableModel tableModel;

    // Main cart list kept in sync with the Bill Preview table
    private final List<BillItem> cartItems = new ArrayList<>();

    // Extra bill-level discount applied via the "Add Discount" button
    private double extraBillDiscountValue = 0.0;
    private boolean extraBillDiscountIsPercent = true;

    // Overall bill totals calculated from cartItems + extraBillDiscount
    private double grossTotal = 0.0;
    private double totalDiscount = 0.0;
    private double subtotal = 0.0;

    public BillPreviewPanelController() {
        String[] columnNames = {"Item", "Qty", "Price", "Discount", "Total"};

        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        billPreviewTable = new JTable(tableModel);
        billPreviewTable.setRowHeight(28);
        billPreviewTable.setFont(new Font("Liberation Sans", Font.PLAIN, 15));
        billPreviewTable.getTableHeader().setFont(new Font("Liberation Sans", Font.BOLD, 15));
        billPreviewTable.setFillsViewportHeight(true);
        billPreviewTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        JScrollPane scrollPane = new JScrollPane(billPreviewTable);
        previewContainer = new JPanel(new BorderLayout());
        previewContainer.setBackground(Color.WHITE);
        previewContainer.add(scrollPane, BorderLayout.CENTER);
    }

    public JPanel getPreviewContainer() {
        return previewContainer;
    }

    public JTable getBillPreviewTable() {
        return billPreviewTable;
    }

    public boolean isCartEmpty() {
        return cartItems.isEmpty();
    }

    public List<BillItem> getCartItemsCopy() {
        List<BillItem> copyList = new ArrayList<>();
        for (BillItem item : cartItems) {
            copyList.add(item.copy());
        }
        return copyList;
    }

    public BillItem getItemAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= cartItems.size()) {
            return null;
        }
        return cartItems.get(rowIndex);
    }

    public void addItemToCart(String itemName, double quantity, double unitPrice, double discountPercent) {
        addItemToCart(itemName, quantity, "", unitPrice, discountPercent);
    }

    public void addItemToCart(String itemName, double quantity, String unitType, double unitPrice, double discountPercent) {
        if (itemName == null || itemName.trim().isEmpty() || quantity <= 0.0) {
            return;
        }

        String cleanName = itemName.trim();
        String cleanUnit = (unitType == null) ? "" : unitType.trim();

        if (cleanUnit.isEmpty()) {
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("^(.*?)\\s*[\\(\\-]\\s*(kg|g|mg|l|ml|pcs|pkt|box|btl)\\s*\\)?$", java.util.regex.Pattern.CASE_INSENSITIVE)
                    .matcher(cleanName);
            if (matcher.matches()) {
                cleanName = matcher.group(1).trim();
                cleanUnit = matcher.group(2).trim();
            }
        }

        double safePrice = Math.max(0.0, unitPrice);
        double safePercent = Math.max(0.0, Math.min(100.0, discountPercent));

        int existingIndex = findItemIndex(cleanName);
        if (existingIndex != -1) {
            BillItem existingItem = cartItems.get(existingIndex);
            existingItem.setQuantity(existingItem.getQuantity() + quantity);
            if (!cleanUnit.isEmpty()) {
                existingItem.setUnitType(cleanUnit);
            }
            existingItem.setUnitPrice(safePrice);
            existingItem.setDiscountPercent(safePercent);
        } else {
            cartItems.add(new BillItem(cleanName, quantity, cleanUnit, safePrice, safePercent));
        }

        refreshTableAndTotals();
    }

    public void updateItemFromEditor(int rowIndex, double newQuantity, double newDiscountPercent) {
        if (rowIndex < 0 || rowIndex >= cartItems.size()) {
            return;
        }

        if (newQuantity <= 0.0) {
            cartItems.remove(rowIndex);
        } else {
            BillItem item = cartItems.get(rowIndex);
            item.setQuantity(newQuantity);
            item.setDiscountPercent(Math.max(0.0, Math.min(100.0, newDiscountPercent)));
        }

        refreshTableAndTotals();
    }

    public void removeItemAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= cartItems.size()) {
            return;
        }
        cartItems.remove(rowIndex);
        refreshTableAndTotals();
    }

    public void removeItemsAtRows(int[] rowIndexes) {
        if (rowIndexes == null || rowIndexes.length == 0) {
            return;
        }

        int[] sorted = Arrays.copyOf(rowIndexes, rowIndexes.length);
        Arrays.sort(sorted);

        for (int i = sorted.length - 1; i >= 0; i--) {
            int idx = sorted[i];
            if (idx >= 0 && idx < cartItems.size()) {
                cartItems.remove(idx);
            }
        }

        refreshTableAndTotals();
    }

    // Set overall bill-level discount (% or fixed Rs.)
    public void setExtraBillDiscount(double value, boolean isPercent) {
        this.extraBillDiscountValue = Math.max(0.0, value);
        this.extraBillDiscountIsPercent = isPercent;
        refreshTableAndTotals();
    }

    public double getExtraBillDiscountValue() {
        return extraBillDiscountValue;
    }

    public boolean isExtraBillDiscountPercent() {
        return extraBillDiscountIsPercent;
    }

    // Restore a previously held bill back into the active cart
    public void restoreBillState(List<BillItem> savedItems, double savedExtraDiscount, boolean savedIsPercent) {
        cartItems.clear();
        if (savedItems != null) {
            for (BillItem item : savedItems) {
                cartItems.add(item.copy());
            }
        }
        this.extraBillDiscountValue = Math.max(0.0, savedExtraDiscount);
        this.extraBillDiscountIsPercent = savedIsPercent;
        refreshTableAndTotals();
    }

    public void clearCart() {
        cartItems.clear();
        extraBillDiscountValue = 0.0;
        extraBillDiscountIsPercent = true;
        refreshTableAndTotals();
    }

    // Sync the JTable rows with cartItems and recalculate Gross Total, Discount, and Subtotal
    public void refreshTableAndTotals() {
        tableModel.setRowCount(0);

        double sumGross = 0.0;
        double sumItemDiscounts = 0.0;

        for (BillItem item : cartItems) {
            sumGross += item.getGrossAmount();
            sumItemDiscounts += item.getDiscountAmount();

            String qtyDisplay = formatNumber(item.getQuantity());
            if (!item.getUnitType().isEmpty()) {
                qtyDisplay = qtyDisplay + " " + item.getUnitType();
            }

            String discountDisplay = formatNumber(item.getSafeDiscountPercent()) + "%";

            Object[] rowData = {
                item.getItemName(),
                qtyDisplay,
                formatNumber(item.getUnitPrice()),
                discountDisplay,
                formatNumber(item.getNetTotal())
            };
            tableModel.addRow(rowData);
        }

        double netAfterItemDiscounts = Math.max(0.0, sumGross - sumItemDiscounts);
        double extraDiscountAmount = 0.0;
        if (netAfterItemDiscounts > 0.0 && extraBillDiscountValue > 0.0) {
            if (extraBillDiscountIsPercent) {
                double safePct = Math.min(100.0, extraBillDiscountValue);
                extraDiscountAmount = netAfterItemDiscounts * (safePct / 100.0);
            } else {
                extraDiscountAmount = Math.min(netAfterItemDiscounts, extraBillDiscountValue);
            }
        }

        grossTotal = sumGross;
        totalDiscount = sumItemDiscounts + extraDiscountAmount;
        subtotal = Math.max(0.0, grossTotal - totalDiscount);
    }

    private int findItemIndex(String itemName) {
        for (int i = 0; i < cartItems.size(); i++) {
            if (cartItems.get(i).getItemName().equalsIgnoreCase(itemName)) {
                return i;
            }
        }
        return -1;
    }

    private String formatNumber(double number) {
        if (Math.abs(number - Math.round(number)) < 0.0001) {
            return String.valueOf(Math.round(number));
        }
        return String.format("%.2f", number);
    }

    public double getGrossTotal() {
        return grossTotal;
    }

    public double getTotalDiscount() {
        return totalDiscount;
    }

    public double getSubtotal() {
        return subtotal;
    }
}