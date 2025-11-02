package com.example.livix.models;

public class VisitorsModel {
    private String id;
    private String residentId; // NEW: Required for saving/filtering with rules
    private String name, phone, purpose;
    private long timestamp, validTill; // Renamed validity to validTill for consistency with Firestore data type

    // Required for Firestore
    public VisitorsModel() {}

    // Primary Constructor
    public VisitorsModel(String id, String residentId, String name, String phone, String purpose, long timestamp, long validTill) {
        this.id = id;
        this.residentId = residentId;
        this.name = name;
        this.phone = phone;
        this.purpose = purpose;
        this.timestamp = timestamp;
        this.validTill = validTill;
    }

    // --- Getters ---
    public String getId() { return id; }
    public String getResidentId() { return residentId; } // NEW Getter
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getPurpose() { return purpose; }
    public long getTimestamp() { return timestamp; }
    public long getValidTill() { return validTill; } // Renamed getter

    // --- Setters (Essential for d.toObject mapping) ---
    public void setId(String id) { this.id = id; }
    public void setResidentId(String residentId) { this.residentId = residentId; } // NEW Setter
    public void setName(String name) { this.name = name; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setValidTill(long validTill) { this.validTill = validTill; } // Renamed setter
}