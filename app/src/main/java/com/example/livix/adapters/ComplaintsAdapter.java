package com.example.livix.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.livix.R;
import com.example.livix.models.ComplaintsModel;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ComplaintsAdapter extends RecyclerView.Adapter<ComplaintsAdapter.ComplaintViewHolder> {

    private final List<ComplaintsModel> complaintList;
    private final Context context;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault());

    // Interface for click handling (optional, but good practice)
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(ComplaintsModel complaint);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public ComplaintsAdapter(Context context, List<ComplaintsModel> complaintList) {
        this.context = context;
        this.complaintList = complaintList;
    }

    @NonNull
    @Override
    public ComplaintViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_complaints, parent, false);
        return new ComplaintViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ComplaintViewHolder holder, int position) {
        ComplaintsModel currentComplaint = complaintList.get(position);

        // 1. Set text fields with null checking
        holder.title.setText(currentComplaint.getTitle());
        holder.description.setText(currentComplaint.getDescription());

        // 2. Set photo indicator visibility
        if (currentComplaint.getImageUrl() != null && !currentComplaint.getImageUrl().isEmpty()) {
            holder.photoIndicator.setVisibility(View.VISIBLE);
            holder.photoIndicator.setText(R.string.photo_attached); // Make sure you define this string
        } else {
            holder.photoIndicator.setVisibility(View.GONE);
        }

        // 3. Set Status text and background dynamically
        String status = currentComplaint.getStatus();
        holder.status.setText("STATUS: " + status.toUpperCase(Locale.ROOT));

        setStatusStyle(holder.status, status);

        // 4. Set timestamp
        if (currentComplaint.getTimestamp() != null) {
            holder.timestamp.setText("Submitted: " + dateFormat.format(currentComplaint.getTimestamp()));
        } else {
            holder.timestamp.setText("Submitted: N/A");
        }

        // 5. Handle item click
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(currentComplaint);
            }
        });
    }

    // Helper method to apply dynamic styling based on status
    private void setStatusStyle(TextView statusTextView, String status) {
        int color;
        // Check for exact status strings (case-insensitive for robustness)
        if ("Resolved".equalsIgnoreCase(status)) {
            color = Color.parseColor("#4CAF50"); // Green
        } else if ("In Progress".equalsIgnoreCase(status)) {
            color = Color.parseColor("#FFC107"); // Amber/Yellow
        } else { // Default to "Open"
            color = Color.parseColor("#F44336"); // Red
        }

        // Set background color
        // Note: For advanced styling, use a selector drawable (R.drawable.status_background_xxx)
        statusTextView.setBackgroundColor(color);
        statusTextView.setTextColor(Color.WHITE); // Ensure text is readable
    }

    @Override
    public int getItemCount() {
        return complaintList.size();
    }

    public static class ComplaintViewHolder extends RecyclerView.ViewHolder {
        final TextView title, description, status, timestamp, photoIndicator;

        public ComplaintViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.txtComplaintTitle);
            description = itemView.findViewById(R.id.txtComplaintDescription);
            status = itemView.findViewById(R.id.txtComplaintStatus);
            timestamp = itemView.findViewById(R.id.txtComplaintTime);
            photoIndicator = itemView.findViewById(R.id.txtPhotoIndicator);
        }
    }

    // Method to update the list from external source (like a Firestore query)
    public void updateList(List<ComplaintsModel> newList) {
        complaintList.clear();
        complaintList.addAll(newList);
        notifyDataSetChanged();
    }
}