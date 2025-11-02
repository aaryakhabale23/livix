package com.example.livix.activities;

// ... (Imports remain the same) ...

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.livix.R;
import com.example.livix.adapters.BookingHistoryAdapter;
import com.example.livix.adapters.TimeSlotAdapter;
import com.example.livix.models.BookingHistoryModel;
import com.example.livix.models.TimeSlotModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class AmenitiesActivity extends AppCompatActivity
        implements TimeSlotAdapter.OnSlotClickListener {

    private static final String TAG = "AmenitiesActivity";

    private FirebaseFirestore db;
    private String authenticatedUserId;
    private EditText edtBookingDate;
    private Spinner spinnerAmenities;
    private RecyclerView recyclerTimeSlots;
    private RecyclerView recyclerBookingHistory;

    // We keep the adapter instance, but remove the global list reference
    private TimeSlotAdapter timeSlotAdapter;

    private String selectedAmenityId = null;
    private Calendar selectedDate = null;

    // Configuration defaults
    private static final int DEFAULT_SLOT_DURATION_MINUTES = 60;
    private static final int DEFAULT_START_HOUR = 8;
    private static final int DEFAULT_END_HOUR = 22;

    private final List<String> amenityDisplayNames = new ArrayList<>();
    private final List<String> amenityIDsInOrder = new ArrayList<>();
    private final Map<String, Map<String, Object>> amenityConfigs = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_amenities);

        // --- Initialization and Auth Check ---
        db = FirebaseFirestore.getInstance();
        authenticatedUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() :
                null;

        if (authenticatedUserId == null) {
            Toast.makeText(this, "Please log in to book amenities.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // 2. Initialize Views
        edtBookingDate = findViewById(R.id.edtBookingDate);
        spinnerAmenities = findViewById(R.id.spinnerAmenities);
        recyclerTimeSlots = findViewById(R.id.recyclerTimeSlots);
        recyclerBookingHistory = findViewById(R.id.recyclerBookingHistory);

        // 3. Setup RecyclerViews
        recyclerTimeSlots.setLayoutManager(new GridLayoutManager(this, 3));

        // CRITICAL: Initialize adapter with a new empty list.
        timeSlotAdapter = new TimeSlotAdapter(this, new ArrayList<>());
        timeSlotAdapter.setOnSlotClickListener(this);
        recyclerTimeSlots.setAdapter(timeSlotAdapter);

        recyclerBookingHistory.setLayoutManager(new GridLayoutManager(this, 1));

        // 4. Load Amenities Configuration First
        loadAmenityConfigs();

        // 5. Setup Listeners
        edtBookingDate.setOnClickListener(this::showDatePickerDialog);

        loadBookingHistory();
    }

    private void loadAmenityConfigs() {
        db.collection("Amenities")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    amenityDisplayNames.add("Select Amenity"); // Index 0

                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        String id = doc.getId();
                        String name = doc.getString("name");

                        if (name != null) {
                            amenityConfigs.put(id, doc.getData());
                            amenityDisplayNames.add(name);
                            amenityIDsInOrder.add(id);
                        }
                    }
                    setupAmenitySpinner();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load amenity configs: ", e);
                    Toast.makeText(this, "Failed to load amenities list. Check rules!", Toast.LENGTH_LONG).show();
                });
    }

    private void setupAmenitySpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, amenityDisplayNames);
        spinnerAmenities.setAdapter(adapter);

        spinnerAmenities.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) {
                    String selectedName = parent.getItemAtPosition(position).toString();
                    selectedAmenityId = amenityIDsInOrder.get(position - 1);

                    if (selectedDate != null) {
                        loadSlotsForDate();
                    }
                } else {
                    selectedAmenityId = null;
                    // When 'Select Amenity' is picked, clear the slots display immediately
                    timeSlotAdapter.updateSlots(new ArrayList<>());
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedAmenityId = null;
            }
        });
    }

    private void showDatePickerDialog(View v) {
        // ... (showDatePickerDialog is correct) ...
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dpd = new DatePickerDialog(this, (view, y, m, d) -> {
            selectedDate = Calendar.getInstance();
            selectedDate.set(y, m, d, 0, 0, 0);
            selectedDate.set(Calendar.SECOND, 0);
            selectedDate.set(Calendar.MILLISECOND, 0);

            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            edtBookingDate.setText(sdf.format(selectedDate.getTime()));

            if (selectedAmenityId != null) {
                loadSlotsForDate();
            }

        }, year, month, day);

        dpd.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dpd.show();
    }

    // *************************************************************************
    // ** THE CORE LOGIC FIX IS HERE **
    // *************************************************************************

    private void loadSlotsForDate() {
        if (selectedAmenityId == null || selectedDate == null) {
            return;
        }

        Map<String, Object> config = amenityConfigs.get(selectedAmenityId);
        if (config == null) {
            Toast.makeText(this, "Amenity configuration not found.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Generate ALL Possible Slots (This list remains pristine)
        List<TimeSlotModel> allPossibleSlots = generateTimeSlots(selectedDate, config);

        // 2. Define the bounds for the entire selected day
        long startOfDay = selectedDate.getTimeInMillis();
        long endOfDay = startOfDay + TimeUnit.DAYS.toMillis(1);

        // 3. Query Firestore for Booked Slots
        db.collection("Bookings")
                .whereEqualTo("amenityId", selectedAmenityId)
                .whereGreaterThanOrEqualTo("startTime", startOfDay)
                .whereLessThan("startTime", endOfDay)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // 4. Update slot statuses and refresh UI (THIS IS THE ONLY CALL)
                        updateSlotAvailability(allPossibleSlots, task.getResult());

                    } else {
                        Log.e(TAG, "Error fetching bookings:", task.getException());
                        Toast.makeText(this, "Failed to load conflict data. Displaying all as AVAILABLE.", Toast.LENGTH_LONG).show();

                        // Fallback: Display generated slots, ignoring conflict status
                        timeSlotAdapter.updateSlots(allPossibleSlots);
                    }
                });
    }

    private List<TimeSlotModel> generateTimeSlots(Calendar date, Map<String, Object> config) {
        // ... (generateTimeSlots is correct and remains the same) ...
        List<TimeSlotModel> slots = new ArrayList<>();

        Map<String, Object> operatingHours = (Map<String, Object>) config.getOrDefault("operatingHours", new HashMap<>());

        int slotDuration = ((Number) config.getOrDefault("slotDurationMinutes", (long) DEFAULT_SLOT_DURATION_MINUTES)).intValue();
        int startHour = ((Number) operatingHours.getOrDefault("start", (long) DEFAULT_START_HOUR)).intValue();
        int endHour = ((Number) operatingHours.getOrDefault("end", (long) DEFAULT_END_HOUR)).intValue();

        Log.d(TAG, "Config: Duration=" + slotDuration + ", StartHour=" + startHour + ", EndHour=" + endHour);

        Calendar currentSlotTime = (Calendar) date.clone();
        currentSlotTime.set(Calendar.HOUR_OF_DAY, startHour);
        currentSlotTime.set(Calendar.MINUTE, 0);
        currentSlotTime.set(Calendar.SECOND, 0);

        Calendar endTimeBoundary = (Calendar) date.clone();
        endTimeBoundary.set(Calendar.HOUR_OF_DAY, endHour);
        endTimeBoundary.set(Calendar.MINUTE, 0);

        if (endHour <= startHour) {
            endTimeBoundary.add(Calendar.DAY_OF_YEAR, 1);
        }

        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        long now = System.currentTimeMillis();

        while (currentSlotTime.before(endTimeBoundary)) {
            long startTimeMillis = currentSlotTime.getTimeInMillis();

            Calendar slotEndTime = (Calendar) currentSlotTime.clone();
            slotEndTime.add(Calendar.MINUTE, slotDuration);
            long endTimeMillis = slotEndTime.getTimeInMillis();

            currentSlotTime.add(Calendar.MINUTE, slotDuration);

            String status = "AVAILABLE";
            if (slotEndTime.getTimeInMillis() < now) {
                status = "UNAVAILABLE";
            }

            String slotTimeStr = timeFormat.format(new Date(startTimeMillis));
            slots.add(new TimeSlotModel(slotTimeStr, startTimeMillis, endTimeMillis, status));
        }

        Log.d(TAG, "Slots Generated: " + slots.size());

        return slots;
    }

    // *************************************************************************
    // ** THE ADAPTER UPDATE LOGIC IS NOW CLEAN AND RELIABLE **
    // *************************************************************************

    private void updateSlotAvailability(List<TimeSlotModel> possibleSlots, QuerySnapshot bookedSnapshot) {
        // We use the possibleSlots list as the base and modify it in place

        // Loop through every possible slot generated (e.g., 8:00, 9:00, 10:00...)
        for (TimeSlotModel slot : possibleSlots) {

            // 1. Skip slots already marked UNAVAILABLE (in the past)
            if (slot.getStatus().equals("UNAVAILABLE")) {
                continue;
            }

            // 2. Loop through every BOOKED document from Firestore
            for (DocumentSnapshot bookingDoc : bookedSnapshot.getDocuments()) {
                Long bookingStart = bookingDoc.getLong("startTime");
                String resident = bookingDoc.getString("residentId");
                String status = bookingDoc.getString("status");

                if (bookingStart != null && status != null && status.equals("CONFIRMED")) {

                    // Check if the booking START time matches the slot's START time
                    if (bookingStart.equals(slot.getStartTimeMillis())) {

                        // Set the status based on who booked it
                        if (resident != null && resident.equals(authenticatedUserId)) {
                            slot.setStatus("MINE");
                        } else {
                            slot.setStatus("BOOKED");
                        }
                        // CRITICAL: Stop checking other bookings for this slot and move to the next possible slot.
                        break;
                    }
                }
            }
        }

        // 3. Update the adapter with the FINAL processed list ONLY ONCE.
        timeSlotAdapter.updateSlots(possibleSlots);
        Log.d(TAG, "Final Slots Displayed: " + possibleSlots.size());

        if (possibleSlots.isEmpty()) {
            Toast.makeText(this, "No slots available for display. Check operating hours.", Toast.LENGTH_LONG).show();
        }
    }

    // *************************************************************************
    // ** EXECUTION LOGIC **
    // *************************************************************************

    // @Override onSlotClick, showBookingConfirmationDialog, attemptBooking,
    // executeCancellation, loadBookingHistory are retained as correct.

    // ... (rest of the code is unchanged) ...


    @Override
    public void onSlotClick(TimeSlotModel slot) {
        if (slot.getStatus().equals("AVAILABLE")) {
            showBookingConfirmationDialog(slot);
        } else if (slot.getStatus().equals("UNAVAILABLE")) {
            Toast.makeText(this, "This slot is in the past and cannot be booked.", Toast.LENGTH_SHORT).show();
        } else if (slot.getStatus().equals("MINE")) {
            Toast.makeText(this, "Your slot. View/Cancel in Booking History below.", Toast.LENGTH_SHORT).show();
        } else if (slot.getStatus().equals("BOOKED")) {
            Toast.makeText(this, "This slot is already booked by another resident.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showBookingConfirmationDialog(TimeSlotModel slot) {
        String amenityName = spinnerAmenities.getSelectedItem().toString();
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        String timeString = timeFormat.format(new Date(slot.getStartTimeMillis()));

        new android.app.AlertDialog.Builder(this)
                .setTitle("Confirm Booking")
                .setMessage("Do you want to book " + amenityName + " at " + timeString + "?")
                .setPositiveButton("Book (OK)", (dialog, which) -> {
                    attemptBooking(slot);
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .show();
    }

    private void attemptBooking(TimeSlotModel slot) {
        if (selectedAmenityId == null) {
            Toast.makeText(this, "Error: No amenity selected.", Toast.LENGTH_SHORT).show();
            return;
        }

        String newBookingId = db.collection("Bookings").document().getId();

        Map<String, Object> bookingData = new HashMap<>();

        bookingData.put("bookingId", newBookingId);
        bookingData.put("amenityId", selectedAmenityId);
        bookingData.put("residentId", authenticatedUserId);

        String residentName = FirebaseAuth.getInstance().getCurrentUser().getDisplayName();
        bookingData.put("residentName", residentName != null ? residentName : "Resident");

        bookingData.put("startTime", slot.getStartTimeMillis());
        bookingData.put("endTime", slot.getEndTimeMillis());
        bookingData.put("createdAt", System.currentTimeMillis());
        bookingData.put("status", "CONFIRMED");

        db.collection("Bookings").document(newBookingId).set(bookingData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(AmenitiesActivity.this,
                            "SUCCESS! Slot booked for " + slot.getSlotTime(), Toast.LENGTH_LONG).show();

                    // CRITICAL FIX: Refresh BOTH UI components after successful WRITE
                    loadSlotsForDate();
                    loadBookingHistory();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Booking failed: ", e);
                    Toast.makeText(AmenitiesActivity.this,
                            "Booking Failed: Rule Violation or Index Error.", Toast.LENGTH_LONG).show();
                });
    }

    public void executeCancellation(String bookingIdToDelete) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Confirm Cancellation")
                .setMessage("Are you sure you want to cancel this booking? (Must be >3 hours prior)")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    db.collection("Bookings").document(bookingIdToDelete).delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(AmenitiesActivity.this, "Booking CANCELLED successfully.", Toast.LENGTH_LONG).show();
                                loadSlotsForDate();
                                loadBookingHistory();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Cancellation failed: ", e);
                                Toast.makeText(AmenitiesActivity.this,
                                        "Cancellation Failed! Must cancel at least 3 hours prior.", Toast.LENGTH_LONG).show();
                            });
                })
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void loadBookingHistory() {
        RecyclerView recyclerHistory = findViewById(R.id.recyclerBookingHistory);

        if (authenticatedUserId == null) return;

        db.collection("Bookings")
                .whereEqualTo("residentId", authenticatedUserId)
                .orderBy("startTime", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<BookingHistoryModel> historyList = new ArrayList<>();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {

                        String amenityId = doc.getString("amenityId");
                        String amenityName = "Unknown Amenity";

                        if (amenityId != null && amenityConfigs.containsKey(amenityId)) {
                            amenityName = amenityConfigs.get(amenityId).getOrDefault("name", "Unknown Amenity").toString();
                        }

                        historyList.add(new BookingHistoryModel(
                                doc.getString("bookingId"),
                                amenityName,
                                doc.getLong("startTime"),
                                doc.getLong("endTime")
                        ));
                    }

                    BookingHistoryAdapter historyAdapter = new BookingHistoryAdapter(AmenitiesActivity.this, historyList);
                    recyclerHistory.setAdapter(historyAdapter);
                    historyAdapter.setOnCancelListener(this::executeCancellation);

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "History Load FAILED: ", e);
                    Toast.makeText(this, "History failed to load. Check Index/Rules.", Toast.LENGTH_LONG).show();
                });
    }
}