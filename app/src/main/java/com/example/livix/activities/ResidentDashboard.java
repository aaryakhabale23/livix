package com.example.livix.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.livix.R;

public class ResidentDashboard extends AppCompatActivity {

    LinearLayout cardVisitors, cardComplaints, cardAmenities, cardSOS, cardNoticeBoard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resident_dashboard);

        cardVisitors = findViewById(R.id.cardVisitors);
        cardComplaints = findViewById(R.id.cardComplaints);
        cardAmenities = findViewById(R.id.cardAmenities);
        cardSOS = findViewById(R.id.cardSOS);
        cardNoticeBoard = findViewById(R.id.cardNoticeBoard);

        // Visitors Page
        cardVisitors.setOnClickListener(v ->
                startActivity(new Intent(this, VisitorsActivity.class)));

        // Complaints Page
        cardComplaints.setOnClickListener(v ->
                startActivity(new Intent(this, ComplaintsActivity.class)));

        // Amenities Page
        cardAmenities.setOnClickListener(v ->
                startActivity(new Intent(this, AmenitiesActivity.class)));

        // SOS Alerts Page
        cardSOS.setOnClickListener(v ->
                startActivity(new Intent(this, SOSActivity.class)));

        // Notice Board Page
        cardNoticeBoard.setOnClickListener(v ->
                startActivity(new Intent(this, NoticeBoardActivity.class)));


    }
}
