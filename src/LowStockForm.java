import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Window that shows low-stock items and the restock history
public class LowStockForm extends JFrame {

    private final RestockDAO dao = new RestockDAO();
    private final DefaultTableModel lowModel = readOnlyModel("ID", "Item", "Unit", "Stock", "Reorder Level");
    private final DefaultTableModel logModel = readOnlyModel("Item", "Added", "Old Stock", "New Stock", "Date");
    private final JTable lowTable = new JTable(lowModel);

    public LowStockForm() {
        super("Low Stock and Restock Log");
        setSize(800, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Low Stock", new JScrollPane(lowTable));
        tabs.addTab("Restock History", new JScrollPane(new JTable(logModel)));
        add(tabs, BorderLayout.CENTER);

        JButton restockButton = new JButton("Restock Selected Item");
        restockButton.addActionListener(e -> restockSelected());
        add(restockButton, BorderLayout.SOUTH);

        refresh();
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void refresh() {
        try {
            dao.loadLowStock(lowModel);
            dao.loadHistory(logModel);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }

    private void restockSelected() {
        int row = lowTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select an item first.");
            return;
        }
        String input = JOptionPane.showInputDialog(this, "Quantity to add:");
        if (input == null) {
            return;
        }
        try {
            BigDecimal qty = new BigDecimal(input.trim());
            if (qty.signum() <= 0 || qty.scale() > 2) {
                throw new NumberFormatException();
            }
            dao.restock((Integer) lowModel.getValueAt(row, 0), qty);
            refresh();
            JOptionPane.showMessageDialog(this, "Stock updated.");
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Enter a positive number (max 2 decimals).");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> new LowStockForm().setVisible(true));
    }
}
