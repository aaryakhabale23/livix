package com.example.livix.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.livix.R;
import com.example.livix.models.VisitorsModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class VisitorsAdapter extends RecyclerView.Adapter<VisitorsAdapter.ViewHolder> {

    private final List<VisitorsModel> list;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());

    public VisitorsAdapter(List<VisitorsModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // CORRECTED: Use your application's resource file for the list item.
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_visitors, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        VisitorsModel v = list.get(position);

        holder.name.setText(v.getName() != null ? v.getName() : "N/A");
        holder.phone.setText(v.getPhone() != null ? v.getPhone() : "N/A");
        holder.purpose.setText(v.getPurpose() != null ? v.getPurpose() : "N/A");

        // FIX: Display the long timestamp as a readable date string
        if (v.getValidTill() > 0) {
            holder.validity.setText("Valid Till: " + dateFormat.format(new Date(v.getValidTill())));
        } else {
            holder.validity.setText("Valid Till: N/A");
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final TextView name, phone, purpose, validity;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.txtName);
            phone = itemView.findViewById(R.id.txtPhone);
            purpose = itemView.findViewById(R.id.txtPurpose);
            validity = itemView.findViewById(R.id.txtValidity);
        }
    }
}