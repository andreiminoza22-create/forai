package View;

import javax.swing.*;
import java.awt.*;

/**
 * Main application launcher that provides distinct entry points for Admin and Barangay users.
 * Entry points:
 * - /admin/login -> AdminLoginPage
 * - /barangay/login -> BarangayLoginPage
 * 
 * This ensures strict decoupling between Admin and Barangay authentication flows.
 */
public class ApplicationLauncher extends JFrame {

    private static final Color HEADER_BG = new Color(0x1e3a5f);
    private static final Color CONTENT_BG = new Color(0xf5f5f5);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color GREEN_BTN = new Color(0x2e7d32);
    private static final Color BLUE_BTN = new Color(0x1565c0);

    public ApplicationLauncher() {
        setTitle("J Witness - Application Launcher");
        setSize(500, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(CONTENT_BG);

        // Header
        JPanel header = buildHeader();
        add(header, BorderLayout.NORTH);

        // Selection Panel
        JPanel selectionPanel = buildSelectionPanel();
        add(selectionPanel, BorderLayout.CENTER);

        setVisible(true);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 12));
        header.setBackground(HEADER_BG);
        header.setPreferredSize(new Dimension(getWidth(), 50));

        JLabel logo = new JLabel("J Witness");
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 18f));

        header.add(logo);
        return header;
    }

    private JPanel buildSelectionPanel() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(CONTENT_BG);
        container.setBorder(new javax.swing.border.EmptyBorder(60, 80, 60, 80));

        // Title
        JLabel title = new JLabel("Select Login Type");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(new Color(0x212121));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        container.add(title);
        container.add(Box.createVerticalStrut(40));

        // Barangay Login Button
        JButton barangayBtn = new JButton("Barangay Login");
        barangayBtn.setBackground(GREEN_BTN);
        barangayBtn.setForeground(Color.WHITE);
        barangayBtn.setFont(barangayBtn.getFont().deriveFont(Font.BOLD, 16f));
        barangayBtn.setFocusPainted(false);
        barangayBtn.setPreferredSize(new Dimension(300, 50));
        barangayBtn.setMaximumSize(new Dimension(300, 50));
        barangayBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        barangayBtn.setBorderPainted(false);
        barangayBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        barangayBtn.addActionListener(e -> {
            this.dispose();
            new BarangayLoginPage();
        });
        container.add(barangayBtn);
        container.add(Box.createVerticalStrut(20));

        // Admin Login Button
        JButton adminBtn = new JButton("Admin Login");
        adminBtn.setBackground(BLUE_BTN);
        adminBtn.setForeground(Color.WHITE);
        adminBtn.setFont(adminBtn.getFont().deriveFont(Font.BOLD, 16f));
        adminBtn.setFocusPainted(false);
        adminBtn.setPreferredSize(new Dimension(300, 50));
        adminBtn.setMaximumSize(new Dimension(300, 50));
        adminBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        adminBtn.setBorderPainted(false);
        adminBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        adminBtn.addActionListener(e -> {
            this.dispose();
            new AdminLoginPage();
        });
        container.add(adminBtn);

        return container;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ApplicationLauncher());
    }
}
