package View;

import Controller.InventoryController;
import Models.MedicineRecord;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Inventory Management panel. Data is loaded from medicine_inventory.xml via the server;
 * the table and expiry date display exactly what is stored in the XML (concurrent with file).
 */
public class InventoryPanel extends JPanel {

    private static final Color CONTENT_BG = new Color(0xf5f5f5);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color GREEN_BTN = new Color(0x2e7d32);

    private final JTextField searchField;
    private final JComboBox<String> categoryCombo;
    private final JTable table;
    private final DefaultTableModel tableModel;
    private final JLabel paginationLabel;
    private int currentPage = 1;
    private List<MedicineRecord> currentList;
    private int totalResults = 0;
    private JButton prevBtn;
    private JButton nextBtn;

    public InventoryPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(CONTENT_BG);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        // --- Top Section: Title and Add Button ---
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setBackground(CONTENT_BG);

        JLabel title = new JLabel("Inventory Management");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));

        JButton addBtn = new JButton("Add New Drug");
        addBtn.setBackground(GREEN_BTN);
        addBtn.setForeground(Color.WHITE);
        addBtn.setFocusPainted(false);
        addBtn.addActionListener(e -> openAddDrugDialog());

        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setBackground(CONTENT_BG);
        titleBar.add(title, BorderLayout.WEST);
        titleBar.add(addBtn, BorderLayout.EAST);
        top.add(titleBar, BorderLayout.NORTH);

        // --- Search and Filters ---
        JPanel searchFilterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        searchFilterRow.setBackground(CONTENT_BG);

        searchField = new JTextField(30);
        searchField.setPreferredSize(new Dimension(280, 28));
        searchField.putClientProperty("JTextField.placeholderText", "Search by Brand Name...");

        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> goToPage(1));

        categoryCombo = new JComboBox<>(new String[] { "All Categories" });
        categoryCombo.setPreferredSize(new Dimension(180, 28));
        categoryCombo.addActionListener(e -> goToPage(1));

        searchFilterRow.add(searchField);
        searchFilterRow.add(searchBtn);
        searchFilterRow.add(categoryCombo);
        top.add(searchFilterRow, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // --- Table Section ---
        String[] columns = { "BRAND NAME", "GENERIC NAME", "CATEGORY", "STOCK", "EXPIRY DATE", "ACTIONS" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(32);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumn("ACTIONS").setPreferredWidth(180);
        table.setBackground(CARD_BG);

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && col >= 0 && "ACTIONS".equals(table.getColumnName(col))) {
                    int x = e.getX() - table.getCellRect(row, col, false).x;
                    int w = table.getCellRect(row, col, false).width;
                    if (x < w / 3) onView(row);
                    else if (x < 2 * w / 3) onEdit(row);
                    else onDelete(row);
                }
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        // --- Bottom Section: Pagination ---
        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setBackground(CONTENT_BG);
        bottom.setBorder(new EmptyBorder(12, 0, 0, 0));

        paginationLabel = new JLabel("Showing 0 to 0 of 0 results");
        prevBtn = new JButton("Previous");
        nextBtn = new JButton("Next");
        prevBtn.addActionListener(e -> goToPage(currentPage - 1));
        nextBtn.addActionListener(e -> goToPage(currentPage + 1));

        JPanel navPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        navPanel.setBackground(CONTENT_BG);
        navPanel.add(prevBtn);
        navPanel.add(nextBtn);

        bottom.add(paginationLabel, BorderLayout.WEST);
        bottom.add(navPanel, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        loadFilters();
        refreshTable();
    }

    // --- Logic Methods ---

    private void loadFilters() {
        InventoryController.FilterResult fr = InventoryController.getFilters();
        categoryCombo.removeAllItems();
        categoryCombo.addItem("All Categories");
        if (fr != null && fr.categories != null)
            for (String c : fr.categories) categoryCombo.addItem(c);
    }

    private void goToPage(int page) {
        if (page < 1) return;
        int pageSize = InventoryController.getPageSize();
        int maxPage = Math.max(1, (totalResults + pageSize - 1) / pageSize);
        if (page > maxPage && totalResults > 0) return;
        currentPage = page;
        refreshTable();
    }

    /** Loads table from medicine_inventory.xml via server; expiry and all fields match the XML. */
    public void refreshTable() {
        String search = searchField.getText();
        String cat = categoryCombo.getSelectedItem() != null ? categoryCombo.getSelectedItem().toString() : "All Categories";

        InventoryController.InventoryListResult result = InventoryController.getInventoryList(search, cat, currentPage);
        if (result == null) result = new InventoryController.InventoryListResult(java.util.Collections.emptyList(), 0);

        currentList = result.medicines;
        totalResults = result.total;
        tableModel.setRowCount(0);

        for (MedicineRecord m : currentList) {
            tableModel.addRow(new Object[]{
                    m.getBrandName(), m.getGenericName(), m.getCategory(),
                    m.getStock(), m.getExpiry(), "View | Edit | Delete"
            });
        }

        int pageSize = InventoryController.getPageSize();
        int from = totalResults == 0 ? 0 : (currentPage - 1) * pageSize + 1;
        int to = (currentPage - 1) * pageSize + currentList.size();
        paginationLabel.setText("Showing " + from + " to " + to + " of " + totalResults + " results");

        prevBtn.setEnabled(currentPage > 1);
        nextBtn.setEnabled((currentPage * pageSize) < totalResults);
        table.getColumn("ACTIONS").setCellRenderer(new ActionsCellRenderer());
    }

    private void onView(int rowIndex) {
        MedicineRecord m = currentList.get(rowIndex);
        MedicineRecord full = InventoryController.getMedicineById(m.getId());
        if (full != null)
            JOptionPane.showMessageDialog(this, formatMedicineDetails(full), "View Drug", JOptionPane.INFORMATION_MESSAGE);
    }

    private void onEdit(int rowIndex) {
        openEditDrugDialog(currentList.get(rowIndex).getId());
    }

    private void onDelete(int rowIndex) {
        MedicineRecord m = currentList.get(rowIndex);
        if (JOptionPane.showConfirmDialog(this, "Delete \"" + m.getBrandName() + "\"?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            JOptionPane.showMessageDialog(this, InventoryController.deleteDrug(m.getId()));
            loadFilters();
            refreshTable();
        }
    }

    private String formatMedicineDetails(MedicineRecord m) {
        return String.format("ID: %s\nBrand: %s\nGeneric: %s\nCategory: %s\nStock: %d\nExpiry: %s",
                m.getId(), m.getBrandName(), m.getGenericName(), m.getCategory(), m.getStock(), m.getExpiry());
    }

    private void openAddDrugDialog() {
        new DrugFormDialog((JFrame) SwingUtilities.getWindowAncestor(this), null, (brand, generic, category, stock, expiry) -> {
            JOptionPane.showMessageDialog(this, InventoryController.addDrug(brand, generic, category, stock, expiry));
            loadFilters();
            refreshTable();
        }).setVisible(true);
    }

    private void openEditDrugDialog(String id) {
        MedicineRecord m = InventoryController.getMedicineById(id);
        if (m == null) return;
        new DrugFormDialog((JFrame) SwingUtilities.getWindowAncestor(this), m, (brand, generic, category, stock, expiry) -> {
            JOptionPane.showMessageDialog(this, InventoryController.updateDrug(id, brand, generic, category, stock, expiry));
            loadFilters();
            refreshTable();
        }).setVisible(true);
    }

    private static class DrugFormDialog extends JDialog {
        private final JTextField brandField, genericField, categoryField, stockField, expiryField;

        interface DrugFormCallback {
            void submit(String b, String g, String c, int st, String e);
        }

        DrugFormDialog(JFrame parent, MedicineRecord existing, DrugFormCallback callback) {
            super(parent, existing == null ? "Add New Drug" : "Edit Drug", true);

            JPanel container = new JPanel(new GridLayout(0, 2, 10, 10));
            container.setBorder(new EmptyBorder(20, 20, 20, 20));
            setContentPane(container);

            container.add(new JLabel("Brand Name:"));
            brandField = new JTextField(existing != null ? existing.getBrandName() : "");
            container.add(brandField);

            container.add(new JLabel("Generic Name:"));
            genericField = new JTextField(existing != null ? existing.getGenericName() : "");
            container.add(genericField);

            container.add(new JLabel("Category:"));
            categoryField = new JTextField(existing != null ? existing.getCategory() : "");
            container.add(categoryField);

            container.add(new JLabel("Stock:"));
            stockField = new JTextField(existing != null ? String.valueOf(existing.getStock()) : "");
            container.add(stockField);

            container.add(new JLabel("Expiry (YYYY-MM-DD):"));
            expiryField = new JTextField(existing != null ? existing.getExpiry() : "");
            container.add(expiryField);

            JButton save = new JButton("Save Record");
            save.addActionListener(e -> {
                try {
                    int stock = Integer.parseInt(stockField.getText().trim());
                    callback.submit(brandField.getText().trim(), genericField.getText().trim(),
                            categoryField.getText().trim(), stock, expiryField.getText().trim());
                    dispose();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid number for Stock.");
                }
            });

            container.add(new JLabel("")); // Spacer
            container.add(save);

            pack(); // Sizes the window to fit the grid perfectly
            setResizable(false);
            setLocationRelativeTo(parent);
        }
    }

    private static class ActionsCellRenderer extends JLabel implements javax.swing.table.TableCellRenderer {
        ActionsCellRenderer() { setOpaque(true); setHorizontalAlignment(CENTER); }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setText(value != null ? value.toString() : "");
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            setForeground(new Color(0x1565c0));
            return this;
        }
    }
}