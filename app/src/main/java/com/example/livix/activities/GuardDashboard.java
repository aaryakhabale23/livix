package com.example.livix.activities;

import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.livix.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;


public class GuardDashboard extends AppCompatActivity {

    private FirebaseFirestore db;
    private String authenticatedUserId;
    private String residentName;
    private static final String TAG = "GuardDashboard";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_guard_dashboard);

        db = FirebaseFirestore.getInstance();
        authenticatedUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() : null;

        // Use a placeholder name; replace with actual user profile data fetching
        residentName = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getDisplayName() : "Unknown Resident";

    }

    // GuardDashboardActivity.java (Conceptual Code for Guard App)

    private void listenForSosAlerts() {
        db.collection("SOSAlerts")
                .whereEqualTo("status", "ACTIVE") // Only listen for unresolved alerts
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.w(TAG, "Guard Listener failed: " + e.getMessage());
                        return;
                    }

                    if (snapshots != null) {
                        // List<AlertModel> activeAlerts = new ArrayList<>();
                        // Process the changes, update UI (e.g., flash the screen, play a loud sound)
                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.ADDED) {

                                String name = dc.getDocument().getString("residentName");
                                String location = dc.getDocument().getString("location");

                                // ALERT TRIGGERED IN GUARD APP UI
                                showActiveAlertNotification("!!! NEW SOS ALERT !!!", name + " at " + location);
                            }
                        }
                    }
                });
    }

    private void showActiveAlertNotification(String title, String message) {
        // This is where the Guard App would play a loud sound or vibrate
        // to ensure the alert is not missed.
        Log.e(TAG, title + " - " + message);
    }
}