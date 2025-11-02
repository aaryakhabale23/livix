package com.example.livix.models;

public class EmergencyContactModel {
    private String id;
    private String name;
    private String phone;
    // Note: Add isPrimary if you need it, but not used in this core logic.

    public EmergencyContactModel() {}

    public EmergencyContactModel(String id, String name, String phone) {
        this.id = id;
        this.name = name;
        this.phone = phone;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }

    // Setters required for Firestore to map object data
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setPhone(String phone) { this.phone = phone; }
}