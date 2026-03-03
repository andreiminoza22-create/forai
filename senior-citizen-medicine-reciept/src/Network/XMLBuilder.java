package Network;

import Models.Senior;
import Models.UserSession;

/**
 * Utility class to build XML strings for client-server communication.
 * Updated to support role-based transactions, user sessions, and concurrent access.
 * All requests automatically include user session context when available.
 */
public class XMLBuilder {

    /**
     * Wrap request XML with session context if available.
     */
    private static String wrapWithSession(String requestXml) {
        String sessionId = SocketClient.getCurrentSessionId();
        String userType = SocketClient.getCurrentUserType() != null ? 
            SocketClient.getCurrentUserType().toString() : "";
        String userId = SocketClient.getCurrentUserId() != null ? 
            SocketClient.getCurrentUserId() : "";
        String userName = SocketClient.getCurrentUserName() != null ? 
            SocketClient.getCurrentUserName() : "";

        if (sessionId != null && !sessionId.isEmpty()) {
            // Extract inner content between <request> tags
            String innerContent = requestXml;
            if (requestXml.startsWith("<request>") && requestXml.endsWith("</request>")) {
                innerContent = requestXml.substring(9, requestXml.length() - 10);
            }
            return "<request>" +
                    "<sessionId>" + escapeXml(sessionId) + "</sessionId>" +
                    "<userType>" + escapeXml(userType) + "</userType>" +
                    "<userId>" + escapeXml(userId) + "</userId>" +
                    "<userName>" + escapeXml(userName) + "</userName>" +
                    innerContent +
                    "</request>";
        }
        return requestXml;
    }

    public static String buildAddSeniorXML(Senior s) {
        String requestXml = "<request>" +
                "<type>addSenior</type>" +
                "<name>" + escapeXml(s.getSeniorName() != null ? s.getSeniorName() : "") + "</name>" +
                "<age>" + s.getAge() + "</age>" +
                "<address>" + escapeXml(s.getAddress() != null ? s.getAddress() : "") + "</address>" +
                "<medicalHistory>" + escapeXml(s.getMedicalHistory() != null ? s.getMedicalHistory() : "") + "</medicalHistory>" +
                "<phoneNumber>" + escapeXml(s.getPhoneNumber() != null ? s.getPhoneNumber() : "") + "</phoneNumber>" +
                "<emergencyContactName>" + escapeXml(s.getEmergencyContactName() != null ? s.getEmergencyContactName() : "") + "</emergencyContactName>" +
                "<emergencyContact>" + escapeXml(s.getEmergencyContact() != null ? s.getEmergencyContact() : "") + "</emergencyContact>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildMedicationXML(String n, String d, String f, String i, String role) {
        return "<transaction>" +
                "<role>" + role + "</role>" +
                "<request>" +
                "<type>medication</type>" +
                "<name>" + n + "</name>" +
                "<dosage>" + d + "</dosage>" +
                "<frequency>" + f + "</frequency>" +
                "<instructions>" + i + "</instructions>" +
                "</request>" +
                "</transaction>";
    }


    public static String buildVitalsXML(double bodyTemp, int heartRate, int respRate, int systolic, int diastolic, String role) {
        return buildVitalsXML(bodyTemp, heartRate, respRate, systolic, diastolic, role, null);
    }

    public static String buildVitalsXML(double bodyTemp, int heartRate, int respRate, int systolic, int diastolic, String role, String seniorId) {
        String seniorTag = (seniorId != null && !seniorId.isEmpty())
                ? "<seniorId>" + escapeXml(seniorId) + "</seniorId>"
                : "";
        return "<transaction>" +
                "<role>" + role + "</role>" +
                "<request>" +
                "<type>vitals</type>" +
                seniorTag +
                "<bodyTemp>" + bodyTemp + "</bodyTemp>" +
                "<heartRate>" + heartRate + "</heartRate>" +
                "<respRate>" + respRate + "</respRate>" +
                "<systolic>" + systolic + "</systolic>" +
                "<diastolic>" + diastolic + "</diastolic>" +
                "</request>" +
                "</transaction>";
    }

    public static String buildSearchXML(String key) {
        String requestXml = "<request>" +
                "<type>search</type>" +
                "<key>" + key + "</key>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildInventoryRequestXML(String medicineId) {
        String requestXml = "<request>" +
                "<type>inventory</type>" +
                "<id>" + escapeXml(medicineId) + "</id>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildUpdateStockXML(String medicineId, int newStock) {
        String requestXml = "<request>" +
                "<type>updateStock</type>" +
                "<id>" + escapeXml(medicineId) + "</id>" +
                "<stockCount>" + newStock + "</stockCount>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildChangeDosageXML(String seniorId, String medName, String newDosage) {
        String requestXml = "<request>" +
                "<type>updateMedication</type>" +
                "<seniorId>" + escapeXml(seniorId) + "</seniorId>" +
                "<name>" + escapeXml(medName) + "</name>" +
                "<dosage>" + escapeXml(newDosage) + "</dosage>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildDiscontinueMedXML(String seniorId, String medName) {
        String requestXml = "<request>" +
                "<type>discontinueMed</type>" +
                "<seniorId>" + escapeXml(seniorId) + "</seniorId>" +
                "<name>" + escapeXml(medName) + "</name>" +
                "<status>inactive</status>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildUpdateProfileXML(String name, String phone, String emergencyContact) {
        String requestXml = "<request>" +
                "<type>updateProfile</type>" +
                "<name>" + escapeXml(name) + "</name>" +
                "<phone>" + escapeXml(phone) + "</phone>" +
                "<emergencyContact>" + escapeXml(emergencyContact) + "</emergencyContact>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildDashboardRequestXML() {
        String requestXml = "<request><type>dashboard</type></request>";
        return wrapWithSession(requestXml);
    }

    // --- Inventory Management ---
    public static String buildInventoryListXML(String search, String categoryFilter, int page, int pageSize) {
        String requestXml = "<request><type>inventoryList</type>"
                + "<search>" + escapeXml(search != null ? search : "") + "</search>"
                + "<categoryFilter>" + escapeXml(categoryFilter != null ? categoryFilter : "") + "</categoryFilter>"
                + "<page>" + page + "</page>"
                + "<pageSize>" + pageSize + "</pageSize>"
                + "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildInventoryGetXML(String medicineId) {
        String requestXml = "<request><type>inventoryGet</type><id>" + escapeXml(medicineId != null ? medicineId : "") + "</id></request>";
        return wrapWithSession(requestXml);
    }

    public static String buildInventoryFiltersXML() {
        String requestXml = "<request><type>inventoryFilters</type></request>";
        return wrapWithSession(requestXml);
    }

    /** Build request XML to give medicine to a specific senior and decrement stock. */
    public static String buildGiveMedicineXML(String seniorId, String medicineId, int quantity) {
        String requestXml = "<request><type>giveMedicine</type>"
                + "<seniorId>" + escapeXml(seniorId != null ? seniorId : "") + "</seniorId>"
                + "<medicineId>" + escapeXml(medicineId != null ? medicineId : "") + "</medicineId>"
                + "<quantity>" + quantity + "</quantity>"
                + "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildAddDrugXML(String brandName, String genericName, String category, int stock, String expiry) {
        String requestXml = "<request><type>inventoryAdd</type>"
                + "<brandName>" + escapeXml(brandName) + "</brandName>"
                + "<genericName>" + escapeXml(genericName) + "</genericName>"
                + "<category>" + escapeXml(category) + "</category>"
                + "<stock>" + stock + "</stock>"
                + "<expiry>" + escapeXml(expiry != null ? expiry : "") + "</expiry>"
                + "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildUpdateDrugXML(String id, String brandName, String genericName, String category, int stock, String expiry) {
        String requestXml = "<request><type>inventoryUpdate</type>"
                + "<id>" + escapeXml(id) + "</id>"
                + "<brandName>" + escapeXml(brandName) + "</brandName>"
                + "<genericName>" + escapeXml(genericName) + "</genericName>"
                + "<category>" + escapeXml(category) + "</category>"
                + "<stock>" + stock + "</stock>"
                + "<expiry>" + escapeXml(expiry != null ? expiry : "") + "</expiry>"
                + "</request>";
        return wrapWithSession(requestXml);
    }

    public static String buildDeleteDrugXML(String medicineId) {
        String requestXml = "<request><type>inventoryDelete</type><id>" + escapeXml(medicineId != null ? medicineId : "") + "</id></request>";
        return wrapWithSession(requestXml);
    }

    // --- Beneficiary List (senior_records.xml) ---
    public static String buildBeneficiaryListXML(String filter) {
        String requestXml = "<request><type>beneficiaryList</type><filter>" + escapeXml(filter != null ? filter : "") + "</filter></request>";
        return wrapWithSession(requestXml);
    }

    public static String buildPrescriptionsForBeneficiaryXML(String seniorId) {
        String requestXml = "<request><type>prescriptionsForBeneficiary</type><seniorId>" + escapeXml(seniorId != null ? seniorId : "") + "</seniorId></request>";
        return wrapWithSession(requestXml);
    }

    public static String buildUpdateBeneficiaryStatusXML(String seniorId, String status) {
        String requestXml = "<request><type>updateBeneficiaryStatus</type><seniorId>" + escapeXml(seniorId != null ? seniorId : "") + "</seniorId><status>" + escapeXml(status != null ? status : "") + "</status></request>";
        return wrapWithSession(requestXml);
    }

    /** Archive senior (soft delete: set status inactive). */
    public static String buildArchiveSeniorXML(String seniorId) {
        String requestXml = "<request><type>archiveSenior</type><seniorId>" + escapeXml(seniorId != null ? seniorId : "") + "</seniorId></request>";
        return wrapWithSession(requestXml);
    }

    /** Delete senior record permanently from senior_records.xml. */
    public static String buildDeleteSeniorXML(String seniorId) {
        String requestXml = "<request><type>deleteSenior</type><seniorId>" + escapeXml(seniorId != null ? seniorId : "") + "</seniorId></request>";
        return wrapWithSession(requestXml);
    }

    /** Get senior details by ID. */
    public static String buildGetSeniorXML(String seniorId) {
        String requestXml = "<request><type>getSenior</type><seniorId>" + escapeXml(seniorId != null ? seniorId : "") + "</seniorId></request>";
        return wrapWithSession(requestXml);
    }

    /** Update senior details. */
    public static String buildUpdateSeniorXML(String seniorId, String name, String age, String address, String medicalHistory, String phoneNumber, String emergencyContactName, String emergencyContact) {
        String requestXml = "<request>" +
                "<type>updateSenior</type>" +
                "<seniorId>" + escapeXml(seniorId != null ? seniorId : "") + "</seniorId>" +
                "<name>" + escapeXml(name != null ? name : "") + "</name>" +
                "<age>" + escapeXml(age != null ? age : "") + "</age>" +
                "<address>" + escapeXml(address != null ? address : "") + "</address>" +
                "<medicalHistory>" + escapeXml(medicalHistory != null ? medicalHistory : "") + "</medicalHistory>" +
                "<phoneNumber>" + escapeXml(phoneNumber != null ? phoneNumber : "") + "</phoneNumber>" +
                "<emergencyContactName>" + escapeXml(emergencyContactName != null ? emergencyContactName : "") + "</emergencyContactName>" +
                "<emergencyContact>" + escapeXml(emergencyContact != null ? emergencyContact : "") + "</emergencyContact>" +
                "</request>";
        return wrapWithSession(requestXml);
    }

    /** Get barangay list (admin). */
    public static String buildGetBarangayListXML() {
        String requestXml = "<request><type>getBarangayList</type></request>";
        return wrapWithSession(requestXml);
    }

    /** Validate barangay login (called before session exists). */
    public static String buildValidateBarangayLoginXML(String barangayId, String barangayName, String password) {
        String requestXml = "<request><type>validateBarangayLogin</type>"
                + "<barangayId>" + escapeXml(barangayId) + "</barangayId>"
                + "<barangayName>" + escapeXml(barangayName) + "</barangayName>"
                + "<password>" + escapeXml(password) + "</password></request>";
        return requestXml;
    }

    /** Add barangay (admin). */
    public static String buildAddBarangayXML(String barangayId, String barangayName, String password) {
        String requestXml = "<request><type>addBarangay</type>"
                + "<barangayId>" + escapeXml(barangayId) + "</barangayId>"
                + "<barangayName>" + escapeXml(barangayName) + "</barangayName>"
                + "<password>" + escapeXml(password) + "</password></request>";
        return wrapWithSession(requestXml);
    }

    /** Remove barangay (admin). */
    public static String buildRemoveBarangayXML(String barangayId) {
        String requestXml = "<request><type>removeBarangay</type><barangayId>" + escapeXml(barangayId) + "</barangayId></request>";
        return wrapWithSession(requestXml);
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }
}