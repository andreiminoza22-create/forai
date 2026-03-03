package Controller;

import Models.MedicineRecord;
import Network.SocketClient;
import Network.XMLBuilder;

import java.util.ArrayList;
import java.util.List;

public class InventoryController {

    private static final int PAGE_SIZE = 10;

    public static String checkStock(String medicineId) {
        String xml = XMLBuilder.buildInventoryGetXML(medicineId);
        return SocketClient.sendRequest(xml);
    }

    public static String updateStock(String medicineId, int newCount) {
        String xml = XMLBuilder.buildUpdateStockXML(medicineId, newCount);
        return SocketClient.sendRequest(xml);
    }

    /** Give medicine to a specific senior and decrement inventory stock. */
    public static String giveMedicineToSenior(String seniorId, String medicineId, int quantity) {
        String xml = XMLBuilder.buildGiveMedicineXML(seniorId, medicineId, quantity);
        String response = SocketClient.sendRequest(xml);
        return parseResponseMessage(response);
    }

    /** Fetches inventory list from backend (medicine_inventory.xml) with search, category filter, and pagination. */
    public static InventoryListResult getInventoryList(String search, String categoryFilter, int page) {
        String xml = XMLBuilder.buildInventoryListXML(search, categoryFilter, page, PAGE_SIZE);
        String response = SocketClient.sendRequest(xml);
        return parseInventoryListResponse(response);
    }

    /** Fetches a single medicine by id. */
    public static MedicineRecord getMedicineById(String id) {
        String xml = XMLBuilder.buildInventoryGetXML(id);
        String response = SocketClient.sendRequest(xml);
        return parseMedicineResponse(response);
    }

    /** Fetches distinct categories from medicine_inventory.xml for filter dropdown. */
    public static FilterResult getFilters() {
        String xml = XMLBuilder.buildInventoryFiltersXML();
        String response = SocketClient.sendRequest(xml);
        return parseFiltersResponse(response);
    }

    /** Adds a new drug. Returns success message or error. */
    public static String addDrug(String brandName, String genericName, String category, int stock, String expiry) {
        String xml = XMLBuilder.buildAddDrugXML(brandName, genericName, category, stock, expiry);
        String response = SocketClient.sendRequest(xml);
        return parseResponseMessage(response);
    }

    /** Updates an existing drug. */
    public static String updateDrug(String id, String brandName, String genericName, String category, int stock, String expiry) {
        String xml = XMLBuilder.buildUpdateDrugXML(id, brandName, genericName, category, stock, expiry);
        String response = SocketClient.sendRequest(xml);
        return parseResponseMessage(response);
    }

    /** Deletes a drug by id. */
    public static String deleteDrug(String id) {
        String xml = XMLBuilder.buildDeleteDrugXML(id);
        String response = SocketClient.sendRequest(xml);
        return parseResponseMessage(response);
    }

    public static int getPageSize() {
        return PAGE_SIZE;
    }

    // --- Response parsing ---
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

    private static int getAttrInt(String xml, String attrName, int defaultValue) {
        String s = getAttr(xml, attrName);
        if (s.isEmpty()) return defaultValue;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static InventoryListResult parseInventoryListResponse(String xml) {
        int total = getAttrInt(xml, "total", 0);
        List<MedicineRecord> list = new ArrayList<>();
        if (xml == null || !xml.contains("<medicine")) return new InventoryListResult(list, total);
        int from = 0;
        while (true) {
            int start = xml.indexOf("<medicine ", from);
            if (start == -1) break;
            int end = xml.indexOf("/>", start);
            if (end == -1) end = xml.indexOf(">", start);
            if (end == -1) break;
            String tag = xml.substring(start, end + (xml.substring(end).startsWith("/>") ? 2 : 1));
            String id = getAttr(tag, "id");
            String brand = getAttr(tag, "brandName");
            String generic = getAttr(tag, "genericName");
            String category = getAttr(tag, "category");
            int stock = getAttrInt(tag, "stock", 0);
            String expiry = getAttr(tag, "expiry");
            list.add(new MedicineRecord(id, brand, generic, category, stock, expiry));
            from = end + 1;
        }
        return new InventoryListResult(list, total);
    }

    private static MedicineRecord parseMedicineResponse(String xml) {
        if (xml == null || !xml.contains("brandName=")) return null;
        String id = getAttr(xml, "id");
        String brand = getAttr(xml, "brandName");
        String generic = getAttr(xml, "genericName");
        String category = getAttr(xml, "category");
        int stock = getAttrInt(xml, "stock", 0);
        String expiry = getAttr(xml, "expiry");
        return new MedicineRecord(id, brand, generic, category, stock, expiry);
    }

    private static FilterResult parseFiltersResponse(String xml) {
        List<String> categories = new ArrayList<>();
        if (xml != null) {
            int cStart = xml.indexOf("<categories>");
            int cEnd = xml.indexOf("</categories>");
            if (cStart != -1 && cEnd != -1) {
                String block = xml.substring(cStart, cEnd);
                int from = 0;
                while (true) {
                    int s = block.indexOf("<c>", from);
                    int e = block.indexOf("</c>", from);
                    if (s == -1 || e == -1) break;
                    categories.add(block.substring(s + 3, e));
                    from = e + 4;
                }
            }
        }
        return new FilterResult(categories);
    }

    private static String parseResponseMessage(String xml) {
        if (xml == null) return "No response from server.";
        if (xml.contains("success=\"false\"") || xml.contains("<error>")) {
            int start = xml.indexOf("<message>");
            int end = xml.indexOf("</message>");
            if (start != -1 && end != -1) return xml.substring(start + 9, end);
            start = xml.indexOf("<error>");
            end = xml.indexOf("</error>");
            if (start != -1 && end != -1) return xml.substring(start + 7, end);
            return "Operation failed.";
        }
        int start = xml.indexOf("<message>");
        int end = xml.indexOf("</message>");
        if (start != -1 && end != -1) return xml.substring(start + 9, end);
        return "Success.";
    }

    public static class InventoryListResult {
        public final List<MedicineRecord> medicines;
        public final int total;

        public InventoryListResult(List<MedicineRecord> medicines, int total) {
            this.medicines = medicines;
            this.total = total;
        }
    }

    public static class FilterResult {
        public final List<String> categories;

        public FilterResult(List<String> categories) {
            this.categories = categories;
        }
    }
}
