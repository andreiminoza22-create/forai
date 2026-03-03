package Controller;

import Models.BeneficiaryRecord;
import Network.SocketClient;
import Network.XMLBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Fetches beneficiary list from senior_records.xml via server. Data is concurrent with XML.
 */
public class BeneficiaryController {

    /** filter: "active", "inactive", or "" for all */
    public static List<BeneficiaryRecord> getBeneficiaryList(String filter) {
        String xml = XMLBuilder.buildBeneficiaryListXML(filter);
        String response = SocketClient.sendRequest(xml);
        return parseBeneficiaryListResponse(response);
    }

    /** Prescriptions for one beneficiary (from senior_records.xml). */
    public static List<PrescriptionItem> getPrescriptionsForBeneficiary(String seniorId) {
        String xml = XMLBuilder.buildPrescriptionsForBeneficiaryXML(seniorId);
        String response = SocketClient.sendRequest(xml);
        return parsePrescriptionsResponse(response);
    }

    /** Set beneficiary status to "active" or "inactive" (moves between Active/Inactive list). */
    public static String updateBeneficiaryStatus(String seniorId, String status) {
        String xml = XMLBuilder.buildUpdateBeneficiaryStatusXML(seniorId, status);
        String response = SocketClient.sendRequest(xml);
        if (response == null) return "No response from server.";
        if (response.contains("success=\"false\"")) {
            int start = response.indexOf("<message>");
            int end = response.indexOf("</message>");
            if (start != -1 && end != -1) return response.substring(start + 9, end);
            return "Update failed.";
        }
        int start = response.indexOf("<message>");
        int end = response.indexOf("</message>");
        if (start != -1 && end != -1) return response.substring(start + 9, end);
        return "Status updated.";
    }

    /** Archive senior (soft delete: set status to inactive). Same effect as "Remove from active". */
    public static String archiveSenior(String seniorId) {
        String xml = XMLBuilder.buildArchiveSeniorXML(seniorId);
        String response = SocketClient.sendRequest(xml);
        return parseMessageResponse(response, "Archive failed.");
    }

    /** Delete senior record permanently from senior_records.xml (CRUD Delete). */
    public static String deleteSenior(String seniorId) {
        String xml = XMLBuilder.buildDeleteSeniorXML(seniorId);
        String response = SocketClient.sendRequest(xml);
        return parseMessageResponse(response, "Delete failed.");
    }

    private static String parseMessageResponse(String response, String failureDefault) {
        if (response == null) return "No response from server.";
        if (response.contains("success=\"false\"")) {
            int start = response.indexOf("<message>");
            int end = response.indexOf("</message>");
            if (start != -1 && end != -1) return response.substring(start + 9, end);
            return failureDefault;
        }
        int start = response.indexOf("<message>");
        int end = response.indexOf("</message>");
        if (start != -1 && end != -1) return response.substring(start + 9, end);
        return "Done.";
    }

    public static class PrescriptionItem {
        public final String name;
        public final String dosage;
        public final String frequency;
        public PrescriptionItem(String name, String dosage, String frequency) {
            this.name = name != null ? name : "";
            this.dosage = dosage != null ? dosage : "";
            this.frequency = frequency != null ? frequency : "";
        }
    }

    private static List<PrescriptionItem> parsePrescriptionsResponse(String xml) {
        List<PrescriptionItem> list = new ArrayList<>();
        if (xml == null || !xml.contains("<item ")) return list;
        int from = 0;
        while (true) {
            int start = xml.indexOf("<item ", from);
            if (start == -1) break;
            int end = xml.indexOf("/>", start);
            if (end == -1) break;
            String tag = xml.substring(start, end + 2);
            list.add(new PrescriptionItem(getAttr(tag, "name"), getAttr(tag, "dosage"), getAttr(tag, "frequency")));
            from = end + 1;
        }
        return list;
    }

    private static String getAttr(String xml, String attrName) {
        String search = attrName + "=\"";
        int start = xml.indexOf(search);
        if (start == -1) return "";
        start += search.length();
        int end = xml.indexOf("\"", start);
        if (end == -1) return "";
        String value = xml.substring(start, end);
        return value.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").replace("&apos;", "'");
    }

    private static List<BeneficiaryRecord> parseBeneficiaryListResponse(String xml) {
        List<BeneficiaryRecord> list = new ArrayList<>();
        if (xml == null || !xml.contains("<beneficiary ")) return list;
        int from = 0;
        while (true) {
            int start = xml.indexOf("<beneficiary ", from);
            if (start == -1) break;
            int end = xml.indexOf("/>", start);
            if (end == -1) end = xml.indexOf(">", start);
            if (end == -1) break;
            String tag = xml.substring(start, end + (xml.substring(end).startsWith("/>") ? 2 : 1));
            String id = getAttr(tag, "id");
            String name = getAttr(tag, "name");
            String age = getAttr(tag, "age");
            String vitals = getAttr(tag, "vitals");
            String medicalHistory = getAttr(tag, "medicalHistory");
            String phoneNumber = getAttr(tag, "phoneNumber");
            String status = getAttr(tag, "status");
            list.add(new BeneficiaryRecord(id, name, age, vitals, medicalHistory, phoneNumber, status));
            from = end + 1;
        }
        return list;
    }
}
