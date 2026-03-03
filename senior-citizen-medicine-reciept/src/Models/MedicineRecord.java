package Models;

/**
 * Represents a single medicine/drug entry from inventory (for list and view).
 * Data matches medicine_inventory.xml: Name, GenericName, Category, Stock, Expiry.
 */
public class MedicineRecord {
    private String id;
    private String brandName;
    private String genericName;
    private String category;
    private int stock;
    private String expiry;

    public MedicineRecord(String id, String brandName, String genericName, String category, int stock, String expiry) {
        this.id = id;
        this.brandName = brandName != null ? brandName : "";
        this.genericName = genericName != null ? genericName : "";
        this.category = category != null ? category : "";
        this.stock = stock;
        this.expiry = expiry != null ? expiry : "";
    }

    public String getId() { return id; }
    public String getBrandName() { return brandName; }
    public String getGenericName() { return genericName; }
    public String getCategory() { return category; }
    public int getStock() { return stock; }
    public String getExpiry() { return expiry; }
}
