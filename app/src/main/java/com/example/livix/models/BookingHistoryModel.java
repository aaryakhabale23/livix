package com.example.livix.models;

public class BookingHistoryModel {
    private String bookingId;
    private String amenityName;
    private long startTime;
    private long endTime;
    // Add status if you want to display it (e.g., CONFIRMED, CANCELLED)

    public BookingHistoryModel() {}

    public BookingHistoryModel(String bookingId, String amenityName, long startTime, long endTime) {
        this.bookingId = bookingId;
        this.amenityName = amenityName;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Getters
    public String getBookingId() { return bookingId; }
    public String getAmenityName() { return amenityName; }
    public long getStartTime() { return startTime; }
    public long getEndTime() { return endTime; }
    // No setters needed as this model is populated once from Firestore.
}