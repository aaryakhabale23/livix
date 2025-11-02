package com.example.livix.models;

public class TimeSlotModel {
    private String id; // Keep the ID field for flexibility
    private String residentId; // Add resident ID if you want to store it in the model
    private String slotTime; // e.g., "09:00 AM"
    private long startTimeMillis; // Start time as a Unix timestamp
    private long endTimeMillis;   // End time as a Unix timestamp
    private String status;      // "AVAILABLE", "BOOKED", "MINE", or "UNAVAILABLE"

    // Required empty constructor for Firestore
    public TimeSlotModel() {}

    // Primary Constructor
    public TimeSlotModel(String slotTime, long startTimeMillis, long endTimeMillis, String status) {
        this.slotTime = slotTime;
        this.startTimeMillis = startTimeMillis;
        this.endTimeMillis = endTimeMillis;
        this.status = status;
    }

    // Getters
    public String getId() { return id; }
    public String getSlotTime() { return slotTime; }
    public long getStartTimeMillis() { return startTimeMillis; }
    public long getEndTimeMillis() { return endTimeMillis; }
    public String getStatus() { return status; }

    // Setters (Essential for d.toObject mapping)
    public void setId(String id) { this.id = id; }
    public void setSlotTime(String slotTime) { this.slotTime = slotTime; }
    public void setStartTimeMillis(long startTimeMillis) { this.startTimeMillis = startTimeMillis; }
    public void setEndTimeMillis(long endTimeMillis) { this.endTimeMillis = endTimeMillis; }
    public void setStatus(String status) { this.status = status; }
}