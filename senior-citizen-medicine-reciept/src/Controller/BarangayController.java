package Controller;

import Network.SocketClient;
import Network.XMLBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Fetches and manages barangay data via server.
 * Enables Admin Panel to run on remote devices.
 */
public class BarangayController {

    public static class BarangayRecord {
        public final String id;
        public final String barangayName;
        public final String applicationDate;

        public BarangayRecord(String id, String barangayName, String applicationDate) {
            this.id = id != null ? id : "";
            this.barangayName = barangayName != null ? barangayName : "";
            this.applicationDate = applicationDate != null ? applicationDate : "";
        }
    }

    /** Get list of all barangays from server. */
    public static List<BarangayRecord> getBarangayList() {
        String xml = XMLBuilder.buildGetBarangayListXML();
        String response = SocketClient.sendRequest(xml);
        return parseBarangayListResponse(response);
    }

    /** Validate barangay login via server (for clients that don't have local barangay_data.xml). */
    public static boolean validateBarangayLogin(String barangayId, String barangayName, String password) {
        String xml = XMLBuilder.buildValidateBarangayLoginXML(barangayId, barangayName, password);
        String response = SocketClient.sendRequest(xml);
        return response != null && response.contains("success=\"true\"");
    }

    private static String lastMessage = "";

    /** Add a new barangay via server. Returns true on success. */
    public static boolean addBarangay(String barangayId, String barangayName, String password) {
        String xml = XMLBuilder.buildAddBarangayXML(barangayId, barangayName, password);
        String response = SocketClient.sendRequest(xml);
        lastMessage = parseMessageResponse(response, "Failed to add barangay.");
        return response != null && response.contains("success=\"true\"");
    }

    /** Remove a barangay via server. Returns true on success. */
    public static boolean removeBarangay(String barangayId) {
        String xml = XMLBuilder.buildRemoveBarangayXML(barangayId);
        String response = SocketClient.sendRequest(xml);
        lastMessage = parseMessageResponse(response, "Failed to remove barangay.");
        return response != null && response.contains("success=\"true\"");
    }

    /** Get the last message from add/remove (e.g. for error dialogs). */
    public static String getLastMessage() {
        return lastMessage;
    }

    private static List<BarangayRecord> parseBarangayListResponse(String xml) {
        List<BarangayRecord> list = new ArrayList<>();
        if (xml == null || !xml.contains("<barangay ")) return list;
        int from = 0;
        while (true) {
            int start = xml.indexOf("<barangay ", from);
            if (start == -1) break;
            int end = xml.indexOf("/>", start);
            if (end == -1) break;
            String tag = xml.substring(start, end + 2);
            String id = getAttr(tag, "id");
            String name = getAttr(tag, "barangayName");
            String appDate = getAttr(tag, "applicationDate");
            list.add(new BarangayRecord(id, name, appDate));
            from = end + 1;
        }
        return list;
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

    private static String getAttr(String xml, String attrName) {
        String search = attrName + "=\"";
        int s = xml.indexOf(search);
        if (s == -1) return "";
        s += search.length();
        int e = xml.indexOf("\"", s);
        if (e == -1) return "";
        String value = xml.substring(s, e);
        return value.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").replace("&apos;", "'");
    }
}
