import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Standalone Swing window for searching previously saved customer bills by Bill No,
 * inspecting itemized details, previewing the receipt, and reprinting it.
 *
 * Uses DISPOSE_ON_CLOSE so it can be launched independently or opened from another window.
 */
public class BillSearchFrame extends JFrame {

    private static final Color HEADER_BG = new Color(40, 97, 129);
    private static final Color PANEL_BG = new Color(245, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color ACCENT_GREEN = new Color(34, 139, 84);
    private static final Color MUTED_TEXT = new Color(95, 107, 122);
    private static final Color ERROR_TEXT = new Color(180, 40, 40);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int RECENT_BILLS_LIMIT = 20;

    private final BillDAO billDAO = new BillDAO();
    private BillRecord currentBill;

    // Search controls
    private JTextField txtBillNo;
    private JButton btnSearch;
    private JButton btnRecent;

    // Header info labels
    private JLabel lblBillNoValue;
    private JLabel lblDateValue;
    private JLabel lblTimeValue;
    private JLabel lblPhoneValue;
    private JLabel lblAddressValue;

    // Items table
    private DefaultTableModel itemsTableModel;
    private JTable tblBillItems;

    // Summary labels
    private JLabel lblTotalDiscountValue;
    private JLabel lblTotalPriceValue;
    private JLabel lblAmountPaidValue;
    private JLabel lblBalanceValue;

    // Receipt preview
    private JTextArea txtReceiptPreview;

    // Bottom bar
    private JLabel lblStatus;
    private JButton btnClear;
    private JButton btnReprint;

    public BillSearchFrame() {
        super("Supermarket POS - Bill Search & Reprint");
        initUI();
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 680));
        setSize(1160, 740);
        setLocationRelativeTo(null);
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(PANEL_BG);

        root.add(buildTopSection(), BorderLayout.NORTH);
        root.add(buildCenterSplitPane(), BorderLayout.CENTER);
        root.add(buildBottomBar(), BorderLayout.SOUTH);

        setContentPane(root);
        resetDisplay();
    }

    private JPanel buildTopSection() {
        JPanel top = new JPanel(new BorderLayout());

        // Branded title banner
        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(HEADER_BG);
        banner.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("Search & Reprint Bill");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Look up a previously saved customer bill by Bill No for returns or error checks");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(new Color(215, 230, 240));

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 2));
        titleStack.setOpaque(false);
        titleStack.add(title);
        titleStack.add(subtitle);
        banner.add(titleStack, BorderLayout.WEST);

        // Search controls bar
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 12));
        searchBar.setBackground(CARD_BG);
        searchBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(215, 222, 230)));

        JLabel lblSearch = new JLabel("Bill No:");
        lblSearch.setFont(new Font("SansSerif", Font.BOLD, 14));

        txtBillNo = new JTextField(22);
        txtBillNo.setFont(new Font("SansSerif", Font.PLAIN, 14));
        txtBillNo.setPreferredSize(new Dimension(240, 34));
        txtBillNo.setToolTipText("Enter exact Bill No (e.g. BILL-0001) and press Enter");
        txtBillNo.addActionListener(e -> handleSearch());

        btnSearch = new JButton("Search");
        btnSearch.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnSearch.setPreferredSize(new Dimension(110, 34));
        btnSearch.setBackground(HEADER_BG);
        btnSearch.setForeground(Color.BLACK);
        btnSearch.setFocusPainted(false);
        btnSearch.addActionListener(e -> handleSearch());

        btnRecent = new JButton("Recent Bills");
        btnRecent.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btnRecent.setPreferredSize(new Dimension(125, 34));
        btnRecent.setFocusPainted(false);
        btnRecent.setForeground(Color.BLACK);
        btnRecent.addActionListener(e -> openRecentBillsDialog());

        JLabel hint = new JLabel("Leave blank and click Search to browse recent bills.");
        hint.setFont(new Font("SansSerif", Font.ITALIC, 12));
        hint.setForeground(MUTED_TEXT);

        searchBar.add(lblSearch);
        searchBar.add(txtBillNo);
        searchBar.add(btnSearch);
        searchBar.add(btnRecent);
        searchBar.add(hint);

        top.add(banner, BorderLayout.NORTH);
        top.add(searchBar, BorderLayout.SOUTH);
        return top;
    }

    private JSplitPane buildCenterSplitPane() {
        JPanel detailsPanel = buildDetailsPanel();
        JPanel previewPanel = buildPreviewPanel();

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, detailsPanel, previewPanel);
        splitPane.setResizeWeight(0.62);
        splitPane.setBorder(new EmptyBorder(12, 16, 8, 16));
        splitPane.setOpaque(false);
        splitPane.setDividerSize(8);
        return splitPane;
    }

    private JPanel buildDetailsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(PANEL_BG);
        panel.setBorder(new EmptyBorder(0, 0, 0, 6));

        panel.add(buildHeaderInfoCard(), BorderLayout.NORTH);
        panel.add(buildItemsTableCard(), BorderLayout.CENTER);
        panel.add(buildSummaryCard(), BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildHeaderInfoCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(CARD_BG);
        card.setBorder(createSectionBorder("Bill Header Details"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 12);
        gbc.anchor = GridBagConstraints.WEST;

        lblBillNoValue = createValueLabel(true);
        lblDateValue = createValueLabel(false);
        lblTimeValue = createValueLabel(false);
        lblPhoneValue = createValueLabel(false);
        lblAddressValue = createValueLabel(false);

        // Row 0: Bill No | Date
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        card.add(createKeyLabel("Bill No:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.5; gbc.fill = GridBagConstraints.HORIZONTAL;
        card.add(lblBillNoValue, gbc);

        gbc.gridx = 2; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        card.add(createKeyLabel("Date:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.5; gbc.fill = GridBagConstraints.HORIZONTAL;
        card.add(lblDateValue, gbc);

        // Row 1: Phone | Time
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        card.add(createKeyLabel("Phone Number:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.5; gbc.fill = GridBagConstraints.HORIZONTAL;
        card.add(lblPhoneValue, gbc);

        gbc.gridx = 2; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        card.add(createKeyLabel("Time:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.5; gbc.fill = GridBagConstraints.HORIZONTAL;
        card.add(lblTimeValue, gbc);

        // Row 2: Address (spans 3 columns)
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        card.add(createKeyLabel("Address:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 1.0; gbc.fill = GridBagConstraints.HORIZONTAL;
        card.add(lblAddressValue, gbc);

        return card;
    }

    private JPanel buildItemsTableCard() {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(createSectionBorder("Purchased Items"));

        String[] columns = {"Item Name", "Qty", "Unit Price (Rs.)", "Discount (Rs.)", "Line Total (Rs.)"};
        itemsTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblBillItems = new JTable(itemsTableModel);
        tblBillItems.setRowHeight(26);
        tblBillItems.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tblBillItems.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        tblBillItems.setFillsViewportHeight(true);
        tblBillItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblBillItems.getTableHeader().setReorderingAllowed(false);

        // Column widths
        tblBillItems.getColumnModel().getColumn(0).setPreferredWidth(240);
        tblBillItems.getColumnModel().getColumn(1).setPreferredWidth(70);
        tblBillItems.getColumnModel().getColumn(2).setPreferredWidth(110);
        tblBillItems.getColumnModel().getColumn(3).setPreferredWidth(105);
        tblBillItems.getColumnModel().getColumn(4).setPreferredWidth(115);

        // Right-align numeric columns
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int col = 1; col <= 4; col++) {
            tblBillItems.getColumnModel().getColumn(1).setCellRenderer(rightRenderer);
        }

        JScrollPane scrollPane = new JScrollPane(tblBillItems);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(220, 226, 232)));
        card.add(scrollPane, BorderLayout.CENTER);

        return card;
    }

    private JPanel buildSummaryCard() {
        JPanel card = new JPanel(new GridLayout(2, 4, 14, 8));
        card.setBackground(CARD_BG);
        card.setBorder(createSectionBorder("Payment Summary"));

        lblTotalDiscountValue = createSummaryValueLabel(false, MUTED_TEXT);
        lblTotalPriceValue = createSummaryValueLabel(true, HEADER_BG);
        lblAmountPaidValue = createSummaryValueLabel(false, Color.BLACK);
        lblBalanceValue = createSummaryValueLabel(true, ACCENT_GREEN);

        card.add(createKeyLabel("Total Discount:"));
        card.add(lblTotalDiscountValue);
        card.add(createKeyLabel("Amount Paid:"));
        card.add(lblAmountPaidValue);

        card.add(createKeyLabel("Total Price:"));
        card.add(lblTotalPriceValue);
        card.add(createKeyLabel("Balance / Change:"));
        card.add(lblBalanceValue);

        return card;
    }

    private JPanel buildPreviewPanel() {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(createSectionBorder("Receipt Preview (Reprint)"));

        txtReceiptPreview = new JTextArea();
        txtReceiptPreview.setEditable(false);
        txtReceiptPreview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        txtReceiptPreview.setMargin(new Insets(10, 12, 10, 12));
        txtReceiptPreview.setBackground(new Color(252, 252, 250));
        txtReceiptPreview.setForeground(new Color(30, 30, 30));

        JScrollPane scrollPane = new JScrollPane(txtReceiptPreview);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(220, 226, 232)));
        card.add(scrollPane, BorderLayout.CENTER);

        return card;
    }

    private JPanel buildBottomBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(215, 222, 230)),
                new EmptyBorder(10, 16, 10, 16)
        ));

        lblStatus = new JLabel("Ready.");
        lblStatus.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblStatus.setForeground(MUTED_TEXT);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);

        btnClear = new JButton("Clear");
        btnClear.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btnClear.setPreferredSize(new Dimension(110, 36));
        btnClear.setFocusPainted(false);
        btnClear.addActionListener(e -> {
            txtBillNo.setText("");
            resetDisplay();
            txtBillNo.requestFocusInWindow();
        });

        btnReprint = new JButton("Reprint Bill");
        btnReprint.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnReprint.setPreferredSize(new Dimension(140, 36));
        btnReprint.setBackground(ACCENT_GREEN);
        btnReprint.setForeground(Color.WHITE);
        btnReprint.setFocusPainted(false);
        btnReprint.setEnabled(false);
        btnReprint.addActionListener(e -> handleReprint());

        buttons.add(btnClear);
        buttons.add(btnReprint);

        bar.add(lblStatus, BorderLayout.WEST);
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    private void handleSearch() {
        String billNo = txtBillNo.getText().trim();
        if (billNo.isEmpty()) {
            openRecentBillsDialog();
            return;
        }
        loadBillByNo(billNo);
    }

    private void loadBillByNo(String billNo) {
        try {
            BillRecord bill = billDAO.findBillByNo(billNo);
            if (bill == null) {
                resetDisplay();
                setStatus("No bill found for Bill No: " + billNo, ERROR_TEXT);
                JOptionPane.showMessageDialog(this,
                        "No saved bill was found matching Bill No:\n" + billNo,
                        "Bill Not Found",
                        JOptionPane.INFORMATION_MESSAGE);
                txtBillNo.selectAll();
                txtBillNo.requestFocusInWindow();
                return;
            }
            displayBill(bill);
            setStatus("Loaded Bill No: " + bill.getBillNo()
                    + " (" + bill.getItems().size() + " item(s)). Ready to reprint.", ACCENT_GREEN);
        } catch (SQLException ex) {
            resetDisplay();
            showDatabaseError(ex);
        }
    }

    private void openRecentBillsDialog() {
        List<BillRecord> recent;
        try {
            recent = billDAO.getRecentBills(RECENT_BILLS_LIMIT);
        } catch (SQLException ex) {
            showDatabaseError(ex);
            return;
        }

        if (recent.isEmpty()) {
            setStatus("No bills found in the database yet.", MUTED_TEXT);
            JOptionPane.showMessageDialog(this,
                    "There are no saved bills in the `bills` table yet.",
                    "Recent Bills",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Recent Saved Bills", true);
        dialog.setLayout(new BorderLayout(0, 8));
        dialog.setSize(680, 380);
        dialog.setLocationRelativeTo(this);

        String[] cols = {"Bill No", "Date", "Time", "Phone Number", "Total Price (Rs.)"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (BillRecord b : recent) {
            model.addRow(new Object[]{
                b.getBillNo(),
                b.getBillDate() != null ? b.getBillDate().format(DATE_FMT) : "-",
                b.getBillTime() != null ? b.getBillTime().format(TIME_FMT) : "-",
                safeDisplay(b.getCustomerPhone()),
                formatMoney(b.getTotalPrice())
            });
        }

        JTable table = new JTable(model);
        table.setRowHeight(25);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer rightAlign = new DefaultTableCellRenderer();
        rightAlign.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(4).setCellRenderer(rightAlign);

        JButton btnLoad = new JButton("Load Selected Bill");
        JButton btnCancel = new JButton("Cancel");

        Runnable selectAction = () -> {
            int row = table.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(dialog, "Please select a bill from the list.");
                return;
            }
            String selectedBillNo = String.valueOf(model.getValueAt(row, 0));
            txtBillNo.setText(selectedBillNo);
            dialog.dispose();
            loadBillByNo(selectedBillNo);
        };

        btnLoad.addActionListener(e -> selectAction.run());
        btnCancel.addActionListener(e -> dialog.dispose());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    selectAction.run();
                }
            }
        });

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        footer.add(btnCancel);
        footer.add(btnLoad);

        JLabel info = new JLabel("Double-click a bill or select it and click Load Selected Bill.");
        info.setBorder(new EmptyBorder(8, 12, 0, 12));
        info.setForeground(MUTED_TEXT);

        dialog.add(info, BorderLayout.NORTH);
        dialog.add(new JScrollPane(table), BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void displayBill(BillRecord bill) {
        currentBill = bill;

        lblBillNoValue.setText(safeDisplay(bill.getBillNo()));
        lblDateValue.setText(bill.getBillDate() != null ? bill.getBillDate().format(DATE_FMT) : "-");
        lblTimeValue.setText(bill.getBillTime() != null ? bill.getBillTime().format(TIME_FMT) : "-");
        lblPhoneValue.setText(safeDisplay(bill.getCustomerPhone()));
        lblAddressValue.setText(safeDisplay(bill.getCustomerAddress()));

        itemsTableModel.setRowCount(0);
        for (BillItemRecord item : bill.getItems()) {
            itemsTableModel.addRow(new Object[]{
                item.getItemName(),
                formatQty(item.getItemQty()),
                formatMoney(item.getUnitPrice()),
                formatMoney(item.getDiscountAmount()),
                formatMoney(item.getLineTotal())
            });
        }

        lblTotalDiscountValue.setText("Rs. " + formatMoney(bill.getTotalDiscount()));
        lblTotalPriceValue.setText("Rs. " + formatMoney(bill.getTotalPrice()));
        lblAmountPaidValue.setText("Rs. " + formatMoney(bill.getAmountPaid()));
        lblBalanceValue.setText("Rs. " + formatMoney(bill.getBalanceAmount()));

        txtReceiptPreview.setText(BillPrinter.formatReceipt(bill));
        txtReceiptPreview.setCaretPosition(0);

        btnReprint.setEnabled(true);
    }

    private void resetDisplay() {
        currentBill = null;

        lblBillNoValue.setText("-");
        lblDateValue.setText("-");
        lblTimeValue.setText("-");
        lblPhoneValue.setText("-");
        lblAddressValue.setText("-");

        itemsTableModel.setRowCount(0);

        lblTotalDiscountValue.setText("Rs. 0.00");
        lblTotalPriceValue.setText("Rs. 0.00");
        lblAmountPaidValue.setText("Rs. 0.00");
        lblBalanceValue.setText("Rs. 0.00");

        txtReceiptPreview.setText("\n  Search for a Bill No to preview\n  the reprint receipt here.");
        btnReprint.setEnabled(false);
        btnReprint.setForeground(Color.BLACK);
        setStatus("Enter a Bill No and press Enter (or click Search).", MUTED_TEXT);
    }

    private void handleReprint() {
        if (currentBill == null) {
            return;
        }
        boolean sent = BillPrinter.printReceipt(this, currentBill);
        if (sent) {
            setStatus("Bill " + currentBill.getBillNo() + " sent to printer.", ACCENT_GREEN);
        } else {
            setStatus("Reprint cancelled or failed for Bill " + currentBill.getBillNo() + ".", MUTED_TEXT);
        }
    }

    private void showDatabaseError(SQLException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "Unknown database error.";
        setStatus("Database error: " + msg, ERROR_TEXT);
        JOptionPane.showMessageDialog(this,
                "Could not read bill data from the database.\n\n"
                        + "Details: " + msg + "\n\n"
                        + "Please check that:\n"
                        + "1. MySQL is running.\n"
                        + "2. `db.properties` exists in the project root with the `superMarket` DB settings.\n"
                        + "3. `database/bill_tables.sql` has been executed on `superMarket`.",
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }

    private void setStatus(String message, Color color) {
        lblStatus.setText(message);
        lblStatus.setForeground(color);
    }

    private Border createSectionBorder(String title) {
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(210, 218, 226)),
                title
        );
        border.setTitleFont(new Font("SansSerif", Font.BOLD, 13));
        border.setTitleColor(HEADER_BG);
        return BorderFactory.createCompoundBorder(border, new EmptyBorder(8, 10, 8, 10));
    }

    private JLabel createKeyLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 13));
        label.setForeground(new Color(70, 82, 96));
        return label;
    }

    private JLabel createValueLabel(boolean bold) {
        JLabel label = new JLabel("-");
        label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, 13));
        label.setForeground(Color.BLACK);
        return label;
    }

    private JLabel createSummaryValueLabel(boolean bold, Color color) {
        JLabel label = new JLabel("Rs. 0.00", SwingConstants.RIGHT);
        label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, bold ? 15 : 13));
        label.setForeground(color);
        return label;
    }

    private static String safeDisplay(String value) {
        return (value == null || value.trim().isEmpty()) ? "N/A" : value.trim();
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

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing look and feel
            }
            new BillSearchFrame().setVisible(true);
        });
    }
}
