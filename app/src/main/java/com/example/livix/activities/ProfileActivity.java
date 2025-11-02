package com.example.livix.activities;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.livix.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private static final String TAG = "ProfileActivity";

    // UI Components
    private ImageView ivProfilePhoto;
    private TextView tvProfileNameDisplay, tvProfileEmailDisplay, tvProfilePhoneDisplay, tvProfileFlatDisplay;

    // Firebase Components
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private FirebaseUser currentUser;

    // Activity Result Launcher for selecting an image
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Check user state
        if (currentUser == null) {
            Toast.makeText(this, "Authentication error. Please log in again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // 1. Initialize Views
        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);
        tvProfileNameDisplay = findViewById(R.id.tvProfileNameDisplay);
        tvProfileEmailDisplay = findViewById(R.id.tvProfileEmailDisplay);
        tvProfilePhoneDisplay = findViewById(R.id.tvProfilePhoneDisplay);
        tvProfileFlatDisplay = findViewById(R.id.tvProfileFlatDisplay);

        // 2. Setup Image Picker Launcher
        setupImagePickerLauncher();

        // 3. Setup Listeners
        // On tap, show the confirmation dialog
        ivProfilePhoto.setOnClickListener(v -> showPhotoUpdateConfirmation());

        // 4. Load Profile Data
        loadUserProfile();
    }

    // --- STEP 1: LOAD DATA FOR DISPLAY (Non-editable) ---

    private void loadUserProfile() {
        if (currentUser == null) return;

        DocumentReference userRef = db.collection("users").document(currentUser.getUid());

        userRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {

                // Set text fields
                tvProfileNameDisplay.setText(documentSnapshot.getString("name"));
                tvProfilePhoneDisplay.setText(documentSnapshot.getString("phone"));
                tvProfileFlatDisplay.setText(documentSnapshot.getString("flatNumber"));

                // Email comes from Firebase Auth, but we can display the one from Firestore if saved
                tvProfileEmailDisplay.setText(documentSnapshot.getString("email"));

                // Load photo if URL exists
                String photoUrl = documentSnapshot.getString("photoUrl");
                if (photoUrl != null && !photoUrl.isEmpty()) {
                    Glide.with(this).load(photoUrl).into(ivProfilePhoto);
                }
            } else {
                Toast.makeText(this, "Profile data not found in database.", Toast.LENGTH_LONG).show();
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Error loading profile: " + e.getMessage());
            Toast.makeText(this, "Failed to load profile details.", Toast.LENGTH_SHORT).show();
        });
    }

    // --- STEP 2: IMAGE UPDATE DIALOG AND GALLERY LAUNCH ---

    private void setupImagePickerLauncher() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        // Image selected successfully, proceed to upload
                        Uri imageUri = result.getData().getData();
                        if (imageUri != null) {
                            uploadImageToFirebase(imageUri);
                        }
                    } else {
                        Toast.makeText(this, "Image selection cancelled.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showPhotoUpdateConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Update Profile Photo")
                .setMessage("Do you want to update your profile picture now?")
                .setPositiveButton("Yes, Update", (dialog, which) -> {
                    openGallery();
                })
                .setNegativeButton("No", (dialog, which) -> {
                    dialog.dismiss();
                })
                .show();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    // --- STEP 3: UPLOAD IMAGE AND UPDATE FIRESTORE ---

    private void uploadImageToFirebase(Uri imageUri) {
        if (currentUser == null) return;

        // Define path in Firebase Storage: profile_photos/{userId}/profile.jpg
        StorageReference fileRef = storage.getReference()
                .child("profile_photos/" + currentUser.getUid() + "/profile.jpg");

        // Show loading message
        Toast.makeText(this, "Uploading image...", Toast.LENGTH_LONG).show();

        fileRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    // Get the permanent download URL
                    fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String photoUrl = uri.toString();

                        // Update the user's document in Firestore with the new URL
                        updateFirestorePhotoUrl(photoUrl);

                        // Update UI immediately
                        Glide.with(this).load(photoUrl).into(ivProfilePhoto);
                        Toast.makeText(ProfileActivity.this, "Photo updated successfully!", Toast.LENGTH_SHORT).show();
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Image Upload Failed: " + e.getMessage());
                    Toast.makeText(ProfileActivity.this, "Image upload failed.", Toast.LENGTH_SHORT).show();
                });
    }

    private void updateFirestorePhotoUrl(String photoUrl) {
        DocumentReference userRef = db.collection("users").document(currentUser.getUid());

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("photoUrl", photoUrl);

        userRef.update(updateData)
                .addOnSuccessListener(aVoid -> Log.i(TAG, "Firestore profile URL updated."))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update Firestore URL: " + e.getMessage()));
    }
}
