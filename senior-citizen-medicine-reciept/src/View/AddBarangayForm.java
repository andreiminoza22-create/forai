package View;

import javax.swing.*;
import java.awt.GridLayout;
import Controller.BarangayController;

public class AddBarangayForm {

    private JFrame frame;
    private AdminPanel adminPanel;
    private JTextField barangayIdField;
    private JTextField barangayNameField;
    private JPasswordField passwordField;

    public AddBarangayForm(AdminPanel adminPanel) {
        this.adminPanel = adminPanel;
        
        frame = new JFrame("Add Barangay");
        
        barangayIdField = new JTextField(15);
        barangayNameField = new JTextField(15);
        passwordField = new JPasswordField(15);
        
        JButton submit = new JButton("Add");
        JButton cancel = new JButton("Cancel");
        
        JPanel panel = new JPanel(new GridLayout(5, 2, 5, 5));
        
        panel.add(new JLabel("Barangay ID:"));
        panel.add(barangayIdField);
        panel.add(new JLabel("Barangay Name:"));
        panel.add(barangayNameField);
        panel.add(new JLabel("Password:"));
        panel.add(passwordField);
        
        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 5, 5));
        buttonPanel.add(submit);
        buttonPanel.add(cancel);
        panel.add(new JLabel(""));
        panel.add(buttonPanel);
        
        frame.add(panel);
        frame.setSize(400, 250);
        frame.setLocationRelativeTo(adminPanel);
        frame.setVisible(true);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        
        submit.addActionListener(e -> {
            String barangayId = barangayIdField.getText().trim();
            String barangayName = barangayNameField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();
            
            if (barangayId.isEmpty() || barangayName.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Please fill in all fields.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (BarangayController.addBarangay(barangayId, barangayName, password)) {
                JOptionPane.showMessageDialog(frame, "Barangay added successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                frame.dispose();
                if (adminPanel != null) {
                    adminPanel.loadApplications();
                }
            } else {
                JOptionPane.showMessageDialog(frame, BarangayController.getLastMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancel.addActionListener(e -> frame.dispose());
    }
}
