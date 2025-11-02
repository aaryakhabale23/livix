package com.example.livix.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.livix.R;
import com.example.livix.models.TimeSlotModel;

import java.util.List;

public class TimeSlotAdapter extends RecyclerView.Adapter<TimeSlotAdapter.ViewHolder> {

    private final Context context;
    private final List<TimeSlotModel> slotList;
    private OnSlotClickListener listener;

    // Interface to communicate button clicks back to the Activity
    public interface OnSlotClickListener {
        void onSlotClick(TimeSlotModel slot);
    }

    public void setOnSlotClickListener(OnSlotClickListener listener) {
        this.listener = listener;
    }

    public TimeSlotAdapter(Context context, List<TimeSlotModel> slotList) {
        this.context = context;
        this.slotList = slotList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Use the item_time_slot.xml layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_time_slot, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TimeSlotModel slot = slotList.get(position);

        holder.btnTimeSlot.setText(slot.getSlotTime());

        // --- Dynamic Styling based on Status ---
        switch (slot.getStatus()) {
            case "BOOKED":
                holder.btnTimeSlot.setBackgroundColor(Color.parseColor("#F44336")); // Red
                holder.btnTimeSlot.setEnabled(false);
                break;
            case "MINE":
                holder.btnTimeSlot.setBackgroundColor(Color.parseColor("#2196F3")); // Blue (User's booking)
                holder.btnTimeSlot.setEnabled(true);
                break;
            case "UNAVAILABLE":
                holder.btnTimeSlot.setBackgroundColor(Color.parseColor("#9E9E9E")); // Gray (Outside hours/Past)
                holder.btnTimeSlot.setEnabled(false);
                break;
            case "AVAILABLE":
            default:
                holder.btnTimeSlot.setBackgroundColor(Color.parseColor("#4CAF50")); // Green (Available)
                holder.btnTimeSlot.setEnabled(true);
                break;
        }

        // --- Click Listener ---
        if (holder.btnTimeSlot.isEnabled() && listener != null) {
            holder.btnTimeSlot.setOnClickListener(v -> {
                // Pass the clicked slot back to the Activity for booking
                listener.onSlotClick(slot);
            });
        } else {
            holder.btnTimeSlot.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return slotList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final Button btnTimeSlot;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            btnTimeSlot = itemView.findViewById(R.id.btnTimeSlot);
        }
    }

    public void updateSlots(List<TimeSlotModel> newSlotList) {
        slotList.clear();
        slotList.addAll(newSlotList);
        notifyDataSetChanged();
    }
}