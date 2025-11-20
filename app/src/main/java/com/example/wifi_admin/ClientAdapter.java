package com.example.wifi_admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ClientAdapter extends RecyclerView.Adapter<ClientAdapter.ClientViewHolder> {
    
    private List<Client> clients;

    public ClientAdapter(List<Client> clients) {
        this.clients = clients;
    }

    @NonNull
    @Override
    public ClientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_client, parent, false);
        return new ClientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ClientViewHolder holder, int position) {
        Client client = clients.get(position);
        holder.nameTextView.setText(client.getName());
        holder.emailTextView.setText(client.getEmail());
        holder.phoneTextView.setText(client.getPhone());
        holder.statusTextView.setText(client.getStatus());
        holder.planTextView.setText(client.getPlan());
        
        // Set status color
        int statusColor;
        switch (client.getStatus()) {
            case "Active":
                statusColor = holder.itemView.getContext().getResources().getColor(R.color.green_card);
                break;
            case "Suspended":
                statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.holo_orange_dark);
                break;
            default:
                statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.darker_gray);
        }
        holder.statusTextView.setTextColor(statusColor);
    }

    @Override
    public int getItemCount() {
        return clients.size();
    }

    static class ClientViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView;
        TextView emailTextView;
        TextView phoneTextView;
        TextView statusTextView;
        TextView planTextView;
        CardView cardView;

        ClientViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.clientCard);
            nameTextView = itemView.findViewById(R.id.clientName);
            emailTextView = itemView.findViewById(R.id.clientEmail);
            phoneTextView = itemView.findViewById(R.id.clientPhone);
            statusTextView = itemView.findViewById(R.id.clientStatus);
            planTextView = itemView.findViewById(R.id.clientPlan);
        }
    }
}









