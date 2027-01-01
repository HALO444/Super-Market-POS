import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Expiry date tracker window
public class ExpiryForm extends JFrame {

    private final BatchDAO dao = new BatchDAO();
    private final Runnable onStockChanged;
    private final JComboBox<String> cmbItem = new JComboBox<>();
    private final JComboBox<String> cmbSupplier = new JComboBox<>();
    private final JTextField txtQuantity = new JTextField();
    private final JTextField txtExpiry = new JTextField();
    private final JCheckBox chkSoon = new JCheckBox("Show only expired / within 30 days");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Item", "Supplier", "Quantity", "Expiry Date", "Days Left", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public ExpiryForm() {
        this(null);
    }

    public ExpiryForm(Runnable onStockChanged) {
        super("Expiry Date Tracker");
        this.onStockChanged = onStockChanged;
        setSize(900, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel fields = new JPanel(new GridLayout(4, 2, 5, 5));
        fields.add(new JLabel("Item"));
        fields.add(cmbItem);
        fields.add(new JLabel("Supplier"));
        fields.add(cmbSupplier);
        fields.add(new JLabel("Quantity (units / g / ml)"));
        fields.add(txtQuantity);
        fields.add(new JLabel("Expiry date (YYYY-MM-DD)"));
        fields.add(txtExpiry);

        JButton btnAdd = new JButton("Add Batch");
        btnAdd.addActionListener(e -> addBatch());
        JButton btnDelete = new JButton("Delete Batch");
        btnDelete.addActionListener(e -> deleteBatch());
        chkSoon.addActionListener(e -> refresh());

        JPanel buttons = new JPanel();
        buttons.add(btnAdd);
        buttons.add(btnDelete);
        buttons.add(chkSoon);

        JPanel top = new JPanel(new BorderLayout());
        top.add(fields, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        loadChoices();
        refresh();
    }

    private void loadChoices() {
        try {
            dao.itemChoices().forEach(cmbItem::addItem);
            dao.supplierChoices().forEach(cmbSupplier::addItem);
        } catch (SQLException e) {
            show("Database error: " + e.getMessage());
        }
    }

    private void refresh() {
        try {
            model.setRowCount(0);
            for (Object[] row : dao.find(chkSoon.isSelected() ? 30 : null)) {
                model.addRow(row);
            }
        } catch (SQLException e) {
            show("Database error: " + e.getMessage());
        }
    }

    private static int idOf(JComboBox<String> combo) {
        String text = (String) combo.getSelectedItem();
        return Integer.parseInt(text.substring(0, text.indexOf(" - ")));
    }

    private void addBatch() {
        if (cmbItem.getSelectedItem() == null || cmbSupplier.getSelectedItem() == null) {
            show("Add an item and a supplier first.");
            return;
        }
        try {
            BigDecimal quantity = new BigDecimal(txtQuantity.getText().trim());
            if (quantity.signum() <= 0) {
                show("Quantity must be greater than zero.");
                return;
            }
            LocalDate expiry = LocalDate.parse(txtExpiry.getText().trim());
            dao.add(new ItemBatch(idOf(cmbItem), idOf(cmbSupplier), quantity, expiry));
            txtQuantity.setText("");
            txtExpiry.setText("");
            refresh();
            notifyStockChanged();
        } catch (NumberFormatException e) {
            show("Enter a valid quantity.");
        } catch (DateTimeParseException e) {
            show("Enter the date as YYYY-MM-DD, for example 2027-03-15.");
        } catch (SQLException e) {
            show("Database error: " + e.getMessage());
        }
    }

    private void deleteBatch() {
        int row = table.getSelectedRow();
        if (row == -1) {
            show("Select a batch first.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Delete this batch and deduct its quantity from item stock?", "Confirm",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (dao.delete((Integer) model.getValueAt(row, 0))) {
                refresh();
                notifyStockChanged();
            } else {
                show("Batch was already deleted.");
                refresh();
            }
        } catch (SQLException e) {
            show("Database error: " + e.getMessage());
        }
    }

    private void notifyStockChanged() {
        if (onStockChanged != null) {
            onStockChanged.run();
        }
    }

    private void show(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> new ExpiryForm().setVisible(true));
    }
}
