package Controller;

import Network.SocketClient;
import Network.XMLBuilder;
import Utils.Validator;

/*
 * Controller class for handling vital sign operations.
 * Now includes validation and role-based security enforcement.
 */
public class VitalsController {

    public static String sendVitals(double bodyTemp, int heartRate, int respRate, int systolic, int diastolic, String role) {
        return sendVitals(bodyTemp, heartRate, respRate, systolic, diastolic, role, null);
    }

    public static String sendVitals(double bodyTemp, int heartRate, int respRate, int systolic, int diastolic, String role, String beneficiaryId) {

        // Requirement 4.C: Pharmacists are restricted from modifying health logs
        if (role.equalsIgnoreCase("Pharmacist")) {
            return "Access Denied: Pharmacists cannot modify health logs.";
        }

        // Requirement 4.A: Heart Rate must be between 30 and 220 BPM
        if (!Validator.validHeartRate(heartRate)) {
            return "Invalid Heart Rate: Must be between 30 and 220 BPM.";
        }

        // Requirement 4.A: Values cannot be negative or physically impossible
        if (bodyTemp < 30 || bodyTemp > 45 || respRate <= 0 || respRate > 60 || systolic <= 0 || diastolic <= 0) {
            return "Invalid Input: Vital signs must be within valid ranges.";
        }

        // Convert values into XML request including the role for server-side verification
        String xml = XMLBuilder.buildVitalsXML(bodyTemp, heartRate, respRate, systolic, diastolic, role, beneficiaryId);

        // Send XML to server and return server response
        return SocketClient.sendRequest(xml);
    }
}