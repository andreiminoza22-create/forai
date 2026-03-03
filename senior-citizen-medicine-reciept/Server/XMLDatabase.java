package Server;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class XMLDatabase {

    private static final String MED_FILE_REL = "res/medicine_inventory.xml";
    private static final String SENIOR_FILE_REL = "res/senior_records.xml";

    /** Resolve path so it works whether run from workspace root or from project subfolder. */
    private static String resolvePath(String relativePath) {
        File f = new File(relativePath);
        if (f.exists()) return relativePath;
        File alt = new File("senior-citizen-medicine-reciept-Meyielle-Branch", relativePath);
        if (alt.exists()) return alt.getPath();
        return relativePath;
    }

    private static String MED_FILE() { return resolvePath(MED_FILE_REL); }
    private static String SENIOR_FILE() { return resolvePath(SENIOR_FILE_REL); }

    // --- Concurrency Control ---
    // The 'synchronized' keyword ensures that if two nurses try to prescribe
    // the last medicine at the same millisecond, they are queued one by one.
    public static synchronized String prescribeMedication(String xmlRequest) {
        String name = extractTag(xmlRequest, "name");
        int qtyToDeduct = 1; // Assuming 1 unit per prescription for simplicity

        try {
            File inputFile = new File(MED_FILE());
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();

            NodeList meds = doc.getElementsByTagName("Medicine");
            for (int i = 0; i < meds.getLength(); i++) {
                Element med = (Element) meds.item(i);
                String medName = getText(med, "Name");
                if (medName == null || medName.isEmpty()) continue;

                if (medName.equalsIgnoreCase(name)) {
                    String stockStr = getText(med, "Stock");
                    if (stockStr == null) return "Error: Invalid medicine record.";
                    int stock = Integer.parseInt(stockStr.trim());

                    if (stock >= qtyToDeduct) {
                        stock -= qtyToDeduct; // Deduct the stock
                        med.getElementsByTagName("Stock").item(0).setTextContent(String.valueOf(stock));

                        saveXML(doc, MED_FILE()); // Persist to XML Database
                        return "Success! Medicine prescribed. Remaining stock: " + stock;
                    } else {
                        return "Error: Insufficient stock for " + name;
                    }
                }
            }
            return "Error: Medicine not found in inventory.";
        } catch (Exception e) {
            return "Database Error: " + e.getMessage();
        }
    }

    // --- Concurrency Control ---
    public static synchronized String addSenior(String xmlRequest) {
        String name = extractTag(xmlRequest, "Name");
        String age = extractTag(xmlRequest, "Age");
        String address = extractTag(xmlRequest, "Address");

        try {
            File inputFile = new File(SENIOR_FILE());
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();

            Element root = doc.getDocumentElement();

            // Create new Senior Element
            Element newSenior = doc.createElement("Senior");
            newSenior.setAttribute("id", String.valueOf(System.currentTimeMillis()).substring(8)); // Basic random ID

            Element nameElem = doc.createElement("seniorName");
            nameElem.appendChild(doc.createTextNode(name));
            newSenior.appendChild(nameElem);

            Element ageElem = doc.createElement("age");
            ageElem.appendChild(doc.createTextNode(age));
            newSenior.appendChild(ageElem);

            Element addressElem = doc.createElement("address");
            addressElem.appendChild(doc.createTextNode(address));
            newSenior.appendChild(addressElem);

            root.appendChild(newSenior);

            saveXML(doc, SENIOR_FILE());
            return "Success! Senior added to database.";
        } catch (Exception e) {
            return "Database Error: " + e.getMessage();
        }
    }

    // Utility to save Document back to XML File
    private static void saveXML(Document doc, String filePath) throws Exception {
        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        Transformer transformer = transformerFactory.newTransformer();
        DOMSource source = new DOMSource(doc);
        StreamResult result = new StreamResult(new File(filePath));
        transformer.transform(source, result);
    }

    /** Returns dashboard stats as XML for the client (total stock, low stock, expiring soon, beneficiaries, recent transactions). */
    public static String getDashboardStats() {
        int totalStock = 0;
        int lowStockCount = 0;
        int expiringSoonCount = 0;
        int beneficiaryCount = 0;
        StringBuilder recent = new StringBuilder();

        try {
            LocalDate now = LocalDate.now();
            LocalDate expiryThreshold = now.plusDays(60);
            DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE;
            final int LOW_STOCK_THRESHOLD = 25;

            File medFile = new File(MED_FILE());
            if (medFile.exists()) {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                Document doc = dBuilder.parse(medFile);
                doc.getDocumentElement().normalize();
                NodeList meds = doc.getElementsByTagName("Medicine");
                for (int i = 0; i < meds.getLength(); i++) {
                    Element med = (Element) meds.item(i);
                    int stock = Integer.parseInt(med.getElementsByTagName("Stock").item(0).getTextContent().trim());
                    totalStock += stock;
                    if (stock < LOW_STOCK_THRESHOLD) lowStockCount++;
                    NodeList expiryList = med.getElementsByTagName("Expiry");
                    if (expiryList.getLength() > 0) {
                        String expiryStr = expiryList.item(0).getTextContent().trim();
                        try {
                            LocalDate exp = LocalDate.parse(expiryStr, formatter);
                            if (!exp.isBefore(now) && !exp.isAfter(expiryThreshold)) expiringSoonCount++;
                        } catch (Exception ignored) { }
                    }
                }
            }
        } catch (Exception e) {
            // use defaults
        }

        try {
            File seniorFile = new File(SENIOR_FILE());
            if (seniorFile.exists()) {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                Document doc = dBuilder.parse(seniorFile);
                doc.getDocumentElement().normalize();
                beneficiaryCount = doc.getElementsByTagName("Senior").getLength();
            }
        } catch (Exception e) {
            // use default 0
        }

        recent.append("<recentTransaction>101 Received Medicine</recentTransaction>");
        recent.append("<recentTransaction>RX-003 Added</recentTransaction>");

        return "<dashboard><totalStock>" + totalStock + "</totalStock><lowStockCount>" + lowStockCount
                + "</lowStockCount><expiringSoonCount>" + expiringSoonCount + "</expiringSoonCount><beneficiaryCount>"
                + beneficiaryCount + "</beneficiaryCount>" + recent + "</dashboard>";
    }

    /** Returns XML list of beneficiaries from senior_records.xml. activeOnly: true = active, false = inactive, null = all. */
    public static synchronized String getBeneficiaryList(Boolean activeOnly) {
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) return "<beneficiaryList><beneficiaries></beneficiaries></beneficiaryList>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList seniors = doc.getElementsByTagName("Senior");
            StringBuilder sb = new StringBuilder();
            sb.append("<beneficiaryList><beneficiaries>");
            for (int i = 0; i < seniors.getLength(); i++) {
                Element el = (Element) seniors.item(i);
                String id = el.getAttribute("id");
                if (id != null) id = id.trim();
                else id = "";
                String name = getText(el, "seniorName");
                if (name == null) name = getText(el, "name");
                if (name == null) name = "";
                String age = getText(el, "age");
                if (age == null) age = "";
                String medicalHistory = getText(el, "medicalHistory");
                if (medicalHistory == null) medicalHistory = "";
                String phoneNumber = getText(el, "phoneNumber");
                if (phoneNumber == null) phoneNumber = getText(el, "address");
                if (phoneNumber == null) phoneNumber = "";
                String status = getText(el, "status");
                if (status == null) status = "active";
                if (activeOnly != null && activeOnly && !"active".equalsIgnoreCase(status)) continue;
                if (activeOnly != null && !activeOnly && "active".equalsIgnoreCase(status)) continue;
                String vitals = "—";
                Element vitalsEl = getFirstChildElement(el, "vitals");
                if (vitalsEl != null) {
                    String bp = getText(vitalsEl, "BP");
                    if (bp == null) bp = getText(vitalsEl, "bp");
                    String weight = getText(vitalsEl, "Weight");
                    if (weight == null) weight = getText(vitalsEl, "weight");
                    if (bp != null || weight != null)
                        vitals = (bp != null ? bp : "—") + (weight != null ? " - " + weight : "");
                }
                sb.append("<beneficiary id=\"").append(escapeXml(id))
                        .append("\" name=\"").append(escapeXml(name))
                        .append("\" age=\"").append(escapeXml(age))
                        .append("\" vitals=\"").append(escapeXml(vitals))
                        .append("\" medicalHistory=\"").append(escapeXml(medicalHistory))
                        .append("\" phoneNumber=\"").append(escapeXml(phoneNumber))
                        .append("\" status=\"").append(escapeXml(status))
                        .append("\"/>");
            }
            sb.append("</beneficiaries></beneficiaryList>");
            return sb.toString();
        } catch (Exception e) {
            return "<beneficiaryList><beneficiaries></beneficiaries></beneficiaryList>";
        }
    }

    private static Element getFirstChildElement(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() == 0) return null;
        return (Element) list.item(0);
    }

    /** Returns prescriptions for one beneficiary (seniorId) as XML. Reads optional <prescriptions><item name="" dosage="" frequency=""/> from Senior. */
    public static synchronized String getPrescriptionsForBeneficiary(String seniorId) {
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) return "<prescriptions seniorId=\"" + escapeXml(seniorId != null ? seniorId : "") + "\"></prescriptions>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList seniors = doc.getElementsByTagName("Senior");
            StringBuilder sb = new StringBuilder();
            sb.append("<prescriptions seniorId=\"").append(escapeXml(seniorId != null ? seniorId : "")).append("\">");
            for (int i = 0; i < seniors.getLength(); i++) {
                Element el = (Element) seniors.item(i);
                String id = el.getAttribute("id");
                if (id != null) id = id.trim();
                if (!java.util.Objects.equals(id, seniorId)) continue;
                Element prescriptionsEl = getFirstChildElement(el, "prescriptions");
                if (prescriptionsEl != null) {
                    NodeList items = prescriptionsEl.getElementsByTagName("item");
                    for (int j = 0; j < items.getLength(); j++) {
                        Element item = (Element) items.item(j);
                        String name = item.getAttribute("name");
                        String dosage = item.getAttribute("dosage");
                        String frequency = item.getAttribute("frequency");
                        if (name == null) name = "";
                        if (dosage == null) dosage = "";
                        if (frequency == null) frequency = "";
                        sb.append("<item name=\"").append(escapeXml(name))
                                .append("\" dosage=\"").append(escapeXml(dosage))
                                .append("\" frequency=\"").append(escapeXml(frequency)).append("\"/>");
                    }
                }
                break;
            }
            sb.append("</prescriptions>");
            return sb.toString();
        } catch (Exception e) {
            return "<prescriptions seniorId=\"" + escapeXml(seniorId != null ? seniorId : "") + "\"></prescriptions>";
        }
    }

    /** Sets a beneficiary's status to active or inactive (moves between Active/Inactive list). */
    public static synchronized String updateBeneficiaryStatus(String seniorId, String status) {
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) return "<response success=\"false\"><message>Senior records file not found.</message></response>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList seniors = doc.getElementsByTagName("Senior");
            for (int i = 0; i < seniors.getLength(); i++) {
                Element el = (Element) seniors.item(i);
                String id = el.getAttribute("id");
                if (id != null) id = id.trim();
                if (!java.util.Objects.equals(id, seniorId)) continue;
                setText(el, "status", "active".equalsIgnoreCase(status != null ? status : "") ? "active" : "inactive");
                saveXML(doc, SENIOR_FILE());
                return "<response success=\"true\"><message>Beneficiary status updated.</message></response>";
            }
            return "<response success=\"false\"><message>Beneficiary not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    // --- Inventory Management (concurrent with dashboard) ---
    private static String getText(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() == 0) return null;
        String t = list.item(0).getTextContent();
        return t == null ? null : t.trim();
    }

    /** Returns XML list of medicines from medicine_inventory.xml with optional search, category filter, and pagination. */
    public static synchronized String getInventoryList(String search, String categoryFilter, int page, int pageSize) {
        try {
            File inputFile = new File(MED_FILE());
            if (!inputFile.exists()) return "<inventoryList total=\"0\"><medicines></medicines></inventoryList>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList meds = doc.getElementsByTagName("Medicine");
            java.util.List<Element> filtered = new java.util.ArrayList<>();
            String searchLower = search != null ? search.trim().toLowerCase() : "";
            String catFilter = categoryFilter != null && !categoryFilter.isEmpty() && !"All Categories".equals(categoryFilter) ? categoryFilter.trim() : null;

            for (int i = 0; i < meds.getLength(); i++) {
                Element med = (Element) meds.item(i);
                String brand = getText(med, "Name");
                String generic = getText(med, "GenericName");
                if (generic == null) generic = brand != null ? brand : "";
                String category = getText(med, "Category");
                if (category == null) category = "";
                if (catFilter != null && !catFilter.equals(category)) continue;
                if (!searchLower.isEmpty() && (brand == null || !brand.toLowerCase().contains(searchLower))
                        && !generic.toLowerCase().contains(searchLower)) continue;
                filtered.add(med);
            }
            int total = filtered.size();
            int from = Math.min((page - 1) * pageSize, total);
            int to = Math.min(from + pageSize, total);
            StringBuilder sb = new StringBuilder();
            sb.append("<inventoryList total=\"").append(total).append("\">");
            sb.append("<medicines>");
            for (int i = from; i < to; i++) {
                Element med = filtered.get(i);
                String id = med.getAttribute("id");
                String b = getText(med, "Name");
                String g = getText(med, "GenericName");
                if (g == null) g = b != null ? b : "";
                String c = getText(med, "Category");
                if (c == null) c = "";
                String st = getText(med, "Stock");
                if (st == null) st = "0";
                String e = getText(med, "Expiry");
                if (e == null) e = "";
                sb.append("<medicine id=\"").append(escapeXml(id)).append("\" brandName=\"").append(escapeXml(b)).append("\" genericName=\"").append(escapeXml(g))
                        .append("\" category=\"").append(escapeXml(c))
                        .append("\" stock=\"").append(escapeXml(st)).append("\" expiry=\"").append(escapeXml(e)).append("\"/>");
            }
            sb.append("</medicines></inventoryList>");
            return sb.toString();
        } catch (Exception ex) {
            return "<inventoryList total=\"0\"><error>" + escapeXml(ex.getMessage()) + "</error><medicines></medicines></inventoryList>";
        }
    }

    /** Returns single medicine by id as XML. */
    public static synchronized String getMedicineById(String id) {
        try {
            File inputFile = new File(MED_FILE());
            if (!inputFile.exists()) return "<medicine></medicine>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList meds = doc.getElementsByTagName("Medicine");
            for (int i = 0; i < meds.getLength(); i++) {
                Element med = (Element) meds.item(i);
                if (id.equals(med.getAttribute("id"))) {
                    String b = getText(med, "Name");
                    String g = getText(med, "GenericName");
                    if (g == null) g = b != null ? b : "";
                    String c = getText(med, "Category");
                    if (c == null) c = "";
                    String st = getText(med, "Stock");
                    if (st == null) st = "0";
                    String e = getText(med, "Expiry");
                    if (e == null) e = "";
                    return "<medicine id=\"" + escapeXml(id) + "\" brandName=\"" + escapeXml(b) + "\" genericName=\"" + escapeXml(g)
                            + "\" category=\"" + escapeXml(c)
                            + "\" stock=\"" + escapeXml(st) + "\" expiry=\"" + escapeXml(e) + "\"/>";
                }
            }
            return "<medicine></medicine>";
        } catch (Exception e) {
            return "<medicine><error>" + escapeXml(e.getMessage()) + "</error></medicine>";
        }
    }

    /** Adds a new drug to inventory. Returns success/error XML. */
    public static synchronized String addDrug(String brandName, String genericName, String category, int stock, String expiry) {
        try {
            File inputFile = new File(MED_FILE());
            Document doc;
            Element root;
            if (!inputFile.exists()) {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                doc = dBuilder.newDocument();
                root = doc.createElement("Inventory");
                doc.appendChild(root);
            } else {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                doc = dBuilder.parse(inputFile);
                doc.getDocumentElement().normalize();
                root = doc.getDocumentElement();
            }
            String newId = "M" + String.format("%03d", nextMedicineId(doc));
            Element med = doc.createElement("Medicine");
            med.setAttribute("id", newId);
            appendElement(doc, med, "Name", brandName != null ? brandName : "");
            appendElement(doc, med, "GenericName", genericName != null ? genericName : brandName != null ? brandName : "");
            appendElement(doc, med, "Category", category != null ? category : "");
            appendElement(doc, med, "Stock", String.valueOf(stock));
            appendElement(doc, med, "Expiry", expiry != null ? expiry : "");
            root.appendChild(med);
            saveXML(doc, MED_FILE());
            return "<response success=\"true\"><id>" + newId + "</id><message>Drug added successfully.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Updates an existing drug. */
    public static synchronized String updateDrug(String id, String brandName, String genericName, String category, int stock, String expiry) {
        try {
            File inputFile = new File(MED_FILE());
            if (!inputFile.exists()) return "<response success=\"false\"><message>Inventory file not found.</message></response>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList meds = doc.getElementsByTagName("Medicine");
            for (int i = 0; i < meds.getLength(); i++) {
                Element med = (Element) meds.item(i);
                if (id.equals(med.getAttribute("id"))) {
                    setText(med, "Name", brandName != null ? brandName : "");
                    setText(med, "GenericName", genericName != null ? genericName : "");
                    setText(med, "Category", category != null ? category : "");
                    setText(med, "Stock", String.valueOf(stock));
                    setText(med, "Expiry", expiry != null ? expiry : "");
                    saveXML(doc, MED_FILE());
                    return "<response success=\"true\"><message>Drug updated successfully.</message></response>";
                }
            }
            return "<response success=\"false\"><message>Medicine not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Deletes a drug by id. */
    public static synchronized String deleteDrug(String id) {
        try {
            File inputFile = new File(MED_FILE());
            if (!inputFile.exists()) return "<response success=\"false\"><message>Inventory file not found.</message></response>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            Element root = doc.getDocumentElement();
            NodeList meds = doc.getElementsByTagName("Medicine");
            for (int i = 0; i < meds.getLength(); i++) {
                Element med = (Element) meds.item(i);
                if (id.equals(med.getAttribute("id"))) {
                    root.removeChild(med);
                    saveXML(doc, MED_FILE());
                    return "<response success=\"true\"><message>Drug deleted successfully.</message></response>";
                }
            }
            return "<response success=\"false\"><message>Medicine not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Returns distinct categories from medicine_inventory.xml for filter dropdown. */
    public static synchronized String getInventoryFilters() {
        try {
            File inputFile = new File(MED_FILE());
            if (!inputFile.exists()) return "<filters><categories></categories></filters>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            java.util.Set<String> categories = new java.util.TreeSet<>();
            NodeList meds = doc.getElementsByTagName("Medicine");
            for (int i = 0; i < meds.getLength(); i++) {
                Element med = (Element) meds.item(i);
                String c = getText(med, "Category");
                if (c != null && !c.isEmpty()) categories.add(c);
            }
            StringBuilder sb = new StringBuilder();
            sb.append("<filters><categories>");
            for (String c : categories) sb.append("<c>").append(escapeXml(c)).append("</c>");
            sb.append("</categories></filters>");
            return sb.toString();
        } catch (Exception e) {
            return "<filters><categories></categories></filters>";
        }
    }

    private static int nextMedicineId(Document doc) {
        NodeList meds = doc.getElementsByTagName("Medicine");
        int max = 0;
        for (int i = 0; i < meds.getLength(); i++) {
            Element med = (Element) meds.item(i);
            String id = med.getAttribute("id");
            if (id != null && id.length() > 1 && id.startsWith("M")) {
                try {
                    int n = Integer.parseInt(id.substring(1));
                    if (n > max) max = n;
                } catch (NumberFormatException ignored) { }
            }
        }
        return max + 1;
    }

    private static void appendElement(Document doc, Element parent, String tag, String text) {
        Element el = doc.createElement(tag);
        el.appendChild(doc.createTextNode(text != null ? text : ""));
        parent.appendChild(el);
    }

    private static void setText(Element parent, String tagName, String value) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() > 0) {
            list.item(0).setTextContent(value != null ? value : "");
        } else {
            Document doc = parent.getOwnerDocument();
            Element el = doc.createElement(tagName);
            el.appendChild(doc.createTextNode(value != null ? value : ""));
            parent.appendChild(el);
        }
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }

    // Utility to parse simple XML strings from the Client
    public static String extractTag(String xml, String tag) {
        String startTag = "<" + tag + ">";
        String endTag = "</" + tag + ">";
        int start = xml.indexOf(startTag);
        int end = xml.indexOf(endTag);
        if (start != -1 && end != -1) {
            return xml.substring(start + startTag.length(), end);
        }
        return "Unknown";
    }
}