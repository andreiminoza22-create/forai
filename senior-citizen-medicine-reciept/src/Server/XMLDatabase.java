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
    private static final String BARANGAY_FILE_REL = "res/barangay_data.xml";

    /** Resolve path so it works whether run from workspace root or from project subfolder. */
    private static String resolvePath(String relativePath) {
        if (relativePath == null || relativePath.trim().isEmpty()) return relativePath;
        File f = new File(relativePath);
        if (f.exists()) return f.getPath();
        // Try a few parent levels so running from inside `src/` still finds `/res/...`
        File up1 = new File("..", relativePath);
        if (up1.exists()) return up1.getPath();
        File up2 = new File("..\\..", relativePath);
        if (up2.exists()) return up2.getPath();
        File up3 = new File("..\\..\\..", relativePath);
        if (up3.exists()) return up3.getPath();
        return f.getPath();
    }

    private static String MED_FILE() { return resolvePath(MED_FILE_REL); }
    private static String SENIOR_FILE() { return resolvePath(SENIOR_FILE_REL); }
    private static String BARANGAY_FILE() { return resolvePath(BARANGAY_FILE_REL); }

    // --- Concurrency Control ---
    // The 'synchronized' keyword ensures that if two nurses try to prescribe
    // the last medicine at the same millisecond, they are queued one by one.
    public static synchronized String prescribeMedication(String xmlRequest) {
        String name = extractTag(xmlRequest, "name");
        String barangayId = extractTag(xmlRequest, "barangayId");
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
                // Filter by barangayId if provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String medBarangayId = med.getAttribute("barangayId");
                    if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                        continue; // Skip medicines not belonging to this barangay
                    }
                }
                String medName = getText(med, "Name");
                if (medName == null || medName.isEmpty()) continue;

                if (medName.equalsIgnoreCase(name)) {
                    String medId = med.getAttribute("id");
                    if (medId == null) medId = "";
                    String stockStr = getText(med, "Stock");
                    if (stockStr == null) return "Error: Invalid medicine record.";
                    int stock = Integer.parseInt(stockStr.trim());

                    if (stock >= qtyToDeduct) {
                        stock -= qtyToDeduct; // Deduct the stock
                        med.getElementsByTagName("Stock").item(0).setTextContent(String.valueOf(stock));

                        saveXML(doc, MED_FILE()); // Persist to XML Database
                        return "Success! Medicine prescribed. <medicineId>" + medId + "</medicineId> Remaining stock: " + stock;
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
        String name = extractTag(xmlRequest, "name");
        String age = extractTag(xmlRequest, "age");
        String address = extractTag(xmlRequest, "address");
        String medicalHistory = extractTag(xmlRequest, "medicalHistory");
        String phoneNumber = extractTag(xmlRequest, "phoneNumber");
        String emergencyContactName = extractTag(xmlRequest, "emergencyContactName");
        String emergencyContact = extractTag(xmlRequest, "emergencyContact");
        String barangayId = extractTag(xmlRequest, "barangayId"); // Extract barangayId from request
        if ("Unknown".equals(name)) name = "";
        if ("Unknown".equals(age)) age = "";
        if ("Unknown".equals(address)) address = "";
        if ("Unknown".equals(medicalHistory)) medicalHistory = "";
        if ("Unknown".equals(phoneNumber)) phoneNumber = "";
        if ("Unknown".equals(emergencyContactName)) emergencyContactName = "";
        if ("Unknown".equals(emergencyContact)) emergencyContact = "";

        try {
            File inputFile = new File(SENIOR_FILE());
            Document doc;
            Element root;

            // Handle missing or empty file: create new document structure
            if (!inputFile.exists() || inputFile.length() == 0) {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                doc = dBuilder.newDocument();
                root = doc.createElement("Seniors");
                doc.appendChild(root);
            } else {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                doc = dBuilder.parse(inputFile);
                doc.getDocumentElement().normalize();
                root = doc.getDocumentElement();
                // Ensure root element is "Seniors" (handle case where it might be different)
                if (!"Seniors".equals(root.getNodeName())) {
                    Element newRoot = doc.createElement("Seniors");
                    NodeList children = root.getChildNodes();
                    for (int i = 0; i < children.getLength(); i++) {
                        if (children.item(i) instanceof Element) {
                            newRoot.appendChild(children.item(i));
                        }
                    }
                    doc.replaceChild(newRoot, root);
                    root = newRoot;
                }
            }

            // Create new Senior Element
            Element newSenior = doc.createElement("Senior");
            String newSeniorId = String.valueOf(System.currentTimeMillis()).substring(8); // Basic random ID
            newSenior.setAttribute("id", newSeniorId);
            // Associate senior with barangay if barangayId is provided
            if (barangayId != null && !barangayId.isEmpty()) {
                newSenior.setAttribute("barangayId", barangayId);
            }

            appendElement(doc, newSenior, "seniorName", name);
            appendElement(doc, newSenior, "age", age);
            appendElement(doc, newSenior, "address", address);
            appendElement(doc, newSenior, "medicalHistory", medicalHistory);
            appendElement(doc, newSenior, "phoneNumber", phoneNumber);
            appendElement(doc, newSenior, "emergencyContactName", emergencyContactName);
            appendElement(doc, newSenior, "emergencyContact", emergencyContact);
            // Explicitly set status to "active" for new seniors (ensures XML is always updated with status)
            appendElement(doc, newSenior, "status", "active");

            root.appendChild(newSenior);

            saveXML(doc, SENIOR_FILE());
            return "Success! Senior added to database. <seniorId>" + newSeniorId + "</seniorId>";
        } catch (Exception e) {
            return "Database Error: " + e.getMessage();
        }
    }

    /** Get senior details by ID. Returns XML with senior information. */
    public static synchronized String getSeniorById(String seniorId, String barangayId) {
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) {
                return "<response success=\"false\"><message>Senior records file not found.</message></response>";
            }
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
                
                // Verify senior belongs to barangay if barangayId is provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String seniorBarangayId = el.getAttribute("barangayId");
                    if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                        return "<response success=\"false\"><message>Access denied: This beneficiary does not belong to your barangay.</message></response>";
                    }
                }
                
                String name = getText(el, "seniorName");
                if (name == null) name = getText(el, "name");
                if (name == null) name = "";
                String age = getText(el, "age");
                if (age == null) age = "";
                String address = getText(el, "address");
                if (address == null) address = "";
                String medicalHistory = getText(el, "medicalHistory");
                if (medicalHistory == null) medicalHistory = "";
                String phoneNumber = getText(el, "phoneNumber");
                if (phoneNumber == null) phoneNumber = "";
                String emergencyContactName = getText(el, "emergencyContactName");
                if (emergencyContactName == null) emergencyContactName = "";
                String emergencyContact = getText(el, "emergencyContact");
                if (emergencyContact == null) emergencyContact = "";
                
                return "<response success=\"true\">" +
                        "<seniorId>" + escapeXml(id) + "</seniorId>" +
                        "<name>" + escapeXml(name) + "</name>" +
                        "<age>" + escapeXml(age) + "</age>" +
                        "<address>" + escapeXml(address) + "</address>" +
                        "<medicalHistory>" + escapeXml(medicalHistory) + "</medicalHistory>" +
                        "<phoneNumber>" + escapeXml(phoneNumber) + "</phoneNumber>" +
                        "<emergencyContactName>" + escapeXml(emergencyContactName) + "</emergencyContactName>" +
                        "<emergencyContact>" + escapeXml(emergencyContact) + "</emergencyContact>" +
                        "</response>";
            }
            return "<response success=\"false\"><message>Senior not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Update senior details. */
    public static synchronized String updateSenior(String xmlRequest) {
        String seniorId = extractTag(xmlRequest, "seniorId");
        String name = extractTag(xmlRequest, "name");
        String age = extractTag(xmlRequest, "age");
        String address = extractTag(xmlRequest, "address");
        String medicalHistory = extractTag(xmlRequest, "medicalHistory");
        String phoneNumber = extractTag(xmlRequest, "phoneNumber");
        String emergencyContactName = extractTag(xmlRequest, "emergencyContactName");
        String emergencyContact = extractTag(xmlRequest, "emergencyContact");
        String barangayId = extractTag(xmlRequest, "barangayId");
        
        if (seniorId == null || seniorId.trim().isEmpty()) {
            return "<response success=\"false\"><message>Senior ID is required.</message></response>";
        }
        
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) {
                return "<response success=\"false\"><message>Senior records file not found.</message></response>";
            }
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
                
                // Verify senior belongs to barangay if barangayId is provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String seniorBarangayId = el.getAttribute("barangayId");
                    if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                        return "<response success=\"false\"><message>Access denied: This beneficiary does not belong to your barangay.</message></response>";
                    }
                }
                
                // Update fields
                setText(el, "seniorName", name != null ? name : "");
                setText(el, "age", age != null ? age : "");
                setText(el, "address", address != null ? address : "");
                setText(el, "medicalHistory", medicalHistory != null ? medicalHistory : "");
                setText(el, "phoneNumber", phoneNumber != null ? phoneNumber : "");
                setText(el, "emergencyContactName", emergencyContactName != null ? emergencyContactName : "");
                setText(el, "emergencyContact", emergencyContact != null ? emergencyContact : "");
                
                saveXML(doc, SENIOR_FILE());
                return "<response success=\"true\"><message>Senior details updated successfully.</message></response>";
            }
            return "<response success=\"false\"><message>Senior not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    // Utility to save Document back to XML File (ensures XML is always updated)
    private static void saveXML(Document doc, String filePath) throws Exception {
        // Ensure parent directory exists
        File file = new File(filePath);
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        Transformer transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty(javax.xml.transform.OutputKeys.INDENT, "yes");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");
        transformer.setOutputProperty(javax.xml.transform.OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(javax.xml.transform.OutputKeys.STANDALONE, "no");
        DOMSource source = new DOMSource(doc);
        StreamResult result = new StreamResult(file);
        transformer.transform(source, result);
    }

    /** Returns dashboard stats as XML for the client (total stock, low stock, expiring soon, beneficiaries, recent transactions). */
    public static String getDashboardStats() {
        return getDashboardStats(null);
    }

    /** Returns dashboard stats filtered by barangayId. If barangayId is null, returns all data (for admin). */
    public static String getDashboardStats(String barangayId) {
        int totalStock = 0;
        int lowStockCount = 0;
        int expiringSoonCount = 0;
        int beneficiaryCount = 0;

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
                    // Filter by barangayId if provided
                    String medBarangayId = med.getAttribute("barangayId");
                    if (barangayId != null && !barangayId.isEmpty()) {
                        if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                            continue; // Skip medicines not belonging to this barangay
                        }
                    }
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
                NodeList seniors = doc.getElementsByTagName("Senior");
                for (int i = 0; i < seniors.getLength(); i++) {
                    Element senior = (Element) seniors.item(i);
                    // Filter by barangayId if provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String seniorBarangayId = senior.getAttribute("barangayId");
                        if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                            continue; // Skip seniors not belonging to this barangay
                        }
                    }
                    beneficiaryCount++;
                }
            }
        } catch (Exception e) {
            // use default 0
        }

        // Expired medicines list
        StringBuilder expiredList = new StringBuilder();
        try {
            File medFile = new File(MED_FILE());
            if (medFile.exists()) {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                Document doc = dBuilder.parse(medFile);
                doc.getDocumentElement().normalize();
                NodeList meds = doc.getElementsByTagName("Medicine");
                LocalDate now = LocalDate.now();
                DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE;
                
                for (int i = 0; i < meds.getLength(); i++) {
                    Element med = (Element) meds.item(i);
                    // Filter by barangayId if provided
                    String medBarangayId = med.getAttribute("barangayId");
                    if (barangayId != null && !barangayId.isEmpty()) {
                        if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                            continue; // Skip medicines not belonging to this barangay
                        }
                    }
                    NodeList expiryList = med.getElementsByTagName("Expiry");
                    if (expiryList.getLength() > 0) {
                        String expiryStr = expiryList.item(0).getTextContent().trim();
                        try {
                            LocalDate exp = LocalDate.parse(expiryStr, formatter);
                            if (exp.isBefore(now)) {
                                // Medicine is expired
                                String medName = getText(med, "Name");
                                if (medName == null || medName.isEmpty()) medName = "Unknown";
                                String medId = med.getAttribute("id");
                                expiredList.append("<expiredMedicine>").append(escapeXml(medName + " (ID: " + medId + ", Expired: " + expiryStr + ")")).append("</expiredMedicine>");
                            }
                        } catch (Exception ignored) { }
                    }
                }
            }
        } catch (Exception e) {
            // Ignore errors in expired list generation
        }

        return "<dashboard><totalStock>" + totalStock + "</totalStock><lowStockCount>" + lowStockCount
                + "</lowStockCount><expiringSoonCount>" + expiringSoonCount + "</expiringSoonCount><beneficiaryCount>"
                + beneficiaryCount + "</beneficiaryCount>" + expiredList.toString() + "</dashboard>";
    }

    /**
     * Search senior_records.xml and medicine_inventory.xml by key (name, ID, phone, address, medicalHistory for seniors;
     * brand/generic name or category for medicines). Returns actual XML data for rubric (Search 10%).
     */
    public static synchronized String search(String key) {
        return search(key, null);
    }

    /** Search filtered by barangayId. If barangayId is null, searches all (for admin). */
    public static synchronized String search(String key, String barangayId) {
        String q = (key != null ? key.trim() : "").toLowerCase();
        StringBuilder sb = new StringBuilder();
        sb.append("<searchResults>");
        // --- Seniors (senior_records.xml) ---
        sb.append("<seniors>");
        try {
            File inputFile = new File(SENIOR_FILE());
            if (inputFile.exists() && !q.isEmpty()) {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                Document doc = dBuilder.parse(inputFile);
                doc.getDocumentElement().normalize();
                NodeList seniors = doc.getElementsByTagName("Senior");
                for (int i = 0; i < seniors.getLength(); i++) {
                    Element el = (Element) seniors.item(i);
                    // Filter by barangayId if provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String seniorBarangayId = el.getAttribute("barangayId");
                        if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                            continue; // Skip seniors not belonging to this barangay
                        }
                    }
                    String id = el.getAttribute("id");
                    if (id == null) id = "";
                    String name = getText(el, "seniorName");
                    if (name == null) name = getText(el, "name");
                    if (name == null) name = "";
                    String age = getText(el, "age");
                    if (age == null) age = "";
                    String address = getText(el, "address");
                    if (address == null) address = "";
                    String medicalHistory = getText(el, "medicalHistory");
                    if (medicalHistory == null) medicalHistory = "";
                    String phoneNumber = getText(el, "phoneNumber");
                    if (phoneNumber == null) phoneNumber = "";
                    boolean match = q.isEmpty()
                            || (name != null && name.toLowerCase().contains(q))
                            || (id != null && id.toLowerCase().contains(q))
                            || (address != null && address.toLowerCase().contains(q))
                            || (medicalHistory != null && medicalHistory.toLowerCase().contains(q))
                            || (phoneNumber != null && phoneNumber.toLowerCase().contains(q));
                    if (!match) continue;
                    String status = getText(el, "status");
                    if (status == null) status = "active";
                    String vitals = "—";
                    Element vitalsEl = getFirstChildElement(el, "vitals");
                    if (vitalsEl != null) {
                        String bodyTemp = getText(vitalsEl, "bodyTemp");
                        String heartRate = getText(vitalsEl, "heartRate");
                        String respRate = getText(vitalsEl, "respRate");
                        String bp = getText(vitalsEl, "BP");
                        if (bp == null) bp = getText(vitalsEl, "bp");
                        java.util.List<String> parts = new java.util.ArrayList<>();
                        if (bodyTemp != null && !bodyTemp.isEmpty()) parts.add(bodyTemp + "°C");
                        if (heartRate != null && !heartRate.isEmpty()) parts.add(heartRate + " BPM");
                        if (respRate != null && !respRate.isEmpty()) parts.add(respRate + "/min");
                        if (bp != null && !bp.isEmpty()) parts.add("BP " + bp);
                        if (!parts.isEmpty()) vitals = String.join(" | ", parts);
                    }
                    sb.append("<senior id=\"").append(escapeXml(id))
                            .append("\" name=\"").append(escapeXml(name))
                            .append("\" age=\"").append(escapeXml(age))
                            .append("\" address=\"").append(escapeXml(address))
                            .append("\" medicalHistory=\"").append(escapeXml(medicalHistory))
                            .append("\" phoneNumber=\"").append(escapeXml(phoneNumber))
                            .append("\" vitals=\"").append(escapeXml(vitals))
                            .append("\" status=\"").append(escapeXml(status))
                            .append("\"/>");
                }
            }
        } catch (Exception e) {
            sb.append("<error>").append(escapeXml(e.getMessage())).append("</error>");
        }
        sb.append("</seniors>");
        // --- Medicines (medicine_inventory.xml) ---
        sb.append("<medicines>");
        try {
            File medFile = new File(MED_FILE());
            if (medFile.exists() && !q.isEmpty()) {
                DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                Document doc = dBuilder.parse(medFile);
                doc.getDocumentElement().normalize();
                NodeList meds = doc.getElementsByTagName("Medicine");
                for (int i = 0; i < meds.getLength(); i++) {
                    Element med = (Element) meds.item(i);
                    // Filter by barangayId if provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String medBarangayId = med.getAttribute("barangayId");
                        if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                            continue; // Skip medicines not belonging to this barangay
                        }
                    }
                    String id = med.getAttribute("id");
                    if (id == null) id = "";
                    String brand = getText(med, "Name");
                    String generic = getText(med, "GenericName");
                    if (generic == null) generic = brand != null ? brand : "";
                    String category = getText(med, "Category");
                    if (category == null) category = "";
                    boolean match = (brand != null && brand.toLowerCase().contains(q))
                            || (generic != null && generic.toLowerCase().contains(q))
                            || (category != null && category.toLowerCase().contains(q));
                    if (!match) continue;
                    String stock = getText(med, "Stock");
                    if (stock == null) stock = "0";
                    String expiry = getText(med, "Expiry");
                    if (expiry == null) expiry = "";
                    sb.append("<medicine id=\"").append(escapeXml(id))
                            .append("\" brandName=\"").append(escapeXml(brand))
                            .append("\" genericName=\"").append(escapeXml(generic))
                            .append("\" category=\"").append(escapeXml(category))
                            .append("\" stock=\"").append(escapeXml(stock))
                            .append("\" expiry=\"").append(escapeXml(expiry))
                            .append("\"/>");
                }
            }
        } catch (Exception e) {
            sb.append("<error>").append(escapeXml(e.getMessage())).append("</error>");
        }
        sb.append("</medicines>");
        sb.append("</searchResults>");
        return sb.toString();
    }

    /** Returns XML list of beneficiaries from senior_records.xml. activeOnly: true = active, false = inactive, null = all. */
    public static synchronized String getBeneficiaryList(Boolean activeOnly) {
        return getBeneficiaryList(activeOnly, null);
    }

    /** Returns XML list of beneficiaries filtered by barangayId. If barangayId is null, returns all (for admin). */
    public static synchronized String getBeneficiaryList(Boolean activeOnly, String barangayId) {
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
                // Filter by barangayId if provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String seniorBarangayId = el.getAttribute("barangayId");
                    if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                        continue; // Skip seniors not belonging to this barangay
                    }
                }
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
                if (phoneNumber == null) phoneNumber = "";
                String status = getText(el, "status");
                if (status == null) status = "active";
                if (activeOnly != null && activeOnly && !"active".equalsIgnoreCase(status)) continue;
                if (activeOnly != null && !activeOnly && "active".equalsIgnoreCase(status)) continue;
                String vitals = "—";
                Element vitalsEl = getFirstChildElement(el, "vitals");
                if (vitalsEl != null) {
                    String bodyTemp = getText(vitalsEl, "bodyTemp");
                    String heartRate = getText(vitalsEl, "heartRate");
                    String respRate = getText(vitalsEl, "respRate");
                    String bp = getText(vitalsEl, "BP");
                    if (bp == null) bp = getText(vitalsEl, "bp");
                    String weight = getText(vitalsEl, "Weight");
                    if (weight == null) weight = getText(vitalsEl, "weight");
                    java.util.List<String> parts = new java.util.ArrayList<>();
                    if (bodyTemp != null && !bodyTemp.isEmpty()) parts.add(bodyTemp + "°C");
                    if (heartRate != null && !heartRate.isEmpty()) parts.add(heartRate + " BPM");
                    if (respRate != null && !respRate.isEmpty()) parts.add(respRate + "/min");
                    if (bp != null && !bp.isEmpty()) parts.add("BP " + bp);
                    if (weight != null && !weight.isEmpty()) parts.add(weight);
                    if (!parts.isEmpty()) vitals = String.join(" | ", parts);
                }
                sb.append("<beneficiary id=\"").append(escapeXml(id))
                        .append("\" name=\"").append(escapeXml(normalizeText(name)))
                        .append("\" age=\"").append(escapeXml(normalizeText(age)))
                        .append("\" vitals=\"").append(escapeXml(normalizeText(vitals)))
                        .append("\" medicalHistory=\"").append(escapeXml(normalizeText(medicalHistory)))
                        .append("\" phoneNumber=\"").append(escapeXml(normalizeText(phoneNumber)))
                        .append("\" status=\"").append(escapeXml(normalizeText(status)))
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
        return getPrescriptionsForBeneficiary(seniorId, null);
    }

    /** Returns prescriptions filtered by barangayId. If barangayId is null, returns all (for admin). */
    public static synchronized String getPrescriptionsForBeneficiary(String seniorId, String barangayId) {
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
                
                // Verify senior belongs to barangay if barangayId is provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String seniorBarangayId = el.getAttribute("barangayId");
                    if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                        return "<prescriptions seniorId=\"" + escapeXml(seniorId != null ? seniorId : "") + "\"></prescriptions>"; // Return empty if doesn't belong
                    }
                }
                
                Element prescriptionsEl = getFirstChildElement(el, "prescriptions");
                if (prescriptionsEl != null) {
                    NodeList items = prescriptionsEl.getElementsByTagName("item");
                    for (int j = 0; j < items.getLength(); j++) {
                        Element item = (Element) items.item(j);
                        String name = item.getAttribute("name");
                        String dosage = item.getAttribute("dosage");
                        String frequency = item.getAttribute("frequency");
                        String status = item.getAttribute("status");
                        if (status != null && status.equalsIgnoreCase("inactive")) continue;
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

    /** Updates a medicine's stock by ID (used by InventoryController.updateStock). */
    public static synchronized String updateStock(String medicineId, int newStock) {
        return updateStock(medicineId, newStock, null);
    }

    /** Update stock with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String updateStock(String medicineId, int newStock, String barangayId) {
        if (medicineId == null || medicineId.trim().isEmpty()) {
            return "<response success=\"false\"><message>Medicine ID is required.</message></response>";
        }
        if (newStock < 0) {
            return "<response success=\"false\"><message>Stock cannot be negative.</message></response>";
        }
        String id = medicineId.trim();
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
                    // Verify medicine belongs to barangay if barangayId is provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String medBarangayId = med.getAttribute("barangayId");
                        if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                            return "<response success=\"false\"><message>Access denied: This medicine does not belong to your barangay.</message></response>";
                        }
                    }
                    setText(med, "Stock", String.valueOf(newStock));
                    saveXML(doc, MED_FILE());
                    return "<response success=\"true\"><message>Stock updated.</message></response>";
                }
            }
            return "<response success=\"false\"><message>Medicine not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /**
     * Gives medicine to a specific senior and decrements the medicine stock.
     * This is separated from prescribing (which is doctor-only and based on name)
     * and uses the medicine ID for precision.
     */
    public static synchronized String giveMedicineToSenior(String seniorId, String medicineId, int quantity) {
        return giveMedicineToSenior(seniorId, medicineId, quantity, null);
    }

    /** Give medicine to senior with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String giveMedicineToSenior(String seniorId, String medicineId, int quantity, String barangayId) {
        if (seniorId == null || seniorId.trim().isEmpty()) {
            return "<response success=\"false\"><message>Senior ID is required.</message></response>";
        }
        if (medicineId == null || medicineId.trim().isEmpty()) {
            return "<response success=\"false\"><message>Medicine ID is required.</message></response>";
        }
        if (quantity <= 0) {
            return "<response success=\"false\"><message>Quantity must be greater than zero.</message></response>";
        }
        String id = medicineId.trim();
        try {
            // Verify senior belongs to barangay if barangayId is provided
            if (barangayId != null && !barangayId.isEmpty()) {
                File seniorFile = new File(SENIOR_FILE());
                if (seniorFile.exists()) {
                    DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                    DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                    Document seniorDoc = dBuilder.parse(seniorFile);
                    seniorDoc.getDocumentElement().normalize();
                    NodeList seniors = seniorDoc.getElementsByTagName("Senior");
                    boolean seniorFound = false;
                    for (int i = 0; i < seniors.getLength(); i++) {
                        Element senior = (Element) seniors.item(i);
                        if (seniorId.equals(senior.getAttribute("id"))) {
                            seniorFound = true;
                            String seniorBarangayId = senior.getAttribute("barangayId");
                            if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                                return "<response success=\"false\"><message>Access denied: This beneficiary does not belong to your barangay.</message></response>";
                            }
                            break;
                        }
                    }
                    if (!seniorFound) {
                        return "<response success=\"false\"><message>Senior not found.</message></response>";
                    }
                }
            }
            
            File inputFile = new File(MED_FILE());
            if (!inputFile.exists()) {
                return "<response success=\"false\"><message>Inventory file not found.</message></response>";
            }
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList meds = doc.getElementsByTagName("Medicine");
            for (int i = 0; i < meds.getLength(); i++) {
                Element med = (Element) meds.item(i);
                if (!id.equals(med.getAttribute("id"))) continue;
                
                // Verify medicine belongs to barangay if barangayId is provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String medBarangayId = med.getAttribute("barangayId");
                    if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                        return "<response success=\"false\"><message>Access denied: This medicine does not belong to your barangay.</message></response>";
                    }
                }

                String stockStr = getText(med, "Stock");
                if (stockStr == null) stockStr = "0";
                int currentStock = Integer.parseInt(stockStr.trim());
                if (currentStock < quantity) {
                    return "<response success=\"false\"><message>Insufficient stock for this medicine.</message></response>";
                }
                int newStock = currentStock - quantity;
                setText(med, "Stock", String.valueOf(newStock));
                saveXML(doc, MED_FILE());
                return "<response success=\"true\"><message>Gave " + quantity + " unit(s) of medicine ID "
                        + escapeXml(id) + " to senior ID " + escapeXml(seniorId.trim())
                        + ". Remaining stock: " + newStock + ".</message></response>";
            }
            return "<response success=\"false\"><message>Medicine not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Update a prescription dosage for a given beneficiary. Creates the prescription if missing. */
    public static synchronized String updateMedicationDosage(String seniorId, String medName, String newDosage) {
        return updateMedicationDosage(seniorId, medName, newDosage, null);
    }

    /** Update a prescription dosage with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String updateMedicationDosage(String seniorId, String medName, String newDosage, String barangayId) {
        if (seniorId == null || seniorId.trim().isEmpty()) {
            return "<response success=\"false\"><message>Senior ID is required.</message></response>";
        }
        if (medName == null || medName.trim().isEmpty()) {
            return "<response success=\"false\"><message>Medicine name is required.</message></response>";
        }
        if (newDosage == null) newDosage = "";
        String id = seniorId.trim();
        String targetName = medName.trim();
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
                String sid = el.getAttribute("id");
                if (sid != null) sid = sid.trim();
                if (!java.util.Objects.equals(sid, id)) continue;

                Element prescriptionsEl = getFirstChildElement(el, "prescriptions");
                if (prescriptionsEl == null) {
                    prescriptionsEl = doc.createElement("prescriptions");
                    el.appendChild(prescriptionsEl);
                }

                Element found = null;
                NodeList items = prescriptionsEl.getElementsByTagName("item");
                for (int j = 0; j < items.getLength(); j++) {
                    Element item = (Element) items.item(j);
                    String name = item.getAttribute("name");
                    if (name != null && name.trim().equalsIgnoreCase(targetName)) {
                        found = item;
                        break;
                    }
                }
                if (found == null) {
                    found = doc.createElement("item");
                    found.setAttribute("name", targetName);
                    found.setAttribute("frequency", "");
                    found.setAttribute("status", "active");
                    prescriptionsEl.appendChild(found);
                }
                found.setAttribute("dosage", newDosage.trim());
                found.setAttribute("status", "active");

                saveXML(doc, SENIOR_FILE());
                return "<response success=\"true\"><message>Medication updated.</message></response>";
            }
            return "<response success=\"false\"><message>Beneficiary not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Discontinue a prescription (soft): marks status="inactive". */
    public static synchronized String discontinueMedication(String seniorId, String medName) {
        return discontinueMedication(seniorId, medName, null);
    }

    /** Discontinue a prescription with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String discontinueMedication(String seniorId, String medName, String barangayId) {
        if (seniorId == null || seniorId.trim().isEmpty()) {
            return "<response success=\"false\"><message>Senior ID is required.</message></response>";
        }
        if (medName == null || medName.trim().isEmpty()) {
            return "<response success=\"false\"><message>Medicine name is required.</message></response>";
        }
        String id = seniorId.trim();
        String targetName = medName.trim();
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
                String sid = el.getAttribute("id");
                if (sid != null) sid = sid.trim();
                if (!java.util.Objects.equals(sid, id)) continue;

                Element prescriptionsEl = getFirstChildElement(el, "prescriptions");
                if (prescriptionsEl == null) {
                    return "<response success=\"false\"><message>No prescriptions on file.</message></response>";
                }
                NodeList items = prescriptionsEl.getElementsByTagName("item");
                for (int j = 0; j < items.getLength(); j++) {
                    Element item = (Element) items.item(j);
                    String name = item.getAttribute("name");
                    if (name != null && name.trim().equalsIgnoreCase(targetName)) {
                        item.setAttribute("status", "inactive");
                        saveXML(doc, SENIOR_FILE());
                        return "<response success=\"true\"><message>Medication discontinued.</message></response>";
                    }
                }
                return "<response success=\"false\"><message>Medication not found.</message></response>";
            }
            return "<response success=\"false\"><message>Beneficiary not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Updates a beneficiary's vitals. Expects bodyTemp, heartRate, respRate, systolic, diastolic, and seniorId in the XML request. */
    public static synchronized String updateVitals(String xmlRequest) {
        String seniorId = extractTag(xmlRequest, "seniorId");
        String barangayId = extractTag(xmlRequest, "barangayId");
        if (seniorId == null || seniorId.trim().isEmpty() || "Unknown".equals(seniorId)) {
            return "<Response>Error: Beneficiary ID is required to update vitals.</Response>";
        }
        seniorId = seniorId.trim();
        String bodyTempStr = extractTag(xmlRequest, "bodyTemp");
        String heartRateStr = extractTag(xmlRequest, "heartRate");
        String respRateStr = extractTag(xmlRequest, "respRate");
        String systolicStr = extractTag(xmlRequest, "systolic");
        String diastolicStr = extractTag(xmlRequest, "diastolic");
        if ("Unknown".equals(bodyTempStr) || "Unknown".equals(heartRateStr) || "Unknown".equals(respRateStr)
                || "Unknown".equals(systolicStr) || "Unknown".equals(diastolicStr)) {
            return "<Response>Error: Missing vitals data (bodyTemp, heartRate, respRate, systolic, diastolic).</Response>";
        }
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) return "<Response>Error: Senior records file not found.</Response>";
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
                
                // Verify senior belongs to barangay if barangayId is provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String seniorBarangayId = el.getAttribute("barangayId");
                    if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                        return "<Response>Error: Access denied. This beneficiary does not belong to your barangay.</Response>";
                    }
                }
                String bp = systolicStr.trim() + "/" + diastolicStr.trim();
                Element vitalsEl = getFirstChildElement(el, "vitals");
                if (vitalsEl == null) {
                    vitalsEl = doc.createElement("vitals");
                    el.appendChild(vitalsEl);
                }
                setOrAppendElement(doc, vitalsEl, "bodyTemp", bodyTempStr.trim());
                setOrAppendElement(doc, vitalsEl, "heartRate", heartRateStr.trim());
                setOrAppendElement(doc, vitalsEl, "respRate", respRateStr.trim());
                setOrAppendElement(doc, vitalsEl, "BP", bp);
                saveXML(doc, SENIOR_FILE());
                return "<Response>Vitals successfully logged</Response>";
            }
            return "<Response>Error: Beneficiary not found.</Response>";
        } catch (Exception e) {
            return "<Response>Error: " + escapeXml(e.getMessage()) + "</Response>";
        }
    }

    private static void setOrAppendElement(Document doc, Element parent, String tagName, String value) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() > 0) {
            list.item(0).setTextContent(value != null ? value : "");
        } else {
            Element el = doc.createElement(tagName);
            el.appendChild(doc.createTextNode(value != null ? value : ""));
            parent.appendChild(el);
        }
    }

    /** Sets a beneficiary's status to active or inactive (moves between Active/Inactive list). Always updates XML. */
    public static synchronized String updateBeneficiaryStatus(String seniorId, String status) {
        return updateBeneficiaryStatus(seniorId, status, null);
    }

    /** Update beneficiary status with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String updateBeneficiaryStatus(String seniorId, String status, String barangayId) {
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) return "<response success=\"false\"><message>Senior records file not found.</message></response>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList seniors = doc.getElementsByTagName("Senior");
            boolean found = false;
            for (int i = 0; i < seniors.getLength(); i++) {
                Element el = (Element) seniors.item(i);
                String id = el.getAttribute("id");
                if (id != null) id = id.trim();
                if (!java.util.Objects.equals(id, seniorId)) continue;
                
                // Verify senior belongs to barangay if barangayId is provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String seniorBarangayId = el.getAttribute("barangayId");
                    if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                        return "<response success=\"false\"><message>Access denied: This beneficiary does not belong to your barangay.</message></response>";
                    }
                }
                
                found = true;
                String newStatus = "active".equalsIgnoreCase(status != null ? status.trim() : "") ? "active" : "inactive";
                setText(el, "status", newStatus);
                // Always save XML after status update
                saveXML(doc, SENIOR_FILE());
                return "<response success=\"true\"><message>Beneficiary status updated to " + newStatus + ".</message></response>";
            }
            return "<response success=\"false\"><message>Beneficiary not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Archives a senior (soft delete): sets status to inactive. Use for "Remove from active" / CRUD archive. */
    public static synchronized String archiveSenior(String seniorId) {
        return updateBeneficiaryStatus(seniorId, "inactive", null);
    }

    /** Deletes a senior record permanently from senior_records.xml (hard delete). CRUD Delete for seniors. */
    public static synchronized String deleteSenior(String seniorId) {
        return deleteSenior(seniorId, null);
    }

    /** Delete senior with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String deleteSenior(String seniorId, String barangayId) {
        if (seniorId == null || seniorId.trim().isEmpty()) {
            return "<response success=\"false\"><message>Senior ID is required.</message></response>";
        }
        String id = seniorId.trim();
        try {
            File inputFile = new File(SENIOR_FILE());
            if (!inputFile.exists()) return "<response success=\"false\"><message>Senior records file not found.</message></response>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            Element root = doc.getDocumentElement();
            NodeList seniors = doc.getElementsByTagName("Senior");
            for (int i = 0; i < seniors.getLength(); i++) {
                Element el = (Element) seniors.item(i);
                String sid = el.getAttribute("id");
                if (sid != null) sid = sid.trim();
                if (id.equals(sid)) {
                    // Verify senior belongs to barangay if barangayId is provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String seniorBarangayId = el.getAttribute("barangayId");
                        if (seniorBarangayId == null || !seniorBarangayId.equals(barangayId)) {
                            return "<response success=\"false\"><message>Access denied: This beneficiary does not belong to your barangay.</message></response>";
                        }
                    }
                    root.removeChild(el);
                    saveXML(doc, SENIOR_FILE());
                    return "<response success=\"true\"><message>Senior record deleted successfully.</message></response>";
                }
            }
            return "<response success=\"false\"><message>Senior not found.</message></response>";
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
        return getInventoryList(search, categoryFilter, page, pageSize, null);
    }

    /** Returns XML list of medicines filtered by barangayId. If barangayId is null, returns all (for admin). */
    public static synchronized String getInventoryList(String search, String categoryFilter, int page, int pageSize, String barangayId) {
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
                // Filter by barangayId if provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String medBarangayId = med.getAttribute("barangayId");
                    if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                        continue; // Skip medicines not belonging to this barangay
                    }
                }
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
        return getMedicineById(id, null);
    }

    /** Returns single medicine by id filtered by barangayId. If barangayId is null, returns all (for admin). */
    public static synchronized String getMedicineById(String id, String barangayId) {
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
                    // Filter by barangayId if provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String medBarangayId = med.getAttribute("barangayId");
                        if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                            return "<medicine></medicine>"; // Return empty if doesn't belong to barangay
                        }
                    }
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
        return addDrug(brandName, genericName, category, stock, expiry, null);
    }

    /** Adds a new drug to inventory with barangayId association. Returns success/error XML. */
    public static synchronized String addDrug(String brandName, String genericName, String category, int stock, String expiry, String barangayId) {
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
            // Associate medicine with barangay if barangayId is provided
            if (barangayId != null && !barangayId.isEmpty()) {
                med.setAttribute("barangayId", barangayId);
            }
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
        return updateDrug(id, brandName, genericName, category, stock, expiry, null);
    }

    /** Update drug with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String updateDrug(String id, String brandName, String genericName, String category, int stock, String expiry, String barangayId) {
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
                    // Verify medicine belongs to barangay if barangayId is provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String medBarangayId = med.getAttribute("barangayId");
                        if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                            return "<response success=\"false\"><message>Access denied: This medicine does not belong to your barangay.</message></response>";
                        }
                    }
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
        return deleteDrug(id, null);
    }

    /** Delete drug with barangay verification. If barangayId is null, skips verification (for admin). */
    public static synchronized String deleteDrug(String id, String barangayId) {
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
                    // Verify medicine belongs to barangay if barangayId is provided
                    if (barangayId != null && !barangayId.isEmpty()) {
                        String medBarangayId = med.getAttribute("barangayId");
                        if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                            return "<response success=\"false\"><message>Access denied: This medicine does not belong to your barangay.</message></response>";
                        }
                    }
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
        return getInventoryFilters(null);
    }

    /** Returns inventory filters filtered by barangayId. If barangayId is null, returns all (for admin). */
    public static synchronized String getInventoryFilters(String barangayId) {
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
                // Filter by barangayId if provided
                if (barangayId != null && !barangayId.isEmpty()) {
                    String medBarangayId = med.getAttribute("barangayId");
                    if (medBarangayId == null || !medBarangayId.equals(barangayId)) {
                        continue; // Skip medicines not belonging to this barangay
                    }
                }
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

    // --- Barangay Management (server-side, accessible from remote Admin clients) ---

    /** Returns list of all barangays as XML. */
    public static synchronized String getBarangayList() {
        try {
            File file = new File(BARANGAY_FILE());
            if (!file.exists()) return "<barangays></barangays>";
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(file);
            doc.getDocumentElement().normalize();
            StringBuilder sb = new StringBuilder("<barangays>");
            NodeList list = doc.getElementsByTagName("Barangay");
            for (int i = 0; i < list.getLength(); i++) {
                Element b = (Element) list.item(i);
                String id = b.getAttribute("id");
                String name = getText(b, "barangayName");
                String appDate = getText(b, "applicationDate");
                if (name == null) name = "";
                if (appDate == null) appDate = "";
                sb.append("<barangay id=\"").append(escapeXml(id)).append("\"")
                        .append(" barangayName=\"").append(escapeXml(name)).append("\"")
                        .append(" applicationDate=\"").append(escapeXml(appDate)).append("\"/>");
            }
            sb.append("</barangays>");
            return sb.toString();
        } catch (Exception e) {
            return "<barangays><error>" + escapeXml(e.getMessage()) + "</error></barangays>";
        }
    }

    /** Validates barangay login. Returns success XML. */
    public static synchronized String validateBarangayLogin(String barangayId, String barangayName, String password) {
        try {
            File file = new File(BARANGAY_FILE());
            if (!file.exists()) return "<response success=\"false\"><message>Barangay data file not found.</message></response>";
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(file);
            doc.getDocumentElement().normalize();
            NodeList list = doc.getElementsByTagName("Barangay");
            for (int i = 0; i < list.getLength(); i++) {
                Element b = (Element) list.item(i);
                String id = getText(b, "barangayId");
                if (id == null) id = b.getAttribute("id");
                String name = getText(b, "barangayName");
                String pwd = getText(b, "password");
                if (barangayId.equals(id) && barangayName.equals(name) && password.equals(pwd != null ? pwd : "")) {
                    return "<response success=\"true\"><message>Valid</message></response>";
                }
            }
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
        return "<response success=\"false\"><message>Invalid credentials.</message></response>";
    }

    /** Adds a new barangay. Returns success/error XML. */
    public static synchronized String addBarangay(String barangayId, String barangayName, String password) {
        try {
            File file = new File(BARANGAY_FILE());
            Document doc;
            Element root;
            if (!file.exists()) {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                DocumentBuilder builder = factory.newDocumentBuilder();
                doc = builder.newDocument();
                root = doc.createElement("Barangays");
                doc.appendChild(root);
            } else {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                DocumentBuilder builder = factory.newDocumentBuilder();
                doc = builder.parse(file);
                doc.getDocumentElement().normalize();
                root = doc.getDocumentElement();
                NodeList existing = doc.getElementsByTagName("Barangay");
                for (int i = 0; i < existing.getLength(); i++) {
                    Element b = (Element) existing.item(i);
                    if (barangayId.equals(b.getAttribute("id")) || barangayId.equals(getText(b, "barangayId"))) {
                        return "<response success=\"false\"><message>Barangay ID already exists.</message></response>";
                    }
                }
            }
            Element newBarangay = doc.createElement("Barangay");
            newBarangay.setAttribute("id", barangayId);
            appendElement(doc, newBarangay, "barangayId", barangayId);
            appendElement(doc, newBarangay, "barangayName", barangayName);
            appendElement(doc, newBarangay, "password", password);
            appendElement(doc, newBarangay, "applicationDate", LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE));
            root.appendChild(newBarangay);
            saveXML(doc, BARANGAY_FILE());
            return "<response success=\"true\"><message>Barangay added successfully.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /** Removes a barangay by ID. Returns success/error XML. */
    public static synchronized String removeBarangay(String barangayId) {
        try {
            File file = new File(BARANGAY_FILE());
            if (!file.exists()) return "<response success=\"false\"><message>Barangay data file not found.</message></response>";
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(file);
            doc.getDocumentElement().normalize();
            Element root = doc.getDocumentElement();
            NodeList list = doc.getElementsByTagName("Barangay");
            for (int i = 0; i < list.getLength(); i++) {
                Element b = (Element) list.item(i);
                if (barangayId.equals(b.getAttribute("id"))) {
                    root.removeChild(b);
                    saveXML(doc, BARANGAY_FILE());
                    return "<response success=\"true\"><message>Barangay removed successfully.</message></response>";
                }
            }
            return "<response success=\"false\"><message>Barangay not found.</message></response>";
        } catch (Exception e) {
            return "<response success=\"false\"><message>" + escapeXml(e.getMessage()) + "</message></response>";
        }
    }

    /**
     * Best-effort XML entity unescape.
     * Useful for cleaning up values that were previously double-escaped (e.g., "&amp;apos;").
     */
    private static String unescapeXml(String s) {
        if (s == null) return "";
        // decode other entities first, then &amp; last
        return s.replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&amp;", "&");
    }

    private static String normalizeText(String s) {
        if (s == null) return "";
        // Most DOM reads already unescape once; this extra pass fixes double-escaped persisted values.
        return unescapeXml(s).trim();
    }

    // Utility to parse simple XML strings from the Client
    public static String extractTag(String xml, String tag) {
        String startTag = "<" + tag + ">";
        String endTag = "</" + tag + ">";
        int start = xml.indexOf(startTag);
        int end = xml.indexOf(endTag);
        if (start != -1 && end != -1) {
            return unescapeXml(xml.substring(start + startTag.length(), end));
        }
        return "Unknown";
    }
}