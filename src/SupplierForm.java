import java.awt.*;
import java.sql.SQLException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Supplier management window
public class SupplierForm extends JFrame {

    private final SupplierDAO dao = new SupplierDAO();
    private final JTextField txtName = new JTextField();
    private final JTextField txtPhone = new JTextField();
    private final JTextField txtAddress = new JTextField();
    private final JTextField txtSearch = new JTextField(20);
    private final DefaultTableModel model =
            new DefaultTableModel(new String[]{"ID", "Name", "Phone", "Address"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable table = new JTable(model);

    public SupplierForm() {
        super("Supplier Management");
        setSize(750, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel fields = new JPanel(new GridLayout(3, 2, 5, 5));
        fields.add(new JLabel("Name"));
        fields.add(txtName);
        fields.add(new JLabel("Phone (10 digits)"));
        fields.add(txtPhone);
        fields.add(new JLabel("Address"));
        fields.add(txtAddress);

        JPanel buttons = new JPanel();
        addButton(buttons, "Add", () -> save(false));
        addButton(buttons, "Update", () -> save(true));
        addButton(buttons, "Delete", this::deleteSelected);
        addButton(buttons, "Clear", this::clear);
        buttons.add(txtSearch);
        addButton(buttons, "Search", this::refresh);

        JPanel top = new JPanel(new BorderLayout());
        top.add(fields, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> fillFields());
        refresh();
    }

    private void addButton(JPanel panel, String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        panel.add(button);
    }

    private void fillFields() {
        int row = table.getSelectedRow();
        if (row == -1) {
            return;
        }
        txtName.setText(String.valueOf(model.getValueAt(row, 1)));
        txtPhone.setText(String.valueOf(model.getValueAt(row, 2)));
        Object address = model.getValueAt(row, 3);
        txtAddress.setText(address == null ? "" : address.toString());
    }

    private void refresh() {
        try {
            model.setRowCount(0);
            for (Supplier s : dao.search(txtSearch.getText().trim())) {
                model.addRow(new Object[]{s.getId(), s.getName(), s.getPhone(), s.getAddress()});
            }
        } catch (SQLException e) {
            show("Database error: " + e.getMessage());
        }
    }

    private void save(boolean isUpdate) {
        int row = table.getSelectedRow();
        if (isUpdate && row == -1) {
            show("Select a supplier first.");
            return;
        }
        String name = txtName.getText().trim();
        String phone = txtPhone.getText().trim();
        if (name.isEmpty() || !phone.matches("\\d{10}")) {
            show("Enter a name and a 10 digit phone number.");
            return;
        }
        int id = isUpdate ? (Integer) model.getValueAt(row, 0) : 0;
        Supplier supplier = new Supplier(id, name, phone, txtAddress.getText().trim());
        try {
            if (isUpdate) {
                dao.update(supplier);
            } else {
                dao.add(supplier);
            }
            clear();
        } catch (SQLException e) {
            show("Database error: " + e.getMessage());
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row == -1) {
            show("Select a supplier first.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Delete this supplier?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            dao.delete((Integer) model.getValueAt(row, 0));
            clear();
        } catch (SQLException e) {
            show("Database error: " + e.getMessage());
        }
    }

    private void clear() {
        txtName.setText("");
        txtPhone.setText("");
        txtAddress.setText("");
        txtSearch.setText("");
        table.clearSelection();
        refresh();
    }

    private void show(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> new SupplierForm().setVisible(true));
    }
}
