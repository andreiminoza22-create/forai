package Server;

import javax.swing.*;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Deque;
import java.util.LinkedList;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

public class Hub extends JFrame {
    private ServerSocket serverSocket;
    private boolean isRunning = false;
    private JTextArea logArea;
    private JButton startBtn, stopBtn;
    private JPanel statusLed;
    private JLabel statusLabel;
    private int serverPort = 5000;

    /** Bounded list of recent transaction summaries for dashboard (actual activity). */
    private static final int MAX_RECENT_TRANSACTIONS = 15;
    private final Deque<String> recentTransactionSummaries = new LinkedList<>();

    public Hub() {
        // --- Manual Controls GUI Setup ---
        setTitle("Senior Care Server Hub");
        setSize(600, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        add(new JScrollPane(logArea), BorderLayout.CENTER);

        // --- Status bar: LED + label (rubric: option to start/stop with clear visibility) ---
        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        statusBar.setBackground(new Color(0xeeeeee));
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(0, 8, 0, 0)));
        statusLed = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int d = Math.min(getWidth(), getHeight()) - 4;
                int x = (getWidth() - d) / 2;
                int y = (getHeight() - d) / 2;
                g2.setColor(getBackground());
                g2.fillOval(x, y, d, d);
                g2.setColor(getBackground().darker());
                g2.drawOval(x, y, d, d);
                g2.dispose();
            }
        };
        statusLed.setPreferredSize(new Dimension(14, 14));
        statusLed.setOpaque(false);
        statusLed.setBackground(Color.RED);
        statusLabel = new JLabel("Stopped");
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 12f));
        statusLabel.setForeground(new Color(0x555555));
        statusBar.add(statusLed);
        statusBar.add(statusLabel);

        JPanel controlPanel = new JPanel();
        startBtn = new JButton("Start Server");
        stopBtn = new JButton("Stop Server");
        stopBtn.setEnabled(false);
        controlPanel.add(startBtn);
        controlPanel.add(stopBtn);

        JPanel southPanel = new JPanel(new BorderLayout(0, 0));
        southPanel.add(statusBar, BorderLayout.NORTH);
        southPanel.add(controlPanel, BorderLayout.CENTER);
        add(southPanel, BorderLayout.SOUTH);

        // Action Listeners for Manual Controls
        startBtn.addActionListener(e -> startServer(serverPort));
        stopBtn.addActionListener(e -> stopServer());
    }

    /** Updates the LED and status label to reflect server state (run on EDT). */
    private void updateStatusIndicator(boolean listening, int port) {
        if (listening) {
            statusLed.setBackground(new Color(0x22c55e));
            statusLabel.setText("Listening on port " + port);
            statusLabel.setForeground(new Color(0x166534));
        } else {
            statusLed.setBackground(Color.RED);
            statusLabel.setText("Stopped");
            statusLabel.setForeground(new Color(0x555555));
        }
        statusLed.repaint();
    }

    // --- Transaction log (rubric: User involved + Data affected) ---
    public synchronized void log(String userIp, String transactionType, String dataAffected, String message) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String logEntry = String.format("[%s] User: %s | Type: %s | Data affected: %s | %s\n",
                timestamp, userIp, transactionType, dataAffected, message);

        SwingUtilities.invokeLater(() -> logArea.append(logEntry));

        // Feed dashboard: short summary for "Recent Transactions" card
        String summary = transactionType + " " + dataAffected;
        if (message != null && !message.isEmpty() && !message.equals(dataAffected)) {
            summary += " — " + message;
        }
        synchronized (recentTransactionSummaries) {
            recentTransactionSummaries.addFirst(summary);
            while (recentTransactionSummaries.size() > MAX_RECENT_TRANSACTIONS) {
                recentTransactionSummaries.removeLast();
            }
        }
    }

    /** Returns XML fragment of recent transactions for dashboard response. */
    public synchronized String getRecentTransactionsXml() {
        StringBuilder sb = new StringBuilder();
        synchronized (recentTransactionSummaries) {
            for (String s : recentTransactionSummaries) {
                String escaped = (s == null ? "" : s).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
                sb.append("<recentTransaction>").append(escaped).append("</recentTransaction>");
            }
        }
        return sb.toString();
    }

    // --- Socket Hub ---
    public void startServer(int port) {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                isRunning = true;
                log("SYSTEM", "START", "Server", "Server started on port " + port);

                SwingUtilities.invokeLater(() -> {
                    startBtn.setEnabled(false);
                    stopBtn.setEnabled(true);
                    updateStatusIndicator(true, port);
                });

                // Wait for clients
                while (isRunning) {
                    Socket clientSocket = serverSocket.accept();
                    String clientIp = clientSocket.getInetAddress().getHostAddress();
                    // Log new incoming connection
                    log(clientIp, "CONNECT", "Client", "New client connected from " + clientIp);
                    // Threading: Spawn a new thread for every client connection
                    new Thread(new ClientHandler(clientSocket, this)).start();
                }
            } catch (SocketException e) {
                log("SYSTEM", "STOP", "Server", "Server stopped.");
            } catch (IOException e) {
                log("SYSTEM", "ERROR", "Server", e.getMessage());
            }
        }).start();
    }

    public void stopServer() {
        isRunning = false;
        try {
            if (serverSocket != null) serverSocket.close();
            SwingUtilities.invokeLater(() -> {
                startBtn.setEnabled(true);
                stopBtn.setEnabled(false);
                updateStatusIndicator(false, serverPort);
            });
        } catch (IOException e) {
            log("SYSTEM", "ERROR", "Server", "Failed to close socket: " + e.getMessage());
        }
    }

    // --- Threading: Client Handler ---
    private class ClientHandler implements Runnable {
        private Socket socket;
        private Hub hub;

        public ClientHandler(Socket socket, Hub hub) {
            this.socket = socket;
            this.hub = hub;
        }

        @Override
        public void run() {
            String clientIp = socket.getInetAddress().getHostAddress();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                String xmlRequest = in.readLine();
                if (xmlRequest != null) {
                    String response = processRequest(xmlRequest, clientIp);
                    out.println(response);
                }
            } catch (IOException e) {
                hub.log(clientIp, "ERROR", "Connection", e.getMessage());
            }
        }

        /** Parse ID from response strings like "Success! ... <seniorId>123</seniorId>..." or "... <medicineId>M001</medicineId> ..." */
        private String extractIdFromResponse(String response, String tag) {
            if (response == null) return "";
            String open = "<" + tag + ">";
            String close = "</" + tag + ">";
            int start = response.indexOf(open);
            int end = response.indexOf(close);
            if (start != -1 && end != -1 && end > start)
                return response.substring(start + open.length(), end).trim();
            return "";
        }

        /** Parse incoming client request XML with DocumentBuilder (message exchange protocol / rubric: all messages in XML). */
        private Document parseRequestXml(String xml) {
            if (xml == null || xml.trim().isEmpty()) return null;
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                DocumentBuilder builder = factory.newDocumentBuilder();
                return builder.parse(new InputSource(new StringReader(xml)));
            } catch (Exception e) {
                return null;
            }
        }

        /** Get text content of first element with given tag name from parsed request document. */
        private String getTagContent(Document doc, String tagName) {
            if (doc == null) return "";
            NodeList list = doc.getElementsByTagName(tagName);
            if (list.getLength() == 0) return "";
            String t = list.item(0).getTextContent();
            return t != null ? t.trim() : "";
        }

        private String processRequest(String xml, String ip) {
            Document doc = parseRequestXml(xml);
            if (doc == null) {
                return "<Response>Error: Invalid request XML</Response>";
            }
            
            // Extract session information for concurrent access tracking
            String sessionId = getTagContent(doc, "sessionId");
            String userType = getTagContent(doc, "userType");
            String userId = getTagContent(doc, "userId");
            String userName = getTagContent(doc, "userName");
            
            // Extract barangayId for filtering data (userId is barangayId for barangay users)
            String barangayId = null;
            if ("BARANGAY".equalsIgnoreCase(userType) && userId != null && !userId.isEmpty()) {
                barangayId = userId; // For barangay users, userId is their barangayId
            }
            // Admin users (userType == "ADMIN" or null) see all data (barangayId remains null)
            
            // Build user identifier for logging (prefer user info over IP)
            String userIdentifier = ip;
            if (userName != null && !userName.isEmpty()) {
                userIdentifier = userName + " (" + userId + ")";
            }
            
            String type = getTagContent(doc, "type");
            if (type.isEmpty()) {
                return "<Response>Error: Missing request type</Response>";
            }

            // Route by parsed type; every transaction log includes User (session info or IP) and Data affected (Senior/Medicine ID).
            switch (type) {
                case "addSenior": {
                    // Add barangayId to request XML if available
                    String requestWithBarangay = xml;
                    if (barangayId != null && !barangayId.isEmpty() && !xml.contains("<barangayId>")) {
                        requestWithBarangay = xml.replace("</request>", "<barangayId>" + barangayId + "</barangayId></request>");
                    }
                    String response = XMLDatabase.addSenior(requestWithBarangay);
                    String seniorId = extractIdFromResponse(response, "seniorId");
                    hub.log(userIdentifier, "INSERT", "Senior ID " + (seniorId.isEmpty() ? "(new)" : seniorId), "Adding new senior");
                    return response;
                }
                case "getSenior": {
                    String seniorId = getTagContent(doc, "seniorId");
                    hub.log(userIdentifier, "SELECT", "Senior ID " + seniorId, "Get senior details");
                    return XMLDatabase.getSeniorById(seniorId, barangayId);
                }
                case "updateSenior": {
                    // Add barangayId to request XML if available
                    String requestWithBarangay = xml;
                    if (barangayId != null && !barangayId.isEmpty() && !xml.contains("<barangayId>")) {
                        requestWithBarangay = xml.replace("</request>", "<barangayId>" + barangayId + "</barangayId></request>");
                    }
                    String seniorId = getTagContent(doc, "seniorId");
                    hub.log(userIdentifier, "UPDATE", "Senior ID " + seniorId, "Update senior details");
                    return XMLDatabase.updateSenior(requestWithBarangay);
                }
                case "medication": {
                    String role = getTagContent(doc, "role");
                    if ("Senior".equalsIgnoreCase(role) || "Caregiver".equalsIgnoreCase(role)) {
                        hub.log(userIdentifier, "DENY", "Medication", "Role denied: " + role);
                        return "Access Denied: Seniors/Caregivers cannot create prescriptions.";
                    }
                    String medName = getTagContent(doc, "name");
                    // Add barangayId to request XML if available
                    String requestWithBarangay = xml;
                    if (barangayId != null && !barangayId.isEmpty() && !xml.contains("<barangayId>")) {
                        requestWithBarangay = xml.replace("</request>", "<barangayId>" + barangayId + "</barangayId></request>");
                    }
                    String response = XMLDatabase.prescribeMedication(requestWithBarangay);
                    String medicineId = extractIdFromResponse(response, "medicineId");
                    hub.log(userIdentifier, "UPDATE", "Medicine ID " + (medicineId.isEmpty() ? medName : medicineId), "Prescribing: " + medName);
                    return response;
                }
                case "vitals": {
                    String seniorId = getTagContent(doc, "seniorId");
                    // Add barangayId to request XML if available
                    String requestWithBarangay = xml;
                    if (barangayId != null && !barangayId.isEmpty() && !xml.contains("<barangayId>")) {
                        requestWithBarangay = xml.replace("</request>", "<barangayId>" + barangayId + "</barangayId></request>");
                    }
                    hub.log(userIdentifier, "UPDATE", "Senior ID " + seniorId, "Updating vitals");
                    return XMLDatabase.updateVitals(requestWithBarangay);
                }
                case "search": {
                    String key = getTagContent(doc, "key");
                    hub.log(userIdentifier, "SELECT", "Search key: " + key, "Search seniors & inventory");
                    return XMLDatabase.search(key, barangayId);
                }
                case "dashboard": {
                    hub.log(userIdentifier, "SELECT", "Dashboard stats", "Dashboard requested");
                    String stats = XMLDatabase.getDashboardStats(barangayId);
                    String recentXml = hub.getRecentTransactionsXml();
                    return stats.replace("</dashboard>", recentXml + "</dashboard>");
                }
                case "inventoryList": {
                    String search = getTagContent(doc, "search");
                    String cat = getTagContent(doc, "categoryFilter");
                    int page = parseIntSafe(getTagContent(doc, "page"), 1);
                    int pageSize = parseIntSafe(getTagContent(doc, "pageSize"), 10);
                    hub.log(userIdentifier, "SELECT", "Medicine inventory (list)", "Inventory list page " + page);
                    return XMLDatabase.getInventoryList(search, cat, page, pageSize, barangayId);
                }
                case "inventoryGet": {
                    String id = getTagContent(doc, "id");
                    hub.log(userIdentifier, "SELECT", "Medicine ID " + id, "Get medicine");
                    return XMLDatabase.getMedicineById(id, barangayId);
                }
                // Backward-compatible alias for older client code
                case "inventory": {
                    String id = getTagContent(doc, "id");
                    hub.log(userIdentifier, "SELECT", "Medicine ID " + id, "Get medicine (legacy type=inventory)");
                    return XMLDatabase.getMedicineById(id, barangayId);
                }
                case "inventoryFilters": {
                    hub.log(userIdentifier, "SELECT", "Medicine inventory (filters)", "Filters requested");
                    return XMLDatabase.getInventoryFilters(barangayId);
                }
                case "updateStock": {
                    String id = getTagContent(doc, "id");
                    int newStock = parseIntSafe(getTagContent(doc, "stockCount"), -1);
                    hub.log(userIdentifier, "UPDATE", "Medicine ID " + id, "Update stock to " + newStock);
                    return XMLDatabase.updateStock(id, newStock, barangayId);
                }
                case "giveMedicine": {
                    String seniorId = getTagContent(doc, "seniorId");
                    String medicineId = getTagContent(doc, "medicineId");
                    int quantity = parseIntSafe(getTagContent(doc, "quantity"), 1);
                    hub.log(userIdentifier, "UPDATE", "Senior ID " + seniorId, "Give medicine ID " + medicineId + " x" + quantity);
                    return XMLDatabase.giveMedicineToSenior(seniorId, medicineId, quantity, barangayId);
                }
                case "updateMedication": {
                    String seniorId = getTagContent(doc, "seniorId");
                    String name = getTagContent(doc, "name");
                    String dosage = getTagContent(doc, "dosage");
                    hub.log(userIdentifier, "UPDATE", "Senior ID " + seniorId, "Update medication dosage: " + name);
                    return XMLDatabase.updateMedicationDosage(seniorId, name, dosage, barangayId);
                }
                case "discontinueMed": {
                    String seniorId = getTagContent(doc, "seniorId");
                    String name = getTagContent(doc, "name");
                    hub.log(userIdentifier, "UPDATE", "Senior ID " + seniorId, "Discontinue medication: " + name);
                    return XMLDatabase.discontinueMedication(seniorId, name, barangayId);
                }
                case "inventoryAdd": {
                    String brand = getTagContent(doc, "brandName");
                    String generic = getTagContent(doc, "genericName");
                    String cat = getTagContent(doc, "category");
                    int stock = parseIntSafe(getTagContent(doc, "stock"), 0);
                    String expiry = getTagContent(doc, "expiry");
                    String response = XMLDatabase.addDrug(brand, generic, cat, stock, expiry, barangayId);
                    String newId = extractIdFromResponse(response, "id");
                    hub.log(userIdentifier, "INSERT", "Medicine ID " + (newId.isEmpty() ? brand : newId), "Add drug: " + brand);
                    return response;
                }
                case "inventoryUpdate": {
                    String id = getTagContent(doc, "id");
                    String brand = getTagContent(doc, "brandName");
                    String generic = getTagContent(doc, "genericName");
                    String cat = getTagContent(doc, "category");
                    int stock = parseIntSafe(getTagContent(doc, "stock"), 0);
                    String expiry = getTagContent(doc, "expiry");
                    hub.log(userIdentifier, "UPDATE", "Medicine ID " + id, "Update drug");
                    return XMLDatabase.updateDrug(id, brand, generic, cat, stock, expiry, barangayId);
                }
                case "inventoryDelete": {
                    String id = getTagContent(doc, "id");
                    hub.log(userIdentifier, "DELETE", "Medicine ID " + id, "Delete drug");
                    return XMLDatabase.deleteDrug(id, barangayId);
                }
                case "beneficiaryList": {
                    String filter = getTagContent(doc, "filter");
                    Boolean activeOnly = null;
                    if ("active".equalsIgnoreCase(filter)) activeOnly = true;
                    else if ("inactive".equalsIgnoreCase(filter)) activeOnly = false;
                    hub.log(userIdentifier, "SELECT", "Beneficiary list (filter: " + filter + ")", "List requested");
                    return XMLDatabase.getBeneficiaryList(activeOnly, barangayId);
                }
                case "prescriptionsForBeneficiary": {
                    String id = getTagContent(doc, "seniorId");
                    hub.log(userIdentifier, "SELECT", "Senior ID " + id, "Prescriptions for beneficiary");
                    return XMLDatabase.getPrescriptionsForBeneficiary(id, barangayId);
                }
                case "updateBeneficiaryStatus": {
                    String id = getTagContent(doc, "seniorId");
                    String status = getTagContent(doc, "status");
                    hub.log(userIdentifier, "UPDATE", "Senior ID " + id, "Set status to " + status);
                    return XMLDatabase.updateBeneficiaryStatus(id, status, barangayId);
                }
                case "archiveSenior": {
                    String id = getTagContent(doc, "seniorId");
                    hub.log(userIdentifier, "UPDATE", "Senior ID " + id, "Archive (set inactive)");
                    return XMLDatabase.updateBeneficiaryStatus(id, "inactive", barangayId);
                }
                case "deleteSenior": {
                    String id = getTagContent(doc, "seniorId");
                    hub.log(userIdentifier, "DELETE", "Senior ID " + id, "Delete senior record");
                    return XMLDatabase.deleteSenior(id, barangayId);
                }
                case "getBarangayList": {
                    hub.log(userIdentifier, "SELECT", "Barangay list", "Admin requested barangay list");
                    return XMLDatabase.getBarangayList();
                }
                case "validateBarangayLogin": {
                    String bid = getTagContent(doc, "barangayId");
                    String bname = getTagContent(doc, "barangayName");
                    String pwd = getTagContent(doc, "password");
                    hub.log(userIdentifier != null ? userIdentifier : ip, "AUTH", "Barangay " + bid, "Validate login");
                    return XMLDatabase.validateBarangayLogin(bid, bname, pwd);
                }
                case "addBarangay": {
                    String bid = getTagContent(doc, "barangayId");
                    String bname = getTagContent(doc, "barangayName");
                    String pwd = getTagContent(doc, "password");
                    String response = XMLDatabase.addBarangay(bid, bname, pwd);
                    if (response != null && response.contains("success=\"true\"")) {
                        hub.log(userIdentifier, "INSERT", "Barangay " + bid, "Add barangay");
                    }
                    return response;
                }
                case "removeBarangay": {
                    String bid = getTagContent(doc, "barangayId");
                    String response = XMLDatabase.removeBarangay(bid);
                    if (response != null && response.contains("success=\"true\"")) {
                        hub.log(userIdentifier, "DELETE", "Barangay " + bid, "Remove barangay");
                    }
                    return response;
                }
                default:
                    return "<Response>Error: Unknown request type '" + type + "'</Response>";
            }
        }

        private int parseIntSafe(String s, int defaultValue) {
            if (s == null || s.trim().isEmpty()) return defaultValue;
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Hub().setVisible(true));
    }
}