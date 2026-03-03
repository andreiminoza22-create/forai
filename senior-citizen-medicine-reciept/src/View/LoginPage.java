package View;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Login page for barangay users. Uses the same UI/UX theme as the BarangayPanel.
 * DEPRECATED: Use BarangayLoginPage instead for dedicated barangay login entry point.
 * Validates credentials against barangay_data.xml.
 */
public class LoginPage extends JFrame {

    private static final Color HEADER_BG = new Color(0x1e3a5f);
    private static final Color CONTENT_BG = new Color(0xf5f5f5);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color GREEN_BTN = new Color(0x2e7d32);
    private static final Color BLUE_BTN = new Color(0x1565c0);

    private JTextField barangayIdField;
    private JTextField barangayNameField;
    private JPasswordField passwordField;
    private JLabel errorLabel;

    public LoginPage() {
        setTitle("J Witness - Login");
        setSize(500, 450);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(CONTENT_BG);

        // Header
        JPanel header = buildHeader();
        add(header, BorderLayout.NORTH);

        // Login Form
        JPanel loginPanel = buildLoginForm();
        add(loginPanel, BorderLayout.CENTER);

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

    private JPanel buildLoginForm() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(CONTENT_BG);
        container.setBorder(new EmptyBorder(40, 60, 40, 60));

        // Title
        JLabel title = new JLabel("Barangay Login");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(new Color(0x212121));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        container.add(title);
        container.add(Box.createVerticalStrut(30));

        // Login Card
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xe0e0e0)),
                new EmptyBorder(30, 30, 30, 30)
        ));

        // Barangay ID Field
        JLabel barangayIdLabel = new JLabel("Barangay ID:");
        barangayIdLabel.setFont(barangayIdLabel.getFont().deriveFont(Font.PLAIN, 14f));
        barangayIdLabel.setForeground(new Color(0x424242));
        barangayIdLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(barangayIdLabel);
        card.add(Box.createVerticalStrut(5));

        barangayIdField = new JTextField(20);
        barangayIdField.setPreferredSize(new Dimension(300, 32));
        barangayIdField.setMaximumSize(new Dimension(300, 32));
        barangayIdField.setFont(barangayIdField.getFont().deriveFont(Font.PLAIN, 14f));
        barangayIdField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xcccccc)),
                new EmptyBorder(6, 10, 6, 10)
        ));
        barangayIdField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(barangayIdField);
        card.add(Box.createVerticalStrut(20));

        // Barangay Name Field
        JLabel barangayNameLabel = new JLabel("Barangay Name:");
        barangayNameLabel.setFont(barangayNameLabel.getFont().deriveFont(Font.PLAIN, 14f));
        barangayNameLabel.setForeground(new Color(0x424242));
        barangayNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(barangayNameLabel);
        card.add(Box.createVerticalStrut(5));

        barangayNameField = new JTextField(20);
        barangayNameField.setPreferredSize(new Dimension(300, 32));
        barangayNameField.setMaximumSize(new Dimension(300, 32));
        barangayNameField.setFont(barangayNameField.getFont().deriveFont(Font.PLAIN, 14f));
        barangayNameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xcccccc)),
                new EmptyBorder(6, 10, 6, 10)
        ));
        barangayNameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(barangayNameField);
        card.add(Box.createVerticalStrut(20));

        // Password Field
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setFont(passwordLabel.getFont().deriveFont(Font.PLAIN, 14f));
        passwordLabel.setForeground(new Color(0x424242));
        passwordLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(passwordLabel);
        card.add(Box.createVerticalStrut(5));

        passwordField = new JPasswordField(20);
        passwordField.setPreferredSize(new Dimension(300, 32));
        passwordField.setMaximumSize(new Dimension(300, 32));
        passwordField.setFont(passwordField.getFont().deriveFont(Font.PLAIN, 14f));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xcccccc)),
                new EmptyBorder(6, 10, 6, 10)
        ));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(passwordField);
        card.add(Box.createVerticalStrut(25));

        // Error Label
        errorLabel = new JLabel(" ");
        errorLabel.setFont(errorLabel.getFont().deriveFont(Font.PLAIN, 12f));
        errorLabel.setForeground(new Color(0xc62828));
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(10));

        // Login Button
        JButton loginBtn = new JButton("Login");
        loginBtn.setBackground(GREEN_BTN);
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFont(loginBtn.getFont().deriveFont(Font.BOLD, 14f));
        loginBtn.setFocusPainted(false);
        loginBtn.setPreferredSize(new Dimension(300, 40));
        loginBtn.setMaximumSize(new Dimension(300, 40));
        loginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginBtn.setBorderPainted(false);
        loginBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginBtn.addActionListener(e -> handleLogin());
        
        // Allow Enter key to trigger login
        passwordField.addActionListener(e -> handleLogin());
        
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(15));

        // Admin Panel Button
        JButton adminBtn = new JButton("Admin Panel");
        adminBtn.setBackground(BLUE_BTN);
        adminBtn.setForeground(Color.WHITE);
        adminBtn.setFont(adminBtn.getFont().deriveFont(Font.PLAIN, 12f));
        adminBtn.setFocusPainted(false);
        adminBtn.setPreferredSize(new Dimension(300, 35));
        adminBtn.setMaximumSize(new Dimension(300, 35));
        adminBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        adminBtn.setBorderPainted(false);
        adminBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        adminBtn.addActionListener(e -> {
            this.dispose();
            new AdminPanel();
        });
        
        card.add(adminBtn);

        container.add(card);
        return container;
    }

    private void handleLogin() {
        String barangayId = barangayIdField.getText().trim();
        String barangayName = barangayNameField.getText().trim();
        String password = new String(passwordField.getPassword());

        // Clear previous error
        errorLabel.setText(" ");

        if (barangayId.isEmpty() || barangayName.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please fill in all fields.");
            return;
        }

        if (validateLogin(barangayId, barangayName, password)) {
            // Successful login - route to BarangayPanel (barangay status check removed per requirements)
            SwingUtilities.invokeLater(() -> {
                this.dispose();
                new BarangayPanel();
            });
        } else {
            errorLabel.setText("Invalid credentials. Please try again.");
        }
    }

    private boolean validateLogin(String barangayId, String barangayName, String password) {
        try {
            File file = new File("res/barangay_data.xml");
            if (!file.exists()) {
                errorLabel.setText("Barangay data file not found.");
                return false;
            }

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(file);
            doc.getDocumentElement().normalize();

            NodeList barangayList = doc.getElementsByTagName("Barangay");
            for (int i = 0; i < barangayList.getLength(); i++) {
                Element barangay = (Element) barangayList.item(i);
                String id = getElementText(barangay, "barangayId");
                String name = getElementText(barangay, "barangayName");
                String pwd = getElementText(barangay, "password");

                if (barangayId.equals(id) && barangayName.equals(name) && password.equals(pwd)) {
                    return true;
                }
            }
        } catch (Exception e) {
            errorLabel.setText("Error reading barangay data: " + e.getMessage());
        }
        return false;
    }

    private String getElementText(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list != null && list.getLength() > 0) {
            return list.item(0).getTextContent().trim();
        }
        return "";
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginPage());
    }
}
