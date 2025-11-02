package com.example.livix.models;

// Import Firebase Timestamp for accurate date tracking
import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class ComplaintsModel {
    private String id;
    private String residentId; // ID of the resident who submitted it (e.g., Firebase UID)
    private String title;
    private String description;
    private String imageUrl; // URL of the uploaded photo
    private String status; // Open, In Progress, Resolved

    // Automatically set by the server when the document is created/updated
    @ServerTimestamp
    private Date timestamp;

    // Required public empty constructor for Firestore automatic data mapping
    public ComplaintsModel() {}

    // Constructor for creating a new complaint
    public ComplaintsModel(String residentId, String title, String description, String imageUrl) {
        this.residentId = residentId;
        this.title = title;
        this.description = description;
        this.imageUrl = imageUrl;
        this.status = "Open"; // Default status upon creation
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getResidentId() { return residentId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getImageUrl() { return imageUrl; }
    public String getStatus() { return status; }

    public void setStatus(String status) { this.status = status; }

    // Use Date for Firebase Timestamp
    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    // Optional: for displaying to committees
    public String getResidentName() { return residentId; } // Replace with actual resident name retrieval if possible
}
