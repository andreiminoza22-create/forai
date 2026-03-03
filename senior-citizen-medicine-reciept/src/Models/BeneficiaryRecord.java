package Models;

/**
 * One row for the Beneficiary List table (from senior_records.xml).
 */
public class BeneficiaryRecord {
    private String id;
    private String name;
    private String age;
    private String vitals;
    private String medicalHistory;
    private String phoneNumber;
    private String status;

    public BeneficiaryRecord(String id, String name, String age, String vitals, String medicalHistory, String phoneNumber, String status) {
        this.id = id != null ? id : "";
        this.name = name != null ? name : "";
        this.age = age != null ? age : "";
        this.vitals = vitals != null ? vitals : "—";
        this.medicalHistory = medicalHistory != null ? medicalHistory : "";
        this.phoneNumber = phoneNumber != null ? phoneNumber : "";
        this.status = status != null ? status : "active";
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAge() { return age; }
    public String getVitals() { return vitals; }
    public String getMedicalHistory() { return medicalHistory; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getStatus() { return status; }
}
