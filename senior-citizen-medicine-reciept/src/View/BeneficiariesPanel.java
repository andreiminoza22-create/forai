package View;

import Controller.BeneficiaryController;
import Controller.InventoryController;
import Models.BeneficiaryRecord;
import Models.MedicineRecord;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.io.File;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Beneficiary List panel for the Beneficiaries tab. Data is loaded from senior_records.xml
 * via the server. Refreshing when the tab is shown keeps it concurrent with XML updates.
 */
public class BeneficiariesPanel extends JPanel {

    private static final Color CONTENT_BG = new Color(0xf5f5f5);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color TAB_ACTIVE = new Color(0x2e7d32);
    private static final Color TAB_INACTIVE = new Color(0x424242);

    private final JLabel activeTabLabel;
    private final JLabel inactiveTabLabel;
    private final JLabel archivedSubtitleLabel;
    private final JLabel titleLabel;
    private final JPanel tabBar;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField;
    private JButton viewPrescriptionsBtn;
    private JButton removeOrRestoreBtn;
    private JButton giveMedicineBtn;
    private JButton deleteRecordBtn;
    private boolean activeFilter = true;
    private String searchNameFilter = "";
    private List<BeneficiaryRecord> currentList = new java.util.ArrayList<>();

    /** Switch to the inactive (archived) list. Called when user opens "Archived" from nav. */
    public void showInactiveList() {
        setFilterActive(false);
    }

    /** Switch to the active list. */
    public void showActiveList() {
        setFilterActive(true);
    }

    /** Set separated mode: hide tabs and show only active beneficiaries (for "Beneficiaries" nav). */
    public void setSeparatedModeActive() {
        if (tabBar != null) tabBar.setVisible(false);
        if (titleLabel != null) titleLabel.setText("Beneficiaries");
        if (archivedSubtitleLabel != null) archivedSubtitleLabel.setVisible(false);
        if (giveMedicineBtn != null) giveMedicineBtn.setVisible(true);
        if (deleteRecordBtn != null) deleteRecordBtn.setVisible(false);
        setFilterActive(true);
    }

    /** Set separated mode: hide tabs and show only archived/inactive seniors (for "Archived" nav). */
    public void setSeparatedModeArchived() {
        if (tabBar != null) tabBar.setVisible(false);
        if (titleLabel != null) titleLabel.setText("Archived Seniors");
        if (archivedSubtitleLabel != null) {
            archivedSubtitleLabel.setVisible(true);
            archivedSubtitleLabel.setText("Archived (inactive) seniors. Select a row and click \"Restore to active\" to move back to the active list.");
        }
        if (giveMedicineBtn != null) giveMedicineBtn.setVisible(false);
        if (deleteRecordBtn != null) deleteRecordBtn.setVisible(true);
        setFilterActive(false);
    }

    /** Reset to combined mode: show tabs (default state). */
    public void setCombinedMode() {
        if (tabBar != null) tabBar.setVisible(true);
        if (titleLabel != null) titleLabel.setText("Beneficiary List");
        if (archivedSubtitleLabel != null) archivedSubtitleLabel.setVisible(false);
        if (giveMedicineBtn != null) giveMedicineBtn.setVisible(true);
        if (deleteRecordBtn != null) deleteRecordBtn.setVisible(true);
    }

    public BeneficiariesPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(CONTENT_BG);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setBackground(CONTENT_BG);

        titleLabel = new JLabel("Beneficiary List");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 22f));
        top.add(titleLabel, BorderLayout.NORTH);

        // Tab strip: Active | Inactive (Archived) — clearly visible for viewing archived seniors
        JPanel tabStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabStrip.setBackground(CARD_BG);
        tabStrip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 1, 0, 1, new Color(0xdddddd)),
                new EmptyBorder(0, 8, 0, 0)));
        activeTabLabel = new JLabel("  Active  ");
        inactiveTabLabel = new JLabel("  Inactive (Archived)  ");
        activeTabLabel.setFont(activeTabLabel.getFont().deriveFont(Font.PLAIN, 14f));
        inactiveTabLabel.setFont(inactiveTabLabel.getFont().deriveFont(Font.PLAIN, 14f));
        activeTabLabel.setForeground(TAB_ACTIVE);
        activeTabLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, TAB_ACTIVE),
                new EmptyBorder(8, 12, 8, 12)));
        activeTabLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        inactiveTabLabel.setForeground(TAB_INACTIVE);
        inactiveTabLabel.setBorder(new EmptyBorder(8, 12, 8, 12));
        inactiveTabLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        activeTabLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                setFilterActive(true);
            }
        });
        inactiveTabLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                setFilterActive(false);
            }
        });
        tabStrip.add(activeTabLabel);
        tabStrip.add(inactiveTabLabel);

        archivedSubtitleLabel = new JLabel("Viewing archived (inactive) seniors. Select a row and click \"Restore to active\" to move back to the active list.");
        archivedSubtitleLabel.setFont(archivedSubtitleLabel.getFont().deriveFont(Font.PLAIN, 12f));
        archivedSubtitleLabel.setForeground(new Color(0x666666));
        archivedSubtitleLabel.setVisible(false);

        tabBar = new JPanel();
        tabBar.setLayout(new BoxLayout(tabBar, BoxLayout.Y_AXIS));
        tabBar.setBackground(CONTENT_BG);
        tabBar.add(tabStrip);
        tabBar.add(archivedSubtitleLabel);

        JPanel tabAndButtons = new JPanel(new BorderLayout(0, 0));
        tabAndButtons.setBackground(CONTENT_BG);
        tabAndButtons.add(tabBar, BorderLayout.WEST);
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonRow.setBackground(CONTENT_BG);
        searchField = new JTextField(12);
        searchField.setToolTipText("Search by name");
        searchField.addActionListener(e -> onSearch());
        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> onSearch());
        JButton addSeniorBtn = new JButton("Add Senior");
        JButton editSeniorBtn = new JButton("Edit");
        JButton viewPrescriptionsBtn = new JButton("View Prescriptions");
        JButton giveMedicineBtn = new JButton("Give Medicine");
        JButton removeOrRestoreBtn = new JButton("Remove from active");
        JButton deleteRecordBtn = new JButton("Delete record");
        addSeniorBtn.addActionListener(e -> new AddSeniorForm());
        editSeniorBtn.addActionListener(e -> onEditSenior());
        viewPrescriptionsBtn.addActionListener(e -> onViewPrescriptions());
        giveMedicineBtn.addActionListener(e -> onGiveMedicine());
        removeOrRestoreBtn.addActionListener(e -> onRemoveOrRestore());
        deleteRecordBtn.addActionListener(e -> onDeleteRecord());
        buttonRow.add(new JLabel("Search:"));
        buttonRow.add(searchField);
        buttonRow.add(searchBtn);
        buttonRow.add(addSeniorBtn);
        buttonRow.add(editSeniorBtn);
        buttonRow.add(viewPrescriptionsBtn);
        buttonRow.add(giveMedicineBtn);
        buttonRow.add(removeOrRestoreBtn);
        buttonRow.add(deleteRecordBtn);
        tabAndButtons.add(buttonRow, BorderLayout.EAST);
        top.add(tabAndButtons, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        this.viewPrescriptionsBtn = viewPrescriptionsBtn;
        this.removeOrRestoreBtn = removeOrRestoreBtn;
        this.giveMedicineBtn = giveMedicineBtn;
        this.deleteRecordBtn = deleteRecordBtn;

        String[] columns = { "ID NUMBER", "NAME", "AGE", "MED HISTORY", "PHONE NUMBER" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(32);
        table.getTableHeader().setReorderingAllowed(false);
        table.setBackground(CARD_BG);
        setFixedColumnWidths();
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        add(new JScrollPane(table), BorderLayout.CENTER);

        refreshTable();
    }

    private void onSearch() {
        searchNameFilter = searchField.getText().trim();
        refreshTable();
    }

    private void setFixedColumnWidths() {
        int[] widths = { 80, 150, 55, 180, 120 }; // ID, NAME, AGE, MED HISTORY, PHONE
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn col = table.getColumnModel().getColumn(i);
            col.setPreferredWidth(widths[i]);
            col.setMinWidth(widths[i]);
            col.setMaxWidth(widths[i]);
        }
    }

    private void setFilterActive(boolean active) {
        if (activeFilter == active) return;
        activeFilter = active;
        searchNameFilter = "";
        if (searchField != null) searchField.setText("");
        activeTabLabel.setForeground(active ? TAB_ACTIVE : TAB_INACTIVE);
        activeTabLabel.setBorder(active
                ? BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, TAB_ACTIVE),
                new EmptyBorder(8, 12, 8, 12))
                : new EmptyBorder(8, 12, 8, 12));
        inactiveTabLabel.setForeground(active ? TAB_INACTIVE : TAB_ACTIVE);
        inactiveTabLabel.setBorder(active
                ? new EmptyBorder(8, 12, 8, 12)
                : BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, TAB_ACTIVE),
                new EmptyBorder(8, 12, 8, 12)));
        if (archivedSubtitleLabel != null) {
            archivedSubtitleLabel.setVisible(!active);
        }
        refreshTable();
    }

    /** Loads table from senior_records.xml via server. Call when tab is shown for concurrent updates. */
    public void refreshTable() {
        String filter = activeFilter ? "active" : "inactive";
        List<BeneficiaryRecord> list = BeneficiaryController.getBeneficiaryList(filter);
        if (searchNameFilter != null && !searchNameFilter.isEmpty()) {
            String q = searchNameFilter.toLowerCase();
            list = list.stream()
                    .filter(b -> b.getName() != null && b.getName().toLowerCase().contains(q))
                    .collect(java.util.stream.Collectors.toList());
        }
        currentList = list;
        tableModel.setRowCount(0);
        for (BeneficiaryRecord b : list) {
            tableModel.addRow(new Object[]{
                    b.getId(),
                    b.getName(),
                    b.getAge(),
                    b.getMedicalHistory(),
                    b.getPhoneNumber()
            });
        }
        if (list.isEmpty()) {
            tableModel.addRow(new Object[]{ "—", "—", "—", "—", "—" });
        }
        updateRemoveButtonLabel();
    }

    private void updateRemoveButtonLabel() {
        if (removeOrRestoreBtn != null) {
            removeOrRestoreBtn.setText(activeFilter ? "Remove from active" : "Restore to active");
        }
    }

    private String getSelectedBeneficiaryId() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) return null;
        BeneficiaryRecord b = currentList.get(row);
        String id = b.getId();
        if (id == null || id.isEmpty() || "—".equals(id)) return null;
        return id;
    }

    private void onEditSenior() {
        String seniorId = getSelectedBeneficiaryId();
        if (seniorId == null) {
            JOptionPane.showMessageDialog(this, "Please select a beneficiary first.", "Edit Senior", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new EditSeniorForm(seniorId);
    }

    /** Open a picker dialog to choose medicine and quantity, then give medicine to the selected senior (decrementing stock). */
    private void onGiveMedicine() {
        String seniorId = getSelectedBeneficiaryId();
        if (seniorId == null) {
            JOptionPane.showMessageDialog(this, "Please select a beneficiary first.", "Give Medicine", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int totalStockNeeded = getTotalStockNeededForSenior(seniorId);

        // Get prescriptions for this senior.
        List<BeneficiaryController.PrescriptionItem> prescriptions = BeneficiaryController.getPrescriptionsForBeneficiary(seniorId);
        if (prescriptions.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No prescriptions on file for this senior.", "Give Medicine", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Build a set of prescribed medicine names (lower-cased) for quick lookup.
        java.util.Set<String> prescribedNames = new java.util.HashSet<>();
        for (BeneficiaryController.PrescriptionItem p : prescriptions) {
            if (p.name != null && !p.name.trim().isEmpty()) {
                prescribedNames.add(p.name.trim().toLowerCase());
            }
        }

        // Fetch inventory and keep only medicines that are prescribed AND have stock > 0.
        List<MedicineRecord> medicines = new java.util.ArrayList<>();
        InventoryController.InventoryListResult firstPage = InventoryController.getInventoryList("", "All Categories", 1);
        int pageSize = InventoryController.getPageSize();
        int total = firstPage != null ? firstPage.total : 0;
        int pages = pageSize > 0 ? (int) Math.ceil(total / (double) pageSize) : 1;

        if (firstPage != null) {
            for (MedicineRecord m : firstPage.medicines) {
                String brand = m.getBrandName() != null ? m.getBrandName().trim().toLowerCase() : "";
                String generic = m.getGenericName() != null ? m.getGenericName().trim().toLowerCase() : "";
                boolean isPrescribed = prescribedNames.contains(brand) || prescribedNames.contains(generic);
                if (isPrescribed && m.getStock() > 0) {
                    medicines.add(m);
                }
            }
        }

        for (int page = 2; page <= pages; page++) {
            InventoryController.InventoryListResult more = InventoryController.getInventoryList("", "All Categories", page);
            if (more == null) break;
            for (MedicineRecord m : more.medicines) {
                String brand = m.getBrandName() != null ? m.getBrandName().trim().toLowerCase() : "";
                String generic = m.getGenericName() != null ? m.getGenericName().trim().toLowerCase() : "";
                boolean isPrescribed = prescribedNames.contains(brand) || prescribedNames.contains(generic);
                if (isPrescribed && m.getStock() > 0) {
                    medicines.add(m);
                }
            }
        }

        if (medicines.isEmpty()) {
            JOptionPane.showMessageDialog(this, "There is currently no stock for the prescribed medicines.", "Give Medicine", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog((JFrame) SwingUtilities.getWindowAncestor(this), "Give Medicine to Senior", true);
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(new EmptyBorder(12, 12, 12, 12));

        String[] cols = { "ID", "Brand", "Generic", "Category", "Stock", "Expiry" };
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (MedicineRecord m : medicines) {
            model.addRow(new Object[]{
                    m.getId(), m.getBrandName(), m.getGenericName(),
                    m.getCategory(), m.getStock(), m.getExpiry()
            });
        }
        JTable medTable = new JTable(model);
        medTable.setRowHeight(24);
        medTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        medTable.setPreferredScrollableViewportSize(new Dimension(550, 200));

        JScrollPane scroll = new JScrollPane(medTable);
        content.add(scroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new GridLayout(2, 1, 0, 6));
        JPanel stockRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel stockLabel = new JLabel("Current stock: —");
        stockRow.add(stockLabel);
        JLabel requiredLabel = new JLabel("Required stock for this senior (from senior_records.xml): " +
                (totalStockNeeded > 0 ? String.valueOf(totalStockNeeded) : "—"));
        stockRow.add(Box.createHorizontalStrut(16));
        stockRow.add(requiredLabel);

        medTable.getSelectionModel().addListSelectionListener(e -> {
            int row = medTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0 && row < medicines.size()) {
                MedicineRecord m = medicines.get(row);
                stockLabel.setText("Current stock: " + m.getStock());
            }
        });

        JPanel qtyRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        qtyRow.add(new JLabel("Quantity:"));
        JTextField qtyField = new JTextField("1", 5);
        qtyRow.add(qtyField);
        JButton okBtn = new JButton("Give Medicine");
        JButton cancelBtn = new JButton("Cancel");
        qtyRow.add(okBtn);
        qtyRow.add(cancelBtn);

        south.add(stockRow);
        south.add(qtyRow);
        content.add(south, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(this);

        okBtn.addActionListener(e -> {
            int row = medTable.getSelectedRow();
            if (row < 0 || row >= medicines.size()) {
                JOptionPane.showMessageDialog(dialog, "Please select a medicine first.", "Give Medicine", JOptionPane.WARNING_MESSAGE);
                return;
            }
            MedicineRecord selected = medicines.get(row);

            String qtyText = qtyField.getText().trim();
            int quantity;
            try {
                quantity = Integer.parseInt(qtyText);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Quantity must be a whole number.", "Give Medicine", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (quantity <= 0) {
                JOptionPane.showMessageDialog(dialog, "Quantity must be greater than zero.", "Give Medicine", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (quantity > selected.getStock()) {
                JOptionPane.showMessageDialog(dialog, "Quantity exceeds current stock (" + selected.getStock() + ").", "Give Medicine", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String response = InventoryController.giveMedicineToSenior(seniorId, selected.getId(), quantity);
            JOptionPane.showMessageDialog(dialog, response, "Give Medicine", JOptionPane.INFORMATION_MESSAGE);
            dialog.dispose();
        });

        cancelBtn.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);
    }

    /**
     * Reads res/senior_records.xml and returns the total stock value of all
     * <Medicine> entries under <Medications> for the given senior ID (matching
     * the Senior's id attribute). If the file, senior, or stock values are
     * missing or invalid, this safely returns 0.
     */
    private int getTotalStockNeededForSenior(String seniorId) {
        if (seniorId == null || seniorId.trim().isEmpty()) {
            return 0;
        }
        try {
            File file = new File("res/senior_records.xml");
            if (!file.exists()) {
                return 0;
            }
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(file);
            doc.getDocumentElement().normalize();

            NodeList seniors = doc.getElementsByTagName("Senior");
            for (int i = 0; i < seniors.getLength(); i++) {
                Node node = seniors.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) continue;
                Element seniorElem = (Element) node;
                String idAttr = seniorElem.getAttribute("id");
                if (idAttr != null && idAttr.trim().equals(seniorId.trim())) {
                    NodeList meds = seniorElem.getElementsByTagName("Medicine");
                    int total = 0;
                    for (int j = 0; j < meds.getLength(); j++) {
                        Node mNode = meds.item(j);
                        if (mNode.getNodeType() != Node.ELEMENT_NODE) continue;
                        Element mElem = (Element) mNode;
                        String stockAttr = mElem.getAttribute("stock");
                        if (stockAttr != null && !stockAttr.trim().isEmpty()) {
                            try {
                                total += Integer.parseInt(stockAttr.trim());
                            } catch (NumberFormatException ignored) {
                                // Ignore malformed stock values for robustness.
                            }
                        }
                    }
                    return total;
                }
            }
        } catch (Exception e) {
            // Fail silently for UI purposes; returning 0 indicates "no data".
        }
        return 0;
    }

    private static String getChildTextContent(Element parent, String tagName) {
        if (parent == null || tagName == null) return null;
        NodeList list = parent.getElementsByTagName(tagName);
        if (list == null || list.getLength() == 0) return null;
        Node node = list.item(0);
        return node != null ? node.getTextContent() : null;
    }

    private void onViewPrescriptions() {
        String id = getSelectedBeneficiaryId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Please select a beneficiary first.", "View Prescriptions", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<BeneficiaryController.PrescriptionItem> items = BeneficiaryController.getPrescriptionsForBeneficiary(id);

        String name = "";
        for (BeneficiaryRecord b : currentList) {
            if (id.equals(b.getId())) { name = b.getName(); break; }
        }
        StringBuilder msg = new StringBuilder();
        msg.append("Prescriptions for ").append(name).append(" (ID: ").append(id).append(")\n\n");
        if (items.isEmpty()) {
            msg.append("No prescriptions on file.");
        } else {
            for (BeneficiaryController.PrescriptionItem p : items) {
                msg.append("• ").append(p.name);
                if (!p.dosage.isEmpty()) msg.append(" — ").append(p.dosage);
                if (!p.frequency.isEmpty()) msg.append(" — ").append(p.frequency);
                msg.append("\n");
            }
        }
        JOptionPane.showMessageDialog(this, msg.toString(), "Prescriptions", JOptionPane.INFORMATION_MESSAGE);
    }

    private void onRemoveOrRestore() {
        String id = getSelectedBeneficiaryId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Please select a beneficiary first.", "Edit List", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String newStatus = activeFilter ? "inactive" : "active";
        String action = activeFilter ? "Remove from active list?" : "Restore to active list?";
        if (JOptionPane.showConfirmDialog(this, action, "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String result = BeneficiaryController.updateBeneficiaryStatus(id, newStatus);
        JOptionPane.showMessageDialog(this, result);
        refreshTable();
    }

    /** Permanently delete senior record from senior_records.xml (CRUD Delete). */
    private void onDeleteRecord() {
        String id = getSelectedBeneficiaryId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Please select a beneficiary first.", "Delete Record", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Permanently delete this senior record? This cannot be undone.", "Delete Record", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        String result = BeneficiaryController.deleteSenior(id);
        JOptionPane.showMessageDialog(this, result);
        refreshTable();
    }
}
