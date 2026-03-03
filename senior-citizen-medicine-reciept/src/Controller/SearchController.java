package Controller;

import Network.SocketClient;
import Network.XMLBuilder;

import java.util.ArrayList;
import java.util.List;

/*
 * Handles search requests from the GUI. Server returns actual XML from senior_records.xml
 * and medicine_inventory.xml; we parse and format for display.
 */
public class SearchController {

    /** Sends search request to server; returns human-readable summary of search results (from XML). */
    public static String search(String keyword) {
        String xml = XMLBuilder.buildSearchXML(keyword != null ? keyword : "");
        String response = SocketClient.sendRequest(xml);
        if (response == null) return "No response from server.";
        if (response.contains("<searchResults>"))
            return formatSearchResults(response, keyword != null ? keyword.trim() : "");
        return response;
    }

    /** Parse searchResults XML and return readable text for the dialog. */
    private static String formatSearchResults(String xml, String key) {
        StringBuilder out = new StringBuilder();
        out.append("Search results");
        if (!key.isEmpty()) out.append(" for \"").append(key).append("\"");
        out.append(":\n\n");

        List<String> seniorLines = new ArrayList<>();
        int from = 0;
        while (true) {
            int start = xml.indexOf("<senior ", from);
            if (start == -1) break;
            int end = xml.indexOf("/>", start);
            if (end == -1) break;
            String tag = xml.substring(start, end + 2);
            String id = getAttr(tag, "id");
            String name = getAttr(tag, "name");
            String age = getAttr(tag, "age");
            seniorLines.add("- " + (name.isEmpty() ? "—" : name) + " (ID: " + (id.isEmpty() ? "—" : id) + ")" + (age.isEmpty() ? "" : ", Age: " + age));
            from = end + 1;
        }
        out.append("Seniors (").append(seniorLines.size()).append("):\n");
        if (seniorLines.isEmpty()) out.append("  (none)\n");
        else for (String line : seniorLines) out.append("  ").append(line).append("\n");

        out.append("\nMedicines: ");
        List<String> medLines = new ArrayList<>();
        from = 0;
        while (true) {
            int start = xml.indexOf("<medicine ", from);
            if (start == -1) break;
            int end = xml.indexOf("/>", start);
            if (end == -1) break;
            String tag = xml.substring(start, end + 2);
            String id = getAttr(tag, "id");
            String brand = getAttr(tag, "brandName");
            String generic = getAttr(tag, "genericName");
            medLines.add("- " + (brand.isEmpty() ? generic : brand) + (id.isEmpty() ? "" : " (ID: " + id + ")"));
            from = end + 1;
        }
        out.append(medLines.size()).append("\n");
        if (medLines.isEmpty()) out.append("  (none)\n");
        else for (String line : medLines) out.append("  ").append(line).append("\n");

        return out.toString();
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
}
