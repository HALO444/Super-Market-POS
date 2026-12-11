package service;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import model.CartItem;
import model.Payment;
import model.Sale;

public class ReceiptService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static String buildReceiptText(Sale sale, List<CartItem> items, Payment payment,
                                          BigDecimal tendered, BigDecimal change) {
        StringBuilder sb = new StringBuilder();
        sb.append("==========================================\n");
        sb.append("             SUPERMARKET POS              \n");
        sb.append("==========================================\n");
        sb.append("Receipt No : ").append(sale.getReceiptNo()).append("\n");
        String dateStr = sale.getSaleDate() != null
                ? sale.getSaleDate().toLocalDateTime().format(DT_FMT)
                : LocalDateTime.now().format(DT_FMT);
        sb.append("Date       : ").append(dateStr).append("\n");
        sb.append("Cashier    : ").append(sale.getCashierUsername() != null ? sale.getCashierUsername() : "-").append("\n");
        sb.append("------------------------------------------\n");
        sb.append(String.format("%-20s %6s %13s\n", "Item", "Qty", "Total (Rs.)"));
        sb.append("------------------------------------------\n");

        for (CartItem item : items) {
            String name = item.isCustom() ? "[C] " + item.getItemName() : item.getItemName();
            if (name.length() > 20) {
                name = name.substring(0, 17) + "...";
            }
            String qtyStr = "UNIT".equalsIgnoreCase(item.getUnitType())
                    ? String.valueOf(item.getQuantity().intValue())
                    : item.getQuantity().stripTrailingZeros().toPlainString() + item.getUnitType();
            sb.append(String.format("%-20s %6s %13s\n",
                    name, qtyStr, item.getLineTotal().toPlainString()));
            sb.append(String.format("   @ Rs. %s / %d%s",
                    item.getUnitPrice().toPlainString(), item.getBaseQty(), item.getUnitType()));
            if (item.getLineDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                sb.append("  (Disc: -Rs. ").append(item.getLineDiscountAmount().toPlainString()).append(")");
            }
            sb.append("\n");
        }

        sb.append("------------------------------------------\n");
        sb.append(String.format("%-26s %15s\n", "Subtotal:", "Rs. " + sale.getSubtotal().toPlainString()));
        sb.append(String.format("%-26s %15s\n", "Item Discounts:", "-Rs. " + sale.getItemDiscountTotal().toPlainString()));
        sb.append(String.format("%-26s %15s\n", "Bill Discount:", "-Rs. " + sale.getBillDiscountAmount().toPlainString()));
        sb.append("==========================================\n");
        sb.append(String.format("%-26s %15s\n", "GRAND TOTAL:", "Rs. " + sale.getGrandTotal().toPlainString()));
        sb.append("==========================================\n");

        if (payment != null) {
            sb.append(String.format("%-26s %15s\n", "Payment Method:", payment.getPaymentMethod()));
            if (payment.getReferenceNo() != null && !payment.getReferenceNo().isBlank()) {
                sb.append(String.format("%-26s %15s\n", "Reference No:", payment.getReferenceNo()));
            }
            BigDecimal paid = tendered != null ? tendered : payment.getAmount();
            BigDecimal bal = change != null ? change : BigDecimal.ZERO;
            sb.append(String.format("%-26s %15s\n", "Paid:", "Rs. " + paid.toPlainString()));
            sb.append(String.format("%-26s %15s\n", "Balance / Change:", "Rs. " + bal.toPlainString()));
        }
        sb.append("==========================================\n");
        sb.append("        Thank you for shopping!           \n");
        sb.append("==========================================\n");
        return sb.toString();
    }

    public static void showReceiptPreview(Component parent, Sale sale, List<CartItem> items,
                                          Payment payment, BigDecimal tendered, BigDecimal change) {
        String receiptText = buildReceiptText(sale, items, payment, tendered, change);

        JTextArea area = new JTextArea(receiptText, 24, 46);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JDialog dialog = new JDialog(JOptionPane.getFrameForComponent(parent),
                "Receipt - " + sale.getReceiptNo(), true);
        dialog.setLayout(new BorderLayout(8, 8));
        dialog.add(new JScrollPane(area), BorderLayout.CENTER);

        JButton printPdfBtn = new JButton("Print / Save as PDF");
        printPdfBtn.addActionListener(e -> printReceipt(dialog, receiptText, sale.getReceiptNo()));

        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());

        JPanel btnPanel = new JPanel();
        btnPanel.add(printPdfBtn);
        btnPanel.add(closeBtn);
        dialog.add(btnPanel, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    public static void printReceipt(Component parent, String receiptText, String jobName) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Receipt_" + jobName);
        String[] lines = receiptText.split("\n");

        job.setPrintable((Graphics graphics, PageFormat pageFormat, int pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g2d.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));

            int y = 20;
            int lineHeight = 14;
            for (String line : lines) {
                g2d.drawString(line, 15, y);
                y += lineHeight;
            }
            return Printable.PAGE_EXISTS;
        });

        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent,
                        "Failed to print / save PDF: " + ex.getMessage(),
                        "Print Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}