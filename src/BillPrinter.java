import java.awt.Component;
import java.awt.Font;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.swing.JOptionPane;
import javax.swing.JTextArea;

/**
 * Formats and reprints saved customer bills using Java's built-in printing API
 * (no external JAR dependencies).
 */
public class BillPrinter {

    private static final int RECEIPT_WIDTH = 48;
    private static final String DOUBLE_LINE = "=".repeat(RECEIPT_WIDTH);
    private static final String SINGLE_LINE = "-".repeat(RECEIPT_WIDTH);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter PRINTED_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Formats a BillRecord into a fixed-width monospaced receipt marked as a REPRINT.
     */
    public static String formatReceipt(BillRecord bill) {
        return formatReceipt(bill, true);
    }

    /**
     * Formats a BillRecord into a fixed-width monospaced receipt.
     *
     * @param isReprint true to mark as REPRINT (for BillSearchFrame), false for first print
     */
    public static String formatReceipt(BillRecord bill, boolean isReprint) {
        if (bill == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append(DOUBLE_LINE).append('\n');
        if (isReprint) {
            sb.append(center("*** REPRINT ***")).append('\n');
        }
        sb.append(center("SUPERMARKET POS")).append('\n');
        sb.append(center("CUSTOMER RECEIPT")).append('\n');
        sb.append(DOUBLE_LINE).append('\n');

        appendKeyValue(sb, "Bill No", safeText(bill.getBillNo(), "N/A"));
        appendKeyValue(sb, "Date", bill.getBillDate() != null ? bill.getBillDate().format(DATE_FMT) : "N/A");
        appendKeyValue(sb, "Time", bill.getBillTime() != null ? bill.getBillTime().format(TIME_FMT) : "N/A");
        appendKeyValue(sb, "Phone", safeText(bill.getCustomerPhone(), "N/A"));
        appendWrappedKeyValue(sb, "Address", safeText(bill.getCustomerAddress(), "N/A"));

        sb.append(SINGLE_LINE).append('\n');
        sb.append(String.format("%-18s %6s %7s %6s %7s%n", "Item", "Qty", "Price", "Disc", "Total"));
        sb.append(SINGLE_LINE).append('\n');

        if (bill.getItems().isEmpty()) {
            sb.append(center("(No items recorded for this bill)")).append('\n');
        } else {
            for (BillItemRecord item : bill.getItems()) {
                String name = safeText(item.getItemName(), "(Unnamed Item)");
                String qty = formatQty(item.getItemQty());
                String unitPrice = formatMoney(item.getUnitPrice());
                String discount = formatMoney(item.getDiscountAmount());
                String lineTotal = formatMoney(item.getLineTotal());

                if (name.length() <= 18) {
                    sb.append(String.format("%-18s %6s %7s %6s %7s%n",
                            name, qty, unitPrice, discount, lineTotal));
                } else {
                    // Put long item names on their own line(s) so numeric columns stay aligned
                    for (String part : wrapText(name, RECEIPT_WIDTH)) {
                        sb.append(part).append('\n');
                    }
                    sb.append(String.format("%-18s %6s %7s %6s %7s%n",
                            "", qty, unitPrice, discount, lineTotal));
                }
            }
        }

        sb.append(SINGLE_LINE).append('\n');
        appendAmountLine(sb, "Total Discount", bill.getTotalDiscount());
        appendAmountLine(sb, "Total Price", bill.getTotalPrice());
        appendAmountLine(sb, "Amount Paid", bill.getAmountPaid());
        appendAmountLine(sb, "Balance / Change", bill.getBalanceAmount());
        sb.append(DOUBLE_LINE).append('\n');

        String printedLabel = isReprint ? "Reprinted: " : "Printed: ";
        sb.append(center(printedLabel + LocalDateTime.now().format(PRINTED_FMT))).append('\n');
        sb.append(center("Thank you for shopping with us!")).append('\n');
        sb.append(center("Please retain for returns/checks.")).append('\n');
        sb.append(DOUBLE_LINE).append('\n');

        return sb.toString();
    }

    /**
     * Opens the system print dialog (supports physical printers and Print to PDF)
     * to reprint the given bill.
     *
     * @return true if the print job was sent, false if cancelled or failed
     */
    public static boolean printReceipt(Component parent, BillRecord bill) {
        return printReceipt(parent, bill, true);
    }

    /**
     * Opens the system print dialog (supports physical printers and Print to PDF)
     * to print the given bill.
     *
     * @param isReprint true for reprint from BillSearchFrame, false for first print
     * @return true if the print job was sent, false if cancelled or failed
     */
    public static boolean printReceipt(Component parent, BillRecord bill, boolean isReprint) {
        if (bill == null) {
            JOptionPane.showMessageDialog(parent,
                    isReprint
                            ? "Please search and load a bill before reprinting."
                            : "Please save a bill before printing.",
                    "No Bill Loaded",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }

        String receiptText = formatReceipt(bill, isReprint);
        return printReceiptText(parent, receiptText, bill.getBillNo(), isReprint);
    }

    /**
     * Prints already-formatted receipt text using JTextArea.print() backed by PrinterJob.
     */
    public static boolean printReceiptText(Component parent, String receiptText, String billNo) {
        return printReceiptText(parent, receiptText, billNo, true);
    }

    /**
     * Prints already-formatted receipt text using JTextArea.print() backed by PrinterJob.
     */
    public static boolean printReceiptText(Component parent, String receiptText, String billNo, boolean isReprint) {
        JTextArea printArea = new JTextArea(receiptText);
        printArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
        printArea.setLineWrap(false);
        printArea.setEditable(false);

        String jobPrefix = isReprint ? "Bill Reprint - " : "Bill Receipt - ";
        String jobName = jobPrefix + safeText(billNo, "Receipt");
        MessageFormat header = new MessageFormat(jobName);
        PrintRequestAttributeSet attributes = new HashPrintRequestAttributeSet();

        try {
            boolean printed = printArea.print(header, null, true, null, attributes, true);
            if (printed) {
                JOptionPane.showMessageDialog(parent,
                        "Bill " + safeText(billNo, "") + " sent to printer successfully.",
                        isReprint ? "Reprint Complete" : "Print Complete",
                        JOptionPane.INFORMATION_MESSAGE);
            }
            return printed;
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(parent,
                    "Failed to print bill: " + ex.getMessage(),
                    "Print Error",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private static void appendKeyValue(StringBuilder sb, String label, String value) {
        sb.append(String.format("%-10s: %s%n", label, value));
    }

    private static void appendWrappedKeyValue(StringBuilder sb, String label, String value) {
        int maxValWidth = RECEIPT_WIDTH - 12;
        String[] lines = wrapText(value, maxValWidth);
        for (int i = 0; i < lines.length; i++) {
            if (i == 0) {
                sb.append(String.format("%-10s: %s%n", label, lines[i]));
            } else {
                sb.append(String.format("%-10s  %s%n", "", lines[i]));
            }
        }
    }

    private static void appendAmountLine(StringBuilder sb, String label, BigDecimal amount) {
        String formatted = "Rs. " + formatMoney(amount);
        sb.append(String.format("%-24s %23s%n", label + ":", formatted));
    }

    private static String center(String text) {
        if (text.length() >= RECEIPT_WIDTH) {
            return text;
        }
        int pad = (RECEIPT_WIDTH - text.length()) / 2;
        return " ".repeat(pad) + text;
    }

    private static String[] wrapText(String text, int maxWidth) {
        if (text == null || text.isEmpty()) {
            return new String[]{""};
        }
        if (text.length() <= maxWidth) {
            return new String[]{text};
        }

        java.util.List<String> lines = new java.util.ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();

        for (String word : words) {
            if (current.length() == 0) {
                while (word.length() > maxWidth) {
                    lines.add(word.substring(0, maxWidth));
                    word = word.substring(maxWidth);
                }
                current.append(word);
            } else if (current.length() + 1 + word.length() <= maxWidth) {
                current.append(' ').append(word);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                while (word.length() > maxWidth) {
                    lines.add(word.substring(0, maxWidth));
                    word = word.substring(maxWidth);
                }
                current.append(word);
            }
        }

        if (current.length() > 0) {
            lines.add(current.toString());
        }

        return lines.toArray(new String[0]);
    }

    private static String formatMoney(BigDecimal value) {
        BigDecimal safe = value != null ? value : BigDecimal.ZERO;
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String formatQty(BigDecimal value) {
        BigDecimal safe = value != null ? value : BigDecimal.ZERO;
        BigDecimal stripped = safe.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0).toPlainString() : stripped.toPlainString();
    }

    private static String safeText(String text, String fallback) {
        return (text == null || text.trim().isEmpty()) ? fallback : text.trim();
    }
}
