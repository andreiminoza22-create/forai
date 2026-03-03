package View;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import Controller.BarangayController;

/**
 * Admin panel for managing barangay applications. Uses the same UI/UX theme as BarangayPanel.
 * Allows admin to approve or deny barangay applications.
 */
public class AdminPanel extends JFrame {

    private static final Color HEADER_BG = new Color(0x1e3a5f);
    private static final Color HEADER_ACTIVE_BG = new Color(0x2a4a7a);
    private static final Color CONTENT_BG = new Color(0xf5f5f5);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color GREEN_BTN = new Color(0x2e7d32);
    private static final Color RED_BTN = new Color(0xc62828);
    private static final Color BLUE_BTN = new Color(0x1565c0);

    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private List<BarangayController.BarangayRecord> applications;

    public AdminPanel() {
        setTitle("J Witness - Admin Panel");
        setSize(1000, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(CONTENT_BG);

        // Header
        JPanel header = buildHeader();
        add(header, BorderLayout.NORTH);

        // Content
        JPanel content = buildContent();
        add(content, BorderLayout.CENTER);

        loadApplications();
        setVisible(true);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 12));
        header.setBackground(HEADER_BG);
        header.setPreferredSize(new Dimension(getWidth(), 50));

        JLabel logo = new JLabel("J Witness - Admin Panel");
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 18f));

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setBackground(new Color(0x424242));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> {
            // Clear session on logout
            Network.SocketClient.clearSession();
            this.dispose();
            new AdminLoginPage();
        });

        header.add(logo);
        header.add(Box.createHorizontalGlue());
        header.add(logoutBtn);

        return header;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(0, 0));
        content.setBackground(CONTENT_BG);
        content.setBorder(new EmptyBorder(24, 24, 24, 24));

        // Top Section: Title and Filters
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setBackground(CONTENT_BG);

        JLabel title = new JLabel("Barangay Application Management");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        top.add(title, BorderLayout.NORTH);

        // Search and Filter Row
        JPanel searchFilterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        searchFilterRow.setBackground(CONTENT_BG);

        searchField = new JTextField(30);
        searchField.setPreferredSize(new Dimension(280, 28));
        searchField.putClientProperty("JTextField.placeholderText", "Search by Barangay ID or Name...");
        searchField.addActionListener(e -> refreshTable());

        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> refreshTable());

        JButton addBarangayBtn = new JButton("Add Barangay");
        addBarangayBtn.setBackground(BLUE_BTN);
        addBarangayBtn.setForeground(Color.WHITE);
        addBarangayBtn.addActionListener(e -> onAddBarangay());

        JButton removeBarangayBtn = new JButton("Remove Barangay");
        removeBarangayBtn.setBackground(RED_BTN);
        removeBarangayBtn.setForeground(Color.WHITE);
        removeBarangayBtn.addActionListener(e -> onRemoveBarangay());

        searchFilterRow.add(searchField);
        searchFilterRow.add(searchBtn);
        searchFilterRow.add(addBarangayBtn);
        searchFilterRow.add(removeBarangayBtn);
        top.add(searchFilterRow, BorderLayout.CENTER);

        content.add(top, BorderLayout.NORTH);

        // Table Section (no Status/Actions columns per latest requirements)
        String[] columns = {"BARANGAY ID", "BARANGAY NAME", "APPLICATION DATE"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(32);
        table.getTableHeader().setReorderingAllowed(false);
        table.setBackground(CARD_BG);

        content.add(new JScrollPane(table), BorderLayout.CENTER);

        return content;
    }

    public void loadApplications() {
        applications = BarangayController.getBarangayList();
        if (applications == null) {
            applications = new java.util.ArrayList<>();
            JOptionPane.showMessageDialog(this, "Could not connect to server. Please ensure the server is running.", "Error", JOptionPane.ERROR_MESSAGE);
        }
        refreshTable();
    }

    private void refreshTable() {
        String search = searchField.getText().trim().toLowerCase();
        tableModel.setRowCount(0);

        for (BarangayController.BarangayRecord app : applications) {
            if (!search.isEmpty()) {
                if (!app.id.toLowerCase().contains(search) && 
                    !app.barangayName.toLowerCase().contains(search)) {
                    continue;
                }
            }
            tableModel.addRow(new Object[]{ app.id, app.barangayName, app.applicationDate });
        }
    }

    private void onAddBarangay() {
        new AddBarangayForm(this);
    }

    private void onRemoveBarangay() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= tableModel.getRowCount()) {
            JOptionPane.showMessageDialog(this, "Please select a barangay first.", "Remove Barangay", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String barangayId = (String) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Remove barangay " + barangayId + "? This will delete its entry from the list.",
                "Confirm Removal",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        if (BarangayController.removeBarangay(barangayId)) {
            JOptionPane.showMessageDialog(this, "Barangay removed successfully.", "Remove Barangay", JOptionPane.INFORMATION_MESSAGE);
            loadApplications();
        } else {
            JOptionPane.showMessageDialog(this, BarangayController.getLastMessage(), "Remove Barangay", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminPanel());
    }
}
