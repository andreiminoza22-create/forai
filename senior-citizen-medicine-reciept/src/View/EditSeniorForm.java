package View;

import javax.swing.*;
import Controller.SeniorController;
import java.awt.GridLayout;

public class EditSeniorForm {

    private String seniorId;
    private JTextField name;
    private JTextField age;
    private JTextField address;
    private JTextField medicalHistory;
    private JTextField phone;
    private JTextField emergencyName;
    private JTextField emergencyPhone;
    private JFrame frame;

    public EditSeniorForm(String seniorId) {
        this.seniorId = seniorId;
        
        frame = new JFrame("Edit Senior");
        
        name = new JTextField(15);
        age = new JTextField(5);
        address = new JTextField(15);
        medicalHistory = new JTextField(15);
        phone = new JTextField(15);
        emergencyName = new JTextField(15);
        emergencyPhone = new JTextField(15);
        
        JButton submit = new JButton("Update");
        JButton cancel = new JButton("Cancel");
        
        JPanel panel = new JPanel(new GridLayout(9, 2, 5, 5));
        
        panel.add(new JLabel("Name:"));
        panel.add(name);
        panel.add(new JLabel("Age:"));
        panel.add(age);
        panel.add(new JLabel("Address:"));
        panel.add(address);
        panel.add(new JLabel("Medical History:"));
        panel.add(medicalHistory);
        panel.add(new JLabel("Phone Number:"));
        panel.add(phone);
        panel.add(new JLabel("Emergency Contact Name:"));
        panel.add(emergencyName);
        panel.add(new JLabel("Emergency Contact Phone:"));
        panel.add(emergencyPhone);
        
        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 5, 5));
        buttonPanel.add(submit);
        buttonPanel.add(cancel);
        panel.add(new JLabel("")); 
        panel.add(buttonPanel);
        
        frame.add(panel);
        frame.setSize(450, 350);
        frame.setVisible(true);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        
        // Load existing data
        loadSeniorData();
        
        submit.addActionListener(e -> {
            try {
                String response = SeniorController.updateSenior(
                    seniorId,
                    name.getText(),
                    age.getText(),
                    address.getText(),
                    medicalHistory.getText(),
                    phone.getText(),
                    emergencyName.getText(),
                    emergencyPhone.getText()
                );
                
                if (response != null && response.contains("success=\"true\"")) {
                    JOptionPane.showMessageDialog(frame, "Senior details updated successfully!");
                    frame.dispose();
                } else {
                    String errorMsg = extractMessage(response);
                    JOptionPane.showMessageDialog(frame, errorMsg != null ? errorMsg : "Failed to update senior details.");
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Error: Please enter a valid numerical age.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Error: " + ex.getMessage());
            }
        });
        
        cancel.addActionListener(e -> frame.dispose());
    }
    
    private void loadSeniorData() {
        try {
            String response = SeniorController.getSeniorById(seniorId);
            if (response != null && response.contains("success=\"true\"")) {
                name.setText(extractTag(response, "name"));
                age.setText(extractTag(response, "age"));
                address.setText(extractTag(response, "address"));
                medicalHistory.setText(extractTag(response, "medicalHistory"));
                phone.setText(extractTag(response, "phoneNumber"));
                emergencyName.setText(extractTag(response, "emergencyContactName"));
                emergencyPhone.setText(extractTag(response, "emergencyContact"));
            } else {
                String errorMsg = extractMessage(response);
                JOptionPane.showMessageDialog(frame, errorMsg != null ? errorMsg : "Failed to load senior data.");
                frame.dispose();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(frame, "Error loading senior data: " + e.getMessage());
            frame.dispose();
        }
    }
    
    private static String extractTag(String xml, String tag) {
        if (xml == null) return "";
        String startTag = "<" + tag + ">";
        String endTag = "</" + tag + ">";
        int start = xml.indexOf(startTag);
        int end = xml.indexOf(endTag);
        if (start != -1 && end != -1 && end > start) {
            String value = xml.substring(start + startTag.length(), end).trim();
            return value.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'");
        }
        return "";
    }
    
    private static String extractMessage(String xml) {
        if (xml == null) return null;
        String startTag = "<message>";
        String endTag = "</message>";
        int start = xml.indexOf(startTag);
        int end = xml.indexOf(endTag);
        if (start != -1 && end != -1 && end > start) {
            return xml.substring(start + startTag.length(), end).trim();
        }
        return null;
    }
}
