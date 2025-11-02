package com.example.livix.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.livix.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class ResidentDashboard extends AppCompatActivity {

    private static final String TAG = "ResidentDashboard";

    private LinearLayout cardVisitors, cardComplaints, cardAmenities, cardSOS, cardNoticeBoard;
    private TextView tvResidentName, tvFlatDetails;
    private ImageButton btnSettings;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private static final String USERS_COLLECTION = "users";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resident_dashboard);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // 1. Initialize Views
        tvResidentName = findViewById(R.id.tvResidentName);
        tvFlatDetails = findViewById(R.id.tvFlatDetails);
        btnSettings = findViewById(R.id.btnSettings);

        cardVisitors = findViewById(R.id.cardVisitors);
        cardComplaints = findViewById(R.id.cardComplaints);
        cardAmenities = findViewById(R.id.cardAmenities);
        cardSOS = findViewById(R.id.cardSOS);
        cardNoticeBoard = findViewById(R.id.cardNoticeBoard);

        if (currentUser != null) {
            loadResidentDetails();
        }

        // 3. Setup Navigation Listeners
        cardVisitors.setOnClickListener(v -> startActivity(new Intent(this, VisitorsActivity.class)));
        cardComplaints.setOnClickListener(v -> startActivity(new Intent(this, ComplaintsActivity.class)));
        cardAmenities.setOnClickListener(v -> startActivity(new Intent(this, AmenitiesActivity.class)));
        cardSOS.setOnClickListener(v -> startActivity(new Intent(this, SOSActivity.class)));
        cardNoticeBoard.setOnClickListener(v -> startActivity(new Intent(this, NoticeBoardActivity.class)));
        // 4. Setup Settings Menu Trigger
        btnSettings.setOnClickListener(this::showSettingsDialog);
    }

    // --- USER DETAILS LOADING ---

    private void loadResidentDetails() {

        DocumentReference userRef = db.collection(USERS_COLLECTION).document(currentUser.getUid());

        userRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                // Fetch fields reliably for display
                String name = documentSnapshot.getString("name");
                String flat = documentSnapshot.getString("flatNumber");

                // Update Dashboard UI
                tvResidentName.setText(name != null && !name.isEmpty() ? name : "Resident1");
                tvFlatDetails.setText("Flat: " + (flat != null && !flat.isEmpty() ? flat : "Unassigned1"));

            } else {
                tvResidentName.setText("Welcome, New User");
                tvFlatDetails.setText("Complete your profile setup.");
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Error reloading resident details: " + e.getMessage());
            tvResidentName.setText("Error Loading Profile");
            tvFlatDetails.setText("Check Connection");
        });
    }

    private void showSettingsDialog(View view) {
        final CharSequence[] options = {"Profile", "Emergency Contacts"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Settings Menu");
        builder.setItems(options, (dialog, item) -> {
            if (options[item].equals("Profile")) {
                startActivity(new Intent(this, ProfileActivity.class));
            } else if (options[item].equals("Emergency Contacts")) {
                startActivity(new Intent(this, EmergencyContactsActivity.class));
            }
        });
        builder.show();
    }
}
