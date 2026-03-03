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
import Network.SessionManager;
import Network.SocketClient;
import Models.UserSession;

/**
 * Dedicated login page for admin users only.
 * Entry point: /admin/login
 * Validates admin credentials and routes to AdminPanel.
 */
public class AdminLoginPage extends JFrame {

    private static final Color HEADER_BG = new Color(0x1e3a5f);
    private static final Color CONTENT_BG = new Color(0xf5f5f5);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BLUE_BTN = new Color(0x1565c0);

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JLabel errorLabel;
    private JTextField serverIpField;

    // Admin credentials (in production, these should be stored securely)
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    public AdminLoginPage() {
        setTitle("J Witness - Admin Login");
        setSize(500, 400);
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

        JLabel logo = new JLabel("J Witness - Admin");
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
        JLabel title = new JLabel("Admin Login");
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

        // Server IP Field
        JLabel serverIpLabel = new JLabel("Server IP (or hostname):");
        serverIpLabel.setFont(serverIpLabel.getFont().deriveFont(Font.PLAIN, 14f));
        serverIpLabel.setForeground(new Color(0x424242));
        serverIpLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(serverIpLabel);
        card.add(Box.createVerticalStrut(5));

        serverIpField = new JTextField(20);
        serverIpField.setPreferredSize(new Dimension(300, 32));
        serverIpField.setMaximumSize(new Dimension(300, 32));
        serverIpField.setFont(serverIpField.getFont().deriveFont(Font.PLAIN, 14f));
        serverIpField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xcccccc)),
                new EmptyBorder(6, 10, 6, 10)
        ));
        serverIpField.setAlignmentX(Component.LEFT_ALIGNMENT);
        serverIpField.setText("localhost"); // default
        card.add(serverIpField);
        card.add(Box.createVerticalStrut(20));

        // Username Field
        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setFont(usernameLabel.getFont().deriveFont(Font.PLAIN, 14f));
        usernameLabel.setForeground(new Color(0x424242));
        usernameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(usernameLabel);
        card.add(Box.createVerticalStrut(5));

        usernameField = new JTextField(20);
        usernameField.setPreferredSize(new Dimension(300, 32));
        usernameField.setMaximumSize(new Dimension(300, 32));
        usernameField.setFont(usernameField.getFont().deriveFont(Font.PLAIN, 14f));
        usernameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xcccccc)),
                new EmptyBorder(6, 10, 6, 10)
        ));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(usernameField);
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
        loginBtn.setBackground(BLUE_BTN);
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

        container.add(card);
        return container;
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String serverIp = serverIpField.getText().trim();

        // Clear previous error
        errorLabel.setText(" ");

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please fill in all fields.");
            return;
        }

        // Configure server host for this client (enables remote connections).
        SocketClient.setServerHost(serverIp.isEmpty() ? "localhost" : serverIp);

        if (validateAdminLogin(username, password)) {
            // Create session for concurrent access tracking
            String sessionId = SessionManager.getInstance().createSession(
                UserSession.UserType.ADMIN,
                username, 
                "Admin"
            );
            
            // Set session context in SocketClient
            SocketClient.setSession(sessionId, UserSession.UserType.ADMIN, username, "Admin");

            // Successful login - route to AdminPanel
            SwingUtilities.invokeLater(() -> {
                this.dispose();
                new AdminPanel();
            });
        } else {
            errorLabel.setText("Invalid admin credentials. Please try again.");
        }
    }

    private boolean validateAdminLogin(String username, String password) {
        // Simple validation - in production, use secure authentication
        return ADMIN_USERNAME.equals(username) && ADMIN_PASSWORD.equals(password);
    }
}
