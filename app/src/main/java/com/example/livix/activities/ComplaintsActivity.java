package com.example.livix.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.livix.R;
import com.example.livix.adapters.ComplaintsAdapter;
import com.example.livix.models.ComplaintsModel; // Assuming your Model is named ComplaintsModel
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ComplaintsActivity extends AppCompatActivity {

    private EditText edtTitle, edtDescription;
    private Button btnSelectPhoto, btnSubmit;
    private ImageView imgComplaintPhoto;
    private RecyclerView recyclerView; // Corrected type: Must be RecyclerView

    private Uri selectedImageUri;
    private String authenticatedUserId; // Renamed for clarity (replaces residentId/currentUserId)

    private FirebaseFirestore db;
    private StorageReference storageRef;
    private ComplaintsAdapter adapter;
    private final List<ComplaintsModel> complaintList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_complaints); // Ensure this XML layout exists

        // --- 1. Firebase & User ID Initialization ---
        db = FirebaseFirestore.getInstance();
        storageRef = FirebaseStorage.getInstance().getReference("complaint_photos");
        authenticatedUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() :
                null; // Use one definitive variable for the user ID

        // --- 2. UI Component Initialization ---

        // Submission Form Components
        edtTitle = findViewById(R.id.edtComplaintTitle);
        edtDescription = findViewById(R.id.edtComplaintDescription);
        btnSelectPhoto = findViewById(R.id.btnSelectPhoto);
        btnSubmit = findViewById(R.id.btnSubmitComplaint);
        imgComplaintPhoto = findViewById(R.id.imgComplaintPhoto);

        // List View Component (CRITICAL FIX: Correctly links RecyclerView)
        recyclerView = findViewById(R.id.recyclerComplaints);

        // --- 3. RecyclerView Setup ---

        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
            adapter = new ComplaintsAdapter(this, complaintList);
            recyclerView.setAdapter(adapter);

            loadComplaints();

            // Handle item click listener setup
            adapter.setOnItemClickListener(complaint -> {
                // Ensure 'this' is used for context in Toast
                Toast.makeText(this,
                        "Complaint: " + complaint.getTitle() + "\nStatus: " + complaint.getStatus(),
                        Toast.LENGTH_SHORT).show();
            });
        }


        // --- 4. Submission Listeners ---
        btnSelectPhoto.setOnClickListener(v -> openGallery());
        btnSubmit.setOnClickListener(v -> submitComplaint());
    }


    // Activity Result Launcher (Rest of the code, unchanged from previous response)
    private final ActivityResultLauncher<Intent> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    imgComplaintPhoto.setImageURI(selectedImageUri);
                    imgComplaintPhoto.setVisibility(View.VISIBLE);
                }
            });

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        imagePickerLauncher.launch(intent);
    }

    private void submitComplaint() {
        String title = edtTitle.getText().toString().trim();
        String description = edtDescription.getText().toString().trim();

        if (title.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Title and Description are required.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (authenticatedUserId == null) {
            Toast.makeText(this, "Authentication required to submit complaint.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        if (selectedImageUri != null) {
            uploadImageAndSaveComplaint(title, description);
        } else {
            saveComplaintToFirestore(title, description, null);
        }
    }

    private void uploadImageAndSaveComplaint(String title, String description) {
        StorageReference fileRef = storageRef.child(System.currentTimeMillis() + "_" + UUID.randomUUID().toString() + ".jpg");

        fileRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    String imageUrl = uri.toString();
                    saveComplaintToFirestore(title, description, imageUrl);
                }))
                .addOnFailureListener(e -> {
                    Log.e("ComplaintActivity", "Image upload failed", e);
                    Toast.makeText(ComplaintsActivity.this, "Image upload failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Complaint");
                });
    }

    private void saveComplaintToFirestore(String title, String description, String imageUrl) {
        String documentId = db.collection("Complaints").document().getId();

        // Pass the definitive authenticatedUserId
        ComplaintsModel complaint = new ComplaintsModel(authenticatedUserId, title, description, imageUrl);
        complaint.setId(documentId);

        db.collection("Complaints").document(documentId).set(complaint)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(ComplaintsActivity.this, "Complaint Submitted Successfully!", Toast.LENGTH_LONG).show();

                    // Clear fields and reset UI
                    edtTitle.setText("");
                    edtDescription.setText("");
                    imgComplaintPhoto.setVisibility(View.GONE);
                    selectedImageUri = null;

                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Complaint");

                    // Refresh the list immediately after submission
                    loadComplaints();
                })
                .addOnFailureListener(e -> {
                    Log.e("ComplaintActivity", "Error saving complaint", e);
                    Toast.makeText(ComplaintsActivity.this, "Error: Could not save complaint. " + e.getMessage(), Toast.LENGTH_LONG).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Complaint");
                });
    }

    private void loadComplaints() {
        if (authenticatedUserId == null) {
            return; // Skip loading if user is not logged in
        }

        // Placeholder for committee/resident role logic
        boolean isCommitteeMember = false;

        Query query = db.collection("Complaints")
                .orderBy("timestamp", Query.Direction.DESCENDING);

        if (!isCommitteeMember) {
            // Residents only see their own complaints, filtered by the authenticated user ID
            query = query.whereEqualTo("residentId", authenticatedUserId);
        }

        query.addSnapshotListener((snapshots, e) -> {
            if (e != null) {
                Log.e("ComplaintActivity", "Error listening for complaints", e);
                Toast.makeText(ComplaintsActivity.this, "Error loading complaints.", Toast.LENGTH_LONG).show();
                return;
            }

            if (snapshots != null) {
                List<ComplaintsModel> updatedList = new ArrayList<>();
                for (DocumentSnapshot doc : snapshots.getDocuments()) {
                    // CRITICAL: Ensure ComplaintsModel is imported and correct
                    ComplaintsModel complaint = doc.toObject(ComplaintsModel.class);
                    if (complaint != null) {
                        complaint.setId(doc.getId());
                        updatedList.add(complaint);
                    }
                }
                adapter.updateList(updatedList);
            }
        });
    }
}