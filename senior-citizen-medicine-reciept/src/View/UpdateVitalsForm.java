package View;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import Controller.VitalsController;
import Utils.Validator;

/*
 * This form allows nurses or seniors to log vital signs.
 *
 * Updated to support Role-Based Access Control and
 * improved error handling.
 */
public class UpdateVitalsForm {

    public UpdateVitalsForm() {
        this(null, null, null);
    }

    /**
     * Opens the form for a specific beneficiary (e.g. when editing from the Beneficiaries table).
     */
    public UpdateVitalsForm(String beneficiaryId, String beneficiaryName) {
        this(beneficiaryId, beneficiaryName, null);
    }

    /**
     * Opens the form for a specific beneficiary with an optional callback on success.
     */
    public UpdateVitalsForm(String beneficiaryId, String beneficiaryName, Runnable onSuccess) {
        JFrame frame = new JFrame(beneficiaryId != null ? "Update Vitals — " + (beneficiaryName != null ? beneficiaryName : beneficiaryId) : "Update Vitals");

        JTextField bodyTempField = new JTextField(5);
        JTextField heartRateField = new JTextField(5);
        JTextField respRateField = new JTextField(5);
        JTextField bloodPressureField = new JTextField(8);

        // In a real application, this would come from a login session
        String userRole = "Senior";

        JButton submit = new JButton("Submit");

        JPanel panel = new JPanel(new GridLayout(5, 2, 8, 8));
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));

        panel.add(new JLabel("Body Temperature (°C):"));
        panel.add(bodyTempField);
        panel.add(new JLabel("Heart Rate (BPM):"));
        panel.add(heartRateField);
        panel.add(new JLabel("Respiration Rate (/min):"));
        panel.add(respRateField);
        panel.add(new JLabel("Blood Pressure (e.g. 120/80):"));
        panel.add(bloodPressureField);
        panel.add(new JLabel());
        panel.add(submit);

        submit.addActionListener(e -> {
            try {
                double bodyTemp = Double.parseDouble(bodyTempField.getText().trim());
                int heartRate = Integer.parseInt(heartRateField.getText().trim());
                int respRate = Integer.parseInt(respRateField.getText().trim());
                String bpStr = bloodPressureField.getText().trim();
                String[] bpParts = bpStr.split("/");
                if (bpParts.length != 2) {
                    JOptionPane.showMessageDialog(frame, "Blood pressure must be in format systolic/diastolic (e.g. 120/80).");
                    return;
                }
                int systolic = Integer.parseInt(bpParts[0].trim());
                int diastolic = Integer.parseInt(bpParts[1].trim());

                // Requirement 4.B: Red Alert logic for dangerously high blood pressure
                if (systolic > 180) {
                    JOptionPane.showMessageDialog(frame,
                            "⚠ RED ALERT: Critical Blood Pressure Detected!",
                            "CRITICAL ALERT",
                            JOptionPane.ERROR_MESSAGE);
                }

                // Requirement 4.C: Pass the role to the controller for security verification
                String response = VitalsController.sendVitals(
                        bodyTemp,
                        heartRate,
                        respRate,
                        systolic,
                        diastolic,
                        userRole,
                        beneficiaryId
                );

                JOptionPane.showMessageDialog(frame, response);
                if (response != null && response.contains("successfully") && !response.contains("Error:") && onSuccess != null) {
                    onSuccess.run();
                }

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Please enter valid numeric values.");
            }
        });

        frame.setLayout(new BorderLayout());
        frame.add(panel, BorderLayout.NORTH);
        frame.setSize(380, 220);
        frame.setVisible(true);
    }
}