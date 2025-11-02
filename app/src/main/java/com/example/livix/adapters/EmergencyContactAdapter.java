package com.example.livix.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.livix.R;
import com.example.livix.models.EmergencyContactModel;
import java.util.List;

public class EmergencyContactAdapter extends RecyclerView.Adapter<EmergencyContactAdapter.ViewHolder> {

    private final Context context;
    private final List<EmergencyContactModel> contactList;
    private OnDeleteClickListener deleteListener;

    // Interface to communicate delete clicks back to the Activity
    public interface OnDeleteClickListener {
        void onDelete(String contactId);
    }

    public void setOnDeleteClickListener(OnDeleteClickListener listener) {
        this.deleteListener = listener;
    }

    public EmergencyContactAdapter(Context context, List<EmergencyContactModel> contactList) {
        this.context = context;
        this.contactList = contactList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the layout for a single contact item
        View view = LayoutInflater.from(context).inflate(R.layout.item_emergency_contact, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EmergencyContactModel contact = contactList.get(position);

        holder.tvContactName.setText(contact.getName());
        holder.tvContactPhone.setText(contact.getPhone());

        // Setup delete listener using the contact's unique ID
        holder.btnDeleteContact.setOnClickListener(v -> {
            if (deleteListener != null) {
                // Pass the Firestore Document ID back to the Activity for deletion
                deleteListener.onDelete(contact.getId());
            }
        });
    }

    @Override
    public int getItemCount() {
        return contactList.size();
    }

    // Utility method to efficiently update the entire list data set
    public void updateContacts(List<EmergencyContactModel> newContactList) {
        contactList.clear();
        contactList.addAll(newContactList);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvContactName, tvContactPhone;
        final ImageButton btnDeleteContact;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvContactName = itemView.findViewById(R.id.tvContactName);
            tvContactPhone = itemView.findViewById(R.id.tvContactPhone);
            btnDeleteContact = itemView.findViewById(R.id.btnDeleteContact);
        }
    }
}