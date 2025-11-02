package com.example.livix.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.livix.R;
import com.example.livix.adapters.VisitorsAdapter;
import com.example.livix.models.VisitorsModel;
import com.google.firebase.auth.FirebaseAuth; // Ensure this is fixed and imported
import com.google.firebase.firestore.*;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

public class VisitorsActivity extends AppCompatActivity {

    private EditText edtName, edtPhone, edtPurpose, edtValidityDate;
    private Button btnGenerate, btnShare;
    private ImageView imgQR;
    private LinearLayout qrContainer;
    private RecyclerView recyclerView;

    private long validityTimestamp = 0;
    private Bitmap qrBitmap = null;
    private String currentQrContent = "";

    private FirebaseFirestore db;
    private List<VisitorsModel> visitorList = new ArrayList<>();
    private VisitorsAdapter adapter;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private String authenticatedUserId; // Store the current user's UID

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_visitors);

        // --- 1. Initialization and Auth Check ---
        db = FirebaseFirestore.getInstance();
        authenticatedUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() :
                null;

        if (authenticatedUserId == null) {
            Toast.makeText(this, "Please log in to manage visitor passes.", Toast.LENGTH_LONG).show();
            finish(); // End activity if user is not authenticated
            return;
        }

        // 2. Initialize Views
        edtName = findViewById(R.id.edtVisitorName);
        edtPhone = findViewById(R.id.edtVisitorPhone);
        edtPurpose = findViewById(R.id.edtPurpose);
        btnGenerate = findViewById(R.id.btnGeneratePass);
        imgQR = findViewById(R.id.imgQR);
        recyclerView = findViewById(R.id.recyclerVisitors);
        edtValidityDate = findViewById(R.id.edtValidityDate);
        qrContainer = findViewById(R.id.qrContainer);
        btnShare = findViewById(R.id.btnSharePass);

        // 3. Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new VisitorsAdapter(visitorList);
        recyclerView.setAdapter(adapter);

        // 4. Setup Listeners
        loadOldPasses();
        edtValidityDate.setOnClickListener(this::showDatePickerDialog);
        btnGenerate.setOnClickListener(v -> createPass());
        btnShare.setOnClickListener(v -> sharePass());
    }

    private void showDatePickerDialog(View v) {
        // Correct date picker logic retained
        Calendar c = Calendar.getInstance();
        DatePickerDialog dp = new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar cal = Calendar.getInstance();
            cal.set(y, m, d, 23, 59, 59);
            validityTimestamp = cal.getTimeInMillis();
            edtValidityDate.setText(String.format(Locale.getDefault(), "%d/%d/%d", d, m + 1, y));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));

        dp.show();
    }

    private void createPass() {
        String name = edtName.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String purpose = edtPurpose.getText().toString().trim();
        String validityDateString = edtValidityDate.getText().toString().trim();

        if (authenticatedUserId == null) {
            Toast.makeText(this, "You must be logged in to create a pass.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (name.isEmpty() || phone.isEmpty() || purpose.isEmpty() || validityTimestamp == 0) {
            Toast.makeText(this, "Please fill in all fields and select a validity date.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Prepare data and QR Content
        String passId = UUID.randomUUID().toString();
        currentQrContent = "Name: " + name + "\nPhone: " + phone +
                "\nPurpose: " + purpose + "\nValid Till: " + validityDateString + "\nPassID: " + passId;

        // 2. Generate QR Code and display
        generateQRCode(currentQrContent);
        qrContainer.setVisibility(View.VISIBLE);

        // 3. Store in Firestore (using Map for flexible insertion)
        Map<String, Object> pass = new HashMap<>();
        pass.put("id", passId);
        pass.put("name", name);
        pass.put("phone", phone);
        pass.put("purpose", purpose);
        pass.put("residentId", authenticatedUserId); // CRITICAL: Save the creator's ID
        pass.put("timestamp", System.currentTimeMillis());
        pass.put("validTill", validityTimestamp); // Match model field 'validTill'

        db.collection("VisitorPasses").document(passId)
                .set(pass)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(VisitorsActivity.this, "Pass Generated and Saved!", Toast.LENGTH_LONG).show();
                    loadOldPasses();
                })
                .addOnFailureListener(e -> {
                    Log.e("VisitorsActivity", "Error saving pass:", e);
                    Toast.makeText(VisitorsActivity.this, "Error saving pass: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // ... (generateQRCode, sharePass, saveBitmapAndGetUri methods are retained as correct) ...
    private void generateQRCode(String data) {
        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            qrBitmap = encoder.encodeBitmap(data, BarcodeFormat.QR_CODE, 400, 400);
            imgQR.setImageBitmap(qrBitmap);
        } catch (Exception e) {
            Toast.makeText(this, "Error generating QR Code", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void sharePass() {
        if (qrBitmap == null) {
            Toast.makeText(this, "Please generate the pass first.", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = saveBitmapAndGetUri(qrBitmap, "VisitorPassQR.png");
        if (uri != null) {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.putExtra(Intent.EXTRA_TEXT, "Visitor Pass Details:\n" + currentQrContent);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Share Visitor Pass via..."));
        } else {
            Toast.makeText(this, "Failed to prepare file for sharing.", Toast.LENGTH_SHORT).show();
        }
    }

    private Uri saveBitmapAndGetUri(Bitmap bitmap, String filename) {
        File cachePath = new File(getCacheDir(), "images");
        cachePath.mkdirs();
        File file = new File(cachePath, filename);

        try (FileOutputStream stream = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            stream.close();
            return FileProvider.getUriForFile(this, getApplicationContext().getPackageName() + ".provider", file);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    // ...

    private void loadOldPasses() {
        // User ID check is now done at the start of the Activity.
        if (authenticatedUserId == null) {
            Toast.makeText(this, "User not logged in. Cannot load history.", Toast.LENGTH_LONG).show();
            return;
        }

        // CRITICAL FIX: The query filters to ONLY passes owned by the current user.
        db.collection("VisitorPasses")
                .whereEqualTo("residentId", authenticatedUserId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {

                    if (snapshots != null) {
                        visitorList.clear();
                        for (DocumentSnapshot d : snapshots.getDocuments()) {

                            // Use toObject() now that the model fields match Firestore data types
                            VisitorsModel model = d.toObject(VisitorsModel.class);
                            if (model != null) {
                                model.setId(d.getId());
                                visitorList.add(model);
                            } else {
                                Log.e("VisitorsActivity", "Error mapping document to VisitorsModel. Check Model getters/setters.");
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }
}