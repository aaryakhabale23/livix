package com.example.livix.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.livix.R;
import com.example.livix.models.BookingHistoryModel;
import com.example.livix.activities.AmenitiesActivity; // Import the activity to call its method

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BookingHistoryAdapter extends RecyclerView.Adapter<BookingHistoryAdapter.ViewHolder> {

    private final Context context;
    private final List<BookingHistoryModel> historyList;
    private final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
    private OnCancelListener cancelListener;

    public interface OnCancelListener {
        void onCancel(String bookingId);
    }

    public void setOnCancelListener(OnCancelListener listener) {
        this.cancelListener = listener;
    }

    public BookingHistoryAdapter(Context context, List<BookingHistoryModel> historyList) {
        this.context = context;
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_booking_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BookingHistoryModel slot = historyList.get(position);
        long timeUntilStart = slot.getStartTime() - System.currentTimeMillis();

        holder.txtAmenity.setText(slot.getAmenityName());
        holder.txtTime.setText(dateTimeFormat.format(new Date(slot.getStartTime())));

        // Enable cancellation only if the start time is > 3 hours away
        // 3 hours = 10,800,000 milliseconds
        boolean canCancel = timeUntilStart > 10800000;

        if (canCancel) {
            holder.btnCancel.setText("CANCEL");
            holder.btnCancel.setBackgroundColor(context.getResources().getColor(android.R.color.holo_red_dark));
            holder.btnCancel.setEnabled(true);

            holder.btnCancel.setOnClickListener(v -> {
                if (cancelListener != null) {
                    cancelListener.onCancel(slot.getBookingId());
                }
            });
        } else {
            holder.btnCancel.setText("LOCKED");
            holder.btnCancel.setBackgroundColor(Color.GRAY);
            holder.btnCancel.setEnabled(false);
            holder.btnCancel.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return historyList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView txtAmenity, txtTime;
        final Button btnCancel;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtAmenity = itemView.findViewById(R.id.txtHistoryAmenity);
            txtTime = itemView.findViewById(R.id.txtHistoryTime);
            btnCancel = itemView.findViewById(R.id.btnCancelBooking);
        }
    }
}