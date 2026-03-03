package View;

import javax.swing.*;

import Controller.SeniorController;
import Controller.MedicationController;
import Models.Senior;
import java.awt.GridLayout;

public class AddSeniorForm {

    public AddSeniorForm() { // Fixed: Changed from main() to constructor

        JFrame frame = new JFrame("Add Senior");

        JTextField name = new JTextField(15);
        JTextField age = new JTextField(5);
        JTextField address = new JTextField(15);
        JTextField medicalHistory = new JTextField(15);
        JTextField phone = new JTextField(15);
        JTextField emergencyName = new JTextField(15);
        JTextField emergencyPhone = new JTextField(15);

        // Optional initial prescription fields
        JTextField rxName = new JTextField(15);
        JTextField rxDosage = new JTextField(15);
        JTextField rxFrequency = new JTextField(15);

        JButton submit = new JButton("Submit");

        // Added GridLayout to make the form look neat
        JPanel panel = new JPanel(new GridLayout(11, 2, 5, 5));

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

        panel.add(new JLabel("Prescription Name (optional):"));
        panel.add(rxName);
        panel.add(new JLabel("Prescription Dosage:"));
        panel.add(rxDosage);
        panel.add(new JLabel("Prescription Frequency:"));
        panel.add(rxFrequency);

        panel.add(new JLabel("")); panel.add(submit); // Spacer

        frame.add(panel);
        frame.setSize(450, 380);
        frame.setVisible(true);
        // Fixed: DISPOSE_ON_CLOSE ensures only this window closes, not the BarangayPanel
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        submit.addActionListener(e -> {
            try {
                // Fixed: Now captures all Senior data
                Senior s = new Senior(
                        name.getText(),
                        Integer.parseInt(age.getText()),
                        address.getText(),
                        medicalHistory.getText(),
                        phone.getText(),
                        emergencyName.getText(),
                        emergencyPhone.getText()
                );

                String response = SeniorController.addSenior(s);

                StringBuilder fullMessage = new StringBuilder(response != null ? response : "");

                if (response != null && response.contains("Success")) {
                    String seniorId = extractTag(response, "seniorId");

                    String prescName = rxName.getText().trim();
                    String prescDosage = rxDosage.getText().trim();
                    String prescFreq = rxFrequency.getText().trim();

                    if (seniorId != null && !seniorId.isEmpty()
                            && !prescName.isEmpty() && !prescDosage.isEmpty()) {
                        // Encode frequency into dosage text so it is visible in the dosage field.
                        String combinedDosage = prescDosage;
                        if (!prescFreq.isEmpty()) {
                            combinedDosage = combinedDosage + " (" + prescFreq + ")";
                        }
                        String rxResponse = MedicationController.changeDosage(
                                seniorId,
                                prescName,
                                combinedDosage,
                                "Doctor"
                        );
                        if (rxResponse != null && !rxResponse.isEmpty()) {
                            fullMessage.append("\n").append(rxResponse);
                        }
                    }

                    JOptionPane.showMessageDialog(frame, fullMessage.toString());
                    frame.dispose(); // Close form upon success
                } else {
                    JOptionPane.showMessageDialog(frame, fullMessage.toString());
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Error: Please enter a valid numerical age.");
            }
        });
    }

    private static String extractTag(String xml, String tag) {
        if (xml == null) return null;
        String startTag = "<" + tag + ">";
        String endTag = "</" + tag + ">";
        int start = xml.indexOf(startTag);
        int end = xml.indexOf(endTag);
        if (start != -1 && end != -1 && end > start) {
            return xml.substring(start + startTag.length(), end).trim();
        }
        return null;
    }
}