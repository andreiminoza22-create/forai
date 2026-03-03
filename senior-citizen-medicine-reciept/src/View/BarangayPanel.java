package View;

import Network.SocketClient;
import Network.XMLBuilder;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * Barangay Panel - Main interface for barangay users after login.
 * J Witness–style panel: header with nav, summary cards (Total Inventory Stock,
 * Low Stock Items, Expiring Soon, Recent Transactions), and Total Beneficiaries Count
 * with chart placeholder. Uses existing backend (dashboard request) for live stats.
 */
public class BarangayPanel extends JFrame {

    private static final Color HEADER_BG = new Color(0x1e3a5f);
    private static final Color HEADER_ACTIVE_BG = new Color(0x2a4a7a);
    private static final Color HEADER_ACTIVE_UNDERLINE = new Color(0x4dd0e1);
    private static final Color CONTENT_BG = new Color(0xf5f5f5);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color LOW_STOCK_RED = new Color(0xc62828);
    private static final Color EXPIRING_ORANGE = new Color(0xef6c00);

    private JLabel totalStockValue;
    private JLabel lowStockValue;
    private JLabel expiringSoonValue;
    private JPanel expiredMedicinesPanel;
    private JPanel chartPlaceholder;
    private JLabel chartPlaceholderLabel;
    private BeneficiaryChartPanel beneficiaryChartPanel;

    private static final String CARD_DASHBOARD = "dashboard";
    private static final String CARD_INVENTORY = "inventory";
    private static final String CARD_BENEFICIARIES = "beneficiaries";
    private static final String CARD_ARCHIVED = "archived";
    private JPanel contentCards;
    private CardLayout cardLayout;
    private final Map<String, JPanel> navLinkPanels = new HashMap<>();
    private JPanel dashboardContentPanel;
    private InventoryPanel inventoryPanel;
    private BeneficiariesPanel beneficiariesPanel;

    public BarangayPanel() {
        setTitle("J Witness - Barangay Panel");
        setSize(900, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(CONTENT_BG);

        JPanel header = buildHeader();
        add(header, BorderLayout.NORTH);

        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        contentCards.setBackground(CONTENT_BG);
        dashboardContentPanel = buildContent();
        contentCards.add(dashboardContentPanel, CARD_DASHBOARD);
        inventoryPanel = new InventoryPanel();
        contentCards.add(inventoryPanel, CARD_INVENTORY);
        beneficiariesPanel = new BeneficiariesPanel();
        contentCards.add(beneficiariesPanel, CARD_BENEFICIARIES);
        add(contentCards, BorderLayout.CENTER);

        loadDashboardStats();

        setVisible(true);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 12));
        header.setBackground(HEADER_BG);
        header.setPreferredSize(new Dimension(getWidth(), 50));

        JLabel logo = new JLabel("J Witness");
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 18f));

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        nav.setOpaque(false);
        nav.add(createNavLink("Dashboard", true, CARD_DASHBOARD));
        nav.add(createNavLink("Inventory", false, CARD_INVENTORY));
        nav.add(createNavLink("Beneficiaries", false, CARD_BENEFICIARIES));
        nav.add(createNavLink("Archived", false, CARD_ARCHIVED));

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setBackground(new Color(0x424242));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> {
            // Clear session on logout
            SocketClient.clearSession();
            this.dispose();
            new BarangayLoginPage();
        });

        header.add(logo);
        header.add(Box.createHorizontalStrut(40));
        header.add(nav);
        header.add(Box.createHorizontalGlue());
        header.add(logoutBtn);

        return header;
    }

    private void switchToCard(String cardName) {
        if (cardName == null) return;
        boolean isArchived = CARD_ARCHIVED.equals(cardName);
        if (isArchived) {
            cardLayout.show(contentCards, CARD_BENEFICIARIES);
            if (beneficiariesPanel != null) {
                beneficiariesPanel.setSeparatedModeArchived();
            }
            setNavActive("Dashboard", false);
            setNavActive("Inventory", false);
            setNavActive("Beneficiaries", false);
            setNavActive("Archived", true);
            return;
        }
        cardLayout.show(contentCards, cardName);
        boolean isDashboard = CARD_DASHBOARD.equals(cardName);
        boolean isInventory = CARD_INVENTORY.equals(cardName);
        boolean isBeneficiaries = CARD_BENEFICIARIES.equals(cardName);
        setNavActive("Dashboard", isDashboard);
        setNavActive("Inventory", isInventory);
        setNavActive("Beneficiaries", isBeneficiaries);
        setNavActive("Archived", false);
        if (isDashboard) {
            loadDashboardStats();
        }
        if (isInventory && inventoryPanel != null) {
            inventoryPanel.refreshTable();
        }
        if (isBeneficiaries && beneficiariesPanel != null) {
            beneficiariesPanel.setSeparatedModeActive();
        }
    }

    private void setNavActive(String label, boolean active) {
        JPanel wrap = navLinkPanels.get(label);
        if (wrap == null) return;
        wrap.setOpaque(active);
        wrap.setBackground(active ? HEADER_ACTIVE_BG : HEADER_BG);
        Component[] comps = wrap.getComponents();
        if (comps.length > 0 && comps[0] instanceof JLabel) {
            JLabel link = (JLabel) comps[0];
            link.setBorder(active
                    ? BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 3, 0, HEADER_ACTIVE_UNDERLINE),
                            new EmptyBorder(8, 12, 5, 12))
                    : new EmptyBorder(8, 12, 8, 12));
        }
    }

    private JPanel createNavLink(String label, boolean active, String cardName) {
        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        wrap.setOpaque(active);
        wrap.setBackground(active ? HEADER_ACTIVE_BG : HEADER_BG);
        JLabel link = new JLabel(label);
        link.setForeground(Color.WHITE);
        link.setFont(link.getFont().deriveFont(Font.PLAIN, 14f));
        link.setBorder(active
                ? BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 3, 0, HEADER_ACTIVE_UNDERLINE),
                        new EmptyBorder(8, 12, 5, 12))
                : new EmptyBorder(8, 12, 8, 12));
        wrap.add(link);
        navLinkPanels.put(label, wrap);
        if (cardName != null) {
            final String card = cardName;
            link.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    switchToCard(card);
                }
            });
            wrap.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    switchToCard(card);
                }
            });
        }
        return wrap;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(CONTENT_BG);
        content.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel dashTitle = new JLabel("Dashboard");
        dashTitle.setFont(dashTitle.getFont().deriveFont(Font.BOLD, 22f));
        dashTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(dashTitle);
        content.add(Box.createVerticalStrut(20));

        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);
        cards.setOpaque(false);
        cards.add(buildCard("Total Inventory Stock", totalStockValue = new JLabel("— pieces"), null, false, null));
        cards.add(buildCard("Low Stock Items", lowStockValue = new JLabel("—"), LOW_STOCK_RED, true, () -> switchToCard(CARD_INVENTORY)));
        cards.add(buildCard("Expiring Soon", expiringSoonValue = new JLabel("—"), EXPIRING_ORANGE, true, () -> switchToCard(CARD_INVENTORY)));
        expiredMedicinesPanel = new JPanel();
        expiredMedicinesPanel.setLayout(new BoxLayout(expiredMedicinesPanel, BoxLayout.Y_AXIS));
        expiredMedicinesPanel.setOpaque(false);
        JPanel expiredCard = buildCardWithPanel("Expired", expiredMedicinesPanel);
        cards.add(expiredCard);
        content.add(cards);

        content.add(Box.createVerticalStrut(28));

        JLabel beneficiaryTitle = new JLabel("Total Beneficiaries Count");
        beneficiaryTitle.setFont(beneficiaryTitle.getFont().deriveFont(Font.BOLD, 22f));
        beneficiaryTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(beneficiaryTitle);
        content.add(Box.createVerticalStrut(12));

        chartPlaceholder = new JPanel(new BorderLayout());
        chartPlaceholder.setPreferredSize(new Dimension(800, 280));
        chartPlaceholder.setMinimumSize(new Dimension(400, 200));
        chartPlaceholder.setBackground(new Color(0xe0e0e0));
        chartPlaceholder.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xcccccc)),
                new EmptyBorder(10, 10, 10, 10)
        ));
        chartPlaceholderLabel = new JLabel("Beneficiaries over time");
        chartPlaceholderLabel.setForeground(new Color(0x424242));
        chartPlaceholderLabel.setBorder(new EmptyBorder(0, 0, 6, 0));
        chartPlaceholder.add(chartPlaceholderLabel, BorderLayout.NORTH);
        beneficiaryChartPanel = new BeneficiaryChartPanel();
        chartPlaceholder.add(beneficiaryChartPanel, BorderLayout.CENTER);
        chartPlaceholder.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(chartPlaceholder);

        content.add(Box.createVerticalStrut(20));

        return content;
    }

    private JPanel buildCard(String title, JLabel valueLabel, Color valueColor, boolean showIcon, Runnable onCardClick) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xe0e0e0)),
                new EmptyBorder(16, 16, 16, 16)
        ));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.PLAIN, 13f));
        titleLabel.setForeground(new Color(0x424242));
        top.add(titleLabel, BorderLayout.WEST);
        if (showIcon && valueColor != null) {
            JLabel icon = new JLabel(valueColor.equals(LOW_STOCK_RED) ? "⚠" : "📅");
            icon.setFont(icon.getFont().deriveFont(18f));
            icon.setForeground(valueColor);
            top.add(icon, BorderLayout.EAST);
        }
        card.add(top, BorderLayout.NORTH);

        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 20f));
        if (valueColor != null) valueLabel.setForeground(valueColor);
        else valueLabel.setForeground(new Color(0x212121));
        card.add(valueLabel, BorderLayout.CENTER);

        if (onCardClick != null) {
            card.setCursor(new Cursor(Cursor.HAND_CURSOR));
            card.setToolTipText("Click to open Inventory");
            card.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    onCardClick.run();
                }
            });
        }
        return card;
    }

    private JPanel buildCardWithPanel(String title, JPanel inner) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xe0e0e0)),
                new EmptyBorder(16, 16, 16, 16)
        ));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.PLAIN, 13f));
        titleLabel.setForeground(new Color(0x424242));
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(inner, BorderLayout.CENTER);
        return card;
    }

    private void loadDashboardStats() {
        totalStockValue.setText("— pieces");
        lowStockValue.setText("—");
        expiringSoonValue.setText("—");
        expiredMedicinesPanel.removeAll();
        try {
            String xml = SocketClient.sendRequest(XMLBuilder.buildDashboardRequestXML());
            if (xml != null && xml.contains("<dashboard>")) {
                int total = parseIntTag(xml, "totalStock", 0);
                int low = parseIntTag(xml, "lowStockCount", 0);
                int expiring = parseIntTag(xml, "expiringSoonCount", 0);
                int beneficiaries = parseIntTag(xml, "beneficiaryCount", 0);
                List<String> expired = extractAllTags(xml, "expiredMedicine");

                totalStockValue.setText(total + " pieces");
                totalStockValue.setForeground(new Color(0x212121));
                lowStockValue.setText(String.valueOf(low));
                lowStockValue.setForeground(LOW_STOCK_RED);
                expiringSoonValue.setText(String.valueOf(expiring));
                expiringSoonValue.setForeground(EXPIRING_ORANGE);
                if (expired.isEmpty()) {
                    JLabel empty = new JLabel("No expired medicines");
                    empty.setForeground(new Color(0x9e9e9e));
                    expiredMedicinesPanel.add(empty);
                } else {
                    for (String med : expired) {
                        JLabel line = new JLabel("• " + med);
                        line.setForeground(new Color(0xc62828)); // Red color for expired items
                        expiredMedicinesPanel.add(line);
                    }
                }
                updateChartPlaceholderText(beneficiaries);
            }
        } catch (Exception e) {
            totalStockValue.setText("0 pieces");
            lowStockValue.setText("0");
            lowStockValue.setForeground(LOW_STOCK_RED);
            expiringSoonValue.setText("0");
            expiringSoonValue.setForeground(EXPIRING_ORANGE);
            JLabel noData = new JLabel("No expired medicines");
            noData.setForeground(new Color(0x9e9e9e));
            expiredMedicinesPanel.add(noData);
            updateChartPlaceholderText(0);
        }
        expiredMedicinesPanel.revalidate();
        expiredMedicinesPanel.repaint();
    }

    private static int parseIntTag(String xml, String tag, int defaultValue) {
        String v = extractTag(xml, tag);
        if (v == null || v.isEmpty()) return defaultValue;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static String extractTag(String xml, String tag) {
        String startTag = "<" + tag + ">";
        String endTag = "</" + tag + ">";
        int start = xml.indexOf(startTag);
        int end = xml.indexOf(endTag);
        if (start != -1 && end != -1)
            return xml.substring(start + startTag.length(), end);
        return null;
    }

    private static List<String> extractAllTags(String xml, String tag) {
        List<String> list = new ArrayList<>();
        String startTag = "<" + tag + ">";
        String endTag = "</" + tag + ">";
        int from = 0;
        while (true) {
            int start = xml.indexOf(startTag, from);
            int end = xml.indexOf(endTag, from);
            if (start == -1 || end == -1) break;
            list.add(xml.substring(start + startTag.length(), end));
            from = end + endTag.length();
        }
        return list;
    }

    private void updateChartPlaceholderText(int beneficiaryCount) {
        if (chartPlaceholderLabel != null) {
            chartPlaceholderLabel.setText("Beneficiaries — " + beneficiaryCount + " total");
        }
        if (beneficiaryChartPanel != null) {
            beneficiaryChartPanel.setBeneficiaryCount(beneficiaryCount);
        }
    }

    /**
     * Simple bar-style visualization for the total beneficiaries count.
     * Automatically updates whenever loadDashboardStats() refreshes data.
     */
    private static class BeneficiaryChartPanel extends JPanel {

        private int beneficiaryCount;

        public void setBeneficiaryCount(int beneficiaryCount) {
            this.beneficiaryCount = Math.max(0, beneficiaryCount);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int padding = 40;
                int axisLeft = padding;
                int axisBottom = h - padding;
                int axisRight = w - padding;

                // Draw axes
                g2.setColor(new Color(0x757575));
                g2.drawLine(axisLeft, axisBottom, axisRight, axisBottom);
                g2.drawLine(axisLeft, axisBottom, axisLeft, padding);

                // Guard against zero so we still draw something.
                int maxCount = Math.max(beneficiaryCount, 1);
                int barWidth = (int) ((axisRight - axisLeft) * 0.4);
                int barX = axisLeft + ((axisRight - axisLeft) - barWidth) / 2;

                int usableHeight = axisBottom - padding - 10;
                double scale = usableHeight / (double) maxCount;
                int barHeight = (int) Math.round(beneficiaryCount * scale);
                int barY = axisBottom - barHeight;

                g2.setColor(new Color(0x42a5f5));
                g2.fillRoundRect(barX, barY, barWidth, barHeight, 10, 10);

                g2.setColor(new Color(0x212121));
                String label = beneficiaryCount + " beneficiaries";
                FontMetrics fm = g2.getFontMetrics();
                int labelX = barX + (barWidth - fm.stringWidth(label)) / 2;
                int labelY = barY - 8;
                g2.drawString(label, labelX, labelY);
            } finally {
                g2.dispose();
            }
        }
    }
}
