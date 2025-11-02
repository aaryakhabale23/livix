package com.example.livix.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.livix.R;
import com.example.livix.adapters.EmergencyContactAdapter;
import com.example.livix.models.EmergencyContactModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class EmergencyContactsActivity extends AppCompatActivity
        implements EmergencyContactAdapter.OnDeleteClickListener {

    private static final String TAG = "EmergencyContacts";
    private static final int MAX_CONTACTS = 3;

    private FirebaseFirestore db;
    private String userId;
    private CollectionReference contactsRef;

    private RecyclerView recyclerContacts;
    private FloatingActionButton fabAddContact;
    private TextView tvContactCount;

    private EmergencyContactAdapter adapter;
    private final List<EmergencyContactModel> contactList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency_contacts);

        // Firebase Initialization
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Authentication required.", Toast.LENGTH_SHORT).show();
            // Redirect to login screen if necessary
            finish();
            return;
        }
        userId = mAuth.getCurrentUser().getUid();

        // Define the reference to the user's secure sub-collection: /users/{userId}/EmergencyContacts
        contactsRef = db.collection("users").document(userId).collection("EmergencyContacts");

        // 1. Initialize Views
        recyclerContacts = findViewById(R.id.recyclerContacts);
        fabAddContact = findViewById(R.id.fabAddContact);
        tvContactCount = findViewById(R.id.tvContactCount); // TextView to show 2/3

        // 2. Setup RecyclerView
        recyclerContacts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EmergencyContactAdapter(this, contactList);
        adapter.setOnDeleteClickListener(this);
        recyclerContacts.setAdapter(adapter);

        // 3. Setup Listener
        fabAddContact.setOnClickListener(v -> showAddContactDialog());

        // 4. Load contacts and set up real-time listener (CRUD operations reflected instantly)
        loadContacts();
    }

    private void loadContacts() {
        // Use a real-time listener to fetch and auto-update the list
        contactsRef.orderBy("name", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Listen failed:", e);
                        Toast.makeText(this, "Failed to load contacts.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (snapshots != null) {
                        List<EmergencyContactModel> newContacts = new ArrayList<>();
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            // Mapping Firestore document to EmergencyContactModel
                            newContacts.add(new EmergencyContactModel(
                                    doc.getId(), // CRITICAL: The document ID is used for deletion
                                    doc.getString("name"),
                                    doc.getString("phone")
                            ));
                        }
                        // Update adapter with new data
                        adapter.updateContacts(newContacts);
                        updateCountDisplay(newContacts.size());
                    }
                });
    }

    private void updateCountDisplay(int count) {
        tvContactCount.setText(String.format("Current Contacts: %d/%d", count, MAX_CONTACTS));

        // Toggle FAB visibility based on limit
        fabAddContact.setVisibility(count < MAX_CONTACTS ? View.VISIBLE : View.GONE);
    }

    private void showAddContactDialog() {
        // Check if limit is reached immediately before showing dialog
        if (adapter.getItemCount() >= MAX_CONTACTS) {
            updateCountDisplay(adapter.getItemCount());
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Contact");

        // Setup dynamic input fields for the AlertDialog
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);

        final EditText edtName = new EditText(this);
        edtName.setHint("Contact Name (e.g., Mother)");
        edtName.setInputType(InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        layout.addView(edtName);

        final EditText edtPhone = new EditText(this);
        edtPhone.setHint("Phone Number");
        edtPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        layout.addView(edtPhone);

        builder.setView(layout);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String name = edtName.getText().toString().trim();
            String phone = edtPhone.getText().toString().trim();

            if (name.isEmpty() || phone.isEmpty() || phone.length() < 6) {
                Toast.makeText(this, "Valid name and phone are required.", Toast.LENGTH_SHORT).show();
                return;
            }
            saveContact(name, phone);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void saveContact(String name, String phone) {
        // CRITICAL: The Firestore rules enforce that this user ID (via contactsRef) is the owner.
        Map<String, Object> contactData = new HashMap<>();
        contactData.put("name", name);
        contactData.put("phone", phone);

        contactsRef.add(contactData) // Use add() to auto-generate Document ID
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Contact added successfully.", Toast.LENGTH_SHORT).show();
                    // Real-time listener handles UI refresh automatically
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving contact: " + e.getMessage());
                    Toast.makeText(this, "Failed to save contact. Check rules!", Toast.LENGTH_LONG).show();
                });
    }

    // --- Delete Callback from Adapter ---
    @Override
    public void onDelete(String contactId) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Contact")
                .setMessage("Are you sure you want to delete this emergency contact?")
                .setPositiveButton("Yes, Delete", (dialog, which) -> {
                    // Delete the document by its ID
                    contactsRef.document(contactId).delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Contact deleted.", Toast.LENGTH_SHORT).show();
                                // Real-time listener handles the UI update
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error deleting contact: " + e.getMessage());
                                Toast.makeText(this, "Failed to delete contact.", Toast.LENGTH_LONG).show();
                            });
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }
}