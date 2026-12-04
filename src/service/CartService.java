package service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import model.CartItem;
import model.Product;

public class CartService {

    private final List<CartItem> items = new ArrayList<>();
    private String billDiscountType = "NONE"; // NONE, PERCENT, FIXED
    private BigDecimal billDiscountValue = BigDecimal.ZERO;

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public void clear() {
        items.clear();
        billDiscountType = "NONE";
        billDiscountValue = BigDecimal.ZERO;
    }
    public void replaceCart(List<CartItem> newItems, String discType, BigDecimal discValue) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        this.billDiscountType = "NONE";
        this.billDiscountValue = BigDecimal.ZERO;
        if (discType != null && !"NONE".equalsIgnoreCase(discType) && discValue != null) {
            setBillDiscount(discType, discValue);
        }
    }

    public static BigDecimal parseQuantity(String rawInput, String unitType) {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            throw new IllegalArgumentException("Quantity cannot be empty.");
        }
        String text = rawInput.trim().toLowerCase();
        BigDecimal multiplier = BigDecimal.ONE;

        if ("G".equalsIgnoreCase(unitType) && text.endsWith("kg")) {
            text = text.substring(0, text.length() - 2).trim();
            multiplier = new BigDecimal("1000");
        } else if ("ML".equalsIgnoreCase(unitType) && text.endsWith("l") && !text.endsWith("ml")) {
            text = text.substring(0, text.length() - 1).trim();
            multiplier = new BigDecimal("1000");
        } else if ("G".equalsIgnoreCase(unitType) && text.endsWith("g")) {
            text = text.substring(0, text.length() - 1).trim();
        } else if ("ML".equalsIgnoreCase(unitType) && text.endsWith("ml")) {
            text = text.substring(0, text.length() - 2).trim();
        }

        BigDecimal qty;
        try {
            qty = new BigDecimal(text).multiply(multiplier);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid positive number for quantity.");
        }

        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if ("UNIT".equalsIgnoreCase(unitType) && qty.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("UNIT quantity must be a whole number.");
        }
        return qty.setScale(2, RoundingMode.HALF_UP);
    }

    public int addProduct(Product product, BigDecimal addQty) {
        if (product == null || !product.isActive()) {
            throw new IllegalArgumentException("Product is inactive or invalid.");
        }
        if (addQty == null || addQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }

        for (int i = 0; i < items.size(); i++) {
            CartItem existing = items.get(i);
            if (!existing.isCustom() && existing.getItemId().equals(product.getItemId())) {
                BigDecimal newQty = existing.getQuantity().add(addQty);
                if (newQty.compareTo(product.getStockQty()) > 0) {
                    throw new IllegalArgumentException(
                            "Insufficient stock for " + product.getItemName()
                            + ". Available: " + product.getStockQty() + " " + product.getUnitType());
                }
                existing.setQuantity(newQty);
                revalidateBillDiscount();
                return i;
            }
        }

        if (addQty.compareTo(product.getStockQty()) > 0) {
            throw new IllegalArgumentException(
                    "Insufficient stock for " + product.getItemName()
                    + ". Available: " + product.getStockQty() + " " + product.getUnitType());
        }
        items.add(new CartItem(product, addQty));
        revalidateBillDiscount();
        return items.size() - 1;
    }

    public void addCustomItem(CartItem customItem) {
        items.add(customItem);
        revalidateBillDiscount();
    }

    public void updateQuantity(int index, BigDecimal newQty) {
        CartItem item = items.get(index);
        if (newQty == null || newQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if ("UNIT".equalsIgnoreCase(item.getUnitType()) && newQty.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("UNIT quantity must be a whole number.");
        }
        if (!item.isCustom() && item.getAvailableStock() != null
                && newQty.compareTo(item.getAvailableStock()) > 0) {
            throw new IllegalArgumentException(
                    "Insufficient stock. Available: " + item.getAvailableStock() + " " + item.getUnitType());
        }
        item.setQuantity(newQty.setScale(2, RoundingMode.HALF_UP));
        revalidateBillDiscount();
    }

    public void updateItemDiscount(int index, String type, BigDecimal value) {
        CartItem item = items.get(index);
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Discount cannot be negative.");
        }
        if ("PERCENT".equalsIgnoreCase(type)) {
            if (value.compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("Percentage discount must be between 0 and 100.");
            }
            item.setDiscountType("PERCENT");
            item.setDiscountValue(value.setScale(2, RoundingMode.HALF_UP));
        } else if ("FIXED".equalsIgnoreCase(type)) {
            if (value.compareTo(item.getLineGross()) > 0) {
                throw new IllegalArgumentException("Fixed discount cannot exceed line gross (Rs. " + item.getLineGross() + ").");
            }
            item.setDiscountType("FIXED");
            item.setDiscountValue(value.setScale(2, RoundingMode.HALF_UP));
        } else {
            item.setDiscountType("NONE");
            item.setDiscountValue(BigDecimal.ZERO);
        }
        revalidateBillDiscount();
    }

    public void removeItem(int index) {
        items.remove(index);
        revalidateBillDiscount();
    }

    public void setBillDiscount(String type, BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Bill discount cannot be negative.");
        }
        BigDecimal base = getBillDiscountBase();
        if ("PERCENT".equalsIgnoreCase(type)) {
            if (value.compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("Bill discount percentage must be between 0 and 100.");
            }
            this.billDiscountType = "PERCENT";
            this.billDiscountValue = value.setScale(2, RoundingMode.HALF_UP);
        } else if ("FIXED".equalsIgnoreCase(type)) {
            if (value.compareTo(base) > 0) {
                throw new IllegalArgumentException("Bill discount cannot exceed subtotal (Rs. " + base + ").");
            }
            this.billDiscountType = "FIXED";
            this.billDiscountValue = value.setScale(2, RoundingMode.HALF_UP);
        } else {
            this.billDiscountType = "NONE";
            this.billDiscountValue = BigDecimal.ZERO;
        }
    }

    private void revalidateBillDiscount() {
        if ("FIXED".equalsIgnoreCase(billDiscountType)) {
            BigDecimal base = getBillDiscountBase();
            if (billDiscountValue.compareTo(base) > 0) {
                billDiscountValue = base;
            }
        }
    }

    public BigDecimal getSubtotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (CartItem item : items) {
            sum = sum.add(item.getLineGross());
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getItemDiscountTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (CartItem item : items) {
            sum = sum.add(item.getLineDiscountAmount());
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getBillDiscountBase() {
        return getSubtotal().subtract(getItemDiscountTotal()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getBillDiscountAmount() {
        BigDecimal base = getBillDiscountBase();
        if ("PERCENT".equalsIgnoreCase(billDiscountType)) {
            return base.multiply(billDiscountValue)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else if ("FIXED".equalsIgnoreCase(billDiscountType)) {
            return billDiscountValue.compareTo(base) > 0 ? base : billDiscountValue.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getGrandTotal() {
        return getBillDiscountBase().subtract(getBillDiscountAmount()).setScale(2, RoundingMode.HALF_UP);
    }

    public String getBillDiscountType() {
        return billDiscountType;
    }

    public BigDecimal getBillDiscountValue() {
        return billDiscountValue;
    }

    public static void main(String[] args) {
        Product rice = new Product();
        rice.setItemId(1);
        rice.setItemName("Red Kekulu Rice (Loose)");
        rice.setUnitType("G");
        rice.setBaseQty(100);
        rice.setUnitPrice(new BigDecimal("22.00"));
        rice.setDiscountPercent(BigDecimal.ZERO);
        rice.setStockQty(new BigDecimal("50000.00"));
        rice.setStatus("ACTIVE");

        CartService cart = new CartService();
        cart.addProduct(rice, parseQuantity("250", "G"));
        System.out.println("250g Rice Gross (expected 55.00): Rs. " + cart.getGrandTotal());

        BigDecimal kgConverted = parseQuantity("1.5kg", "G");
        System.out.println("1.5kg converted (expected 1500.00): " + kgConverted + " G");

        cart.updateItemDiscount(0, "PERCENT", new BigDecimal("10"));
        System.out.println("After 10% discount (expected 49.50): Rs. " + cart.getGrandTotal());
    }
}
