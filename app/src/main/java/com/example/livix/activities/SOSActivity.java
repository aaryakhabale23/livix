package com.example.livix.activities;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import com.example.livix.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SOSActivity extends AppCompatActivity {

    private static final String TAG = "SOSActivity";
    private Button btnSosTrigger;
    private TextView txtStatus;

    private FirebaseFirestore db;
    private String authenticatedUserId;
    private String residentName;

    // Handler for long-press detection
    private Handler handler = new Handler();
    private boolean isLongPressed = false;
    private final long LONG_PRESS_DURATION = 2000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);

        db = FirebaseFirestore.getInstance();
        authenticatedUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() : null;

        // Use a placeholder name; replace with actual user profile data fetching
        residentName = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getDisplayName() : "Unknown Resident";


        btnSosTrigger = findViewById(R.id.btnSosTrigger);
        txtStatus = findViewById(R.id.txtStatus);

        setupSosListener();
    }

    private void setupSosListener() {
        btnSosTrigger.setOnTouchListener((v, event) -> {
            if (authenticatedUserId == null) {
                Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
                return true;
            }

            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    // Start timer for long press
                    handler.postDelayed(mLongPressed, LONG_PRESS_DURATION);
                    isLongPressed = false;
                    v.setPressed(true);
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    // Stop timer and handle action
                    handler.removeCallbacks(mLongPressed);
                    v.setPressed(false);

                    if (!isLongPressed) {
                        Toast.makeText(this, "Hold the button for 2 seconds to activate SOS.", Toast.LENGTH_SHORT).show();
                    }
                    return true;
            }
            return false;
        });
    }

    private Runnable mLongPressed = new Runnable() {
        public void run() {
            isLongPressed = true;
            triggerSosAlert();
        }
    };

    private void triggerSosAlert() {
        txtStatus.setText("Status: ACTIVATING...");

        // 1. Get Location (MOCK: Replace with real GPS fetching logic)
        String mockLocation = "B-302 (Near Gate 2)"; // Use Flat number or last known GPS
        Log.d(TAG, "SOS Triggered! Location: " + mockLocation);

        // 2. Save Alert to Firestore
        Map<String, Object> alertData = new HashMap<>();
        alertData.put("residentId", authenticatedUserId);
        alertData.put("residentName", residentName);
        alertData.put("timestamp", System.currentTimeMillis());
        alertData.put("location", mockLocation);
        alertData.put("status", "ACTIVE");

        db.collection("SOSAlerts").document()
                .set(alertData)
                .addOnSuccessListener(aVoid -> {
                    txtStatus.setText("Status: ALERT ACTIVE. Security Notified!");
                    Toast.makeText(this, "Emergency Alert Sent!", Toast.LENGTH_LONG).show();

                    db.collection("SOSAlerts").document()
                            .set(alertData)
                            .addOnSuccessListener(aVoid1 -> {
                                txtStatus.setText("Status: ALERT ACTIVE. Security Notified!");
                                Toast.makeText(this, "Emergency Alert Sent!", Toast.LENGTH_LONG).show();

                                // CRITICAL: Call the function to handle external notifications
                                notifyEmergencyContacts();

                                // NOTE: The Guard Dashboard's job is simply to listen to changes
                                // in the 'SOSAlerts' collection using a Firestore Snapshot Listener.
                                // The Guard's app will automatically see this new document.
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to send SOS alert to Firestore: ", e);
                                txtStatus.setText("Status: ALERT FAILED. Check connection.");
                                Toast.makeText(this, "SOS Failed! Check connection or rules.", Toast.LENGTH_LONG).show();
                            });
                    notifyEmergencyContacts();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to send SOS alert to Firestore: ", e);
                    txtStatus.setText("Status: ALERT FAILED. Check connection.");
                    Toast.makeText(this, "SOS Failed! Check connection or rules.", Toast.LENGTH_LONG).show();
                });
    }


    private void notifyEmergencyContacts() {
        // In a real application, this would fetch the array of contacts from the
        // user's profile and loop through them to send SMS via SmsManager, or use
        // a service like Twilio or Firebase Cloud Functions for external notifications.

        String message = "EMERGENCY ALERT: " + residentName + " needs immediate help at: " + getMockLocation();

        // Mocking the SMS/Email notification process via Logcat:
        Log.w(TAG, "EXTERNAL ALERT TRIGGERED (MOCK SMS): " + message);

        // Example: Fetch contacts from user profile (You need to implement this part)
        List<String> emergencyContacts = getEmergencyContactNumbers();

        if (emergencyContacts.isEmpty()) {
            Log.w(TAG, "No emergency contacts found for this resident.");
            return;
        }

        // This section simulates sending an SMS for each contact:
        for (String number : emergencyContacts) {
            // NOTE: To send a real SMS, you need the SEND_SMS permission,
            // and you must use SmsManager (which is complex).
            Log.i(TAG, "SMS Sent to: " + number + " with message: " + message);
        }
    }

    // Helper function to simulate fetching contacts from Firestore/Local DB
    private List<String> getEmergencyContactNumbers() {
        // TODO: Implement actual Firestore/Local DB fetch here

        // MOCK DATA for demonstration
        List<String> contacts = new ArrayList<>();
        contacts.add("+919876543210 (Family)");
        contacts.add("+919999911111 (Neighbor)");
        return contacts;
    }

    // Helper function to return the location used in the alert
    private String getMockLocation() {
        // NOTE: If you fetch user data from a 'users' collection, use their known address/flat number here.
        return "Flat B-302, Livix Apartments";
    }
}