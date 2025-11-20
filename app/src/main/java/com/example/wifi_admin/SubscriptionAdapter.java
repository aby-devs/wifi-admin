package com.example.wifi_admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SubscriptionAdapter extends RecyclerView.Adapter<SubscriptionAdapter.SubscriptionViewHolder> {
    
    private List<Subscription> subscriptions;

    public SubscriptionAdapter(List<Subscription> subscriptions) {
        this.subscriptions = subscriptions;
    }

    @NonNull
    @Override
    public SubscriptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_subscription, parent, false);
        return new SubscriptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SubscriptionViewHolder holder, int position) {
        Subscription subscription = subscriptions.get(position);
        holder.planNameTextView.setText(subscription.getPlanName());
        holder.clientNameTextView.setText(subscription.getClientName());
        holder.expiryDateTextView.setText("Expires: " + subscription.getExpiryDate());
        holder.statusTextView.setText(subscription.getStatus());
        
        // Set status color
        int statusColor;
        if ("Active".equals(subscription.getStatus())) {
            statusColor = holder.itemView.getContext().getResources().getColor(R.color.green_card);
        } else {
            statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.darker_gray);
        }
        holder.statusTextView.setTextColor(statusColor);
    }

    @Override
    public int getItemCount() {
        return subscriptions.size();
    }

    static class SubscriptionViewHolder extends RecyclerView.ViewHolder {
        TextView planNameTextView;
        TextView clientNameTextView;
        TextView expiryDateTextView;
        TextView statusTextView;
        CardView cardView;

        SubscriptionViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.subscriptionCard);
            planNameTextView = itemView.findViewById(R.id.subscriptionPlanName);
            clientNameTextView = itemView.findViewById(R.id.subscriptionClientName);
            expiryDateTextView = itemView.findViewById(R.id.subscriptionExpiryDate);
            statusTextView = itemView.findViewById(R.id.subscriptionStatus);
        }
    }
}









