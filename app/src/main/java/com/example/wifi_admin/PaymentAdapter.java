package com.example.wifi_admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PaymentAdapter extends RecyclerView.Adapter<PaymentAdapter.PaymentViewHolder> {
    
    private List<Payment> payments;

    public PaymentAdapter(List<Payment> payments) {
        this.payments = payments != null ? payments : new java.util.ArrayList<>();
    }
    
    public void updatePayments(List<Payment> newPayments) {
        this.payments = newPayments != null ? newPayments : new java.util.ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PaymentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_payment, parent, false);
        return new PaymentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PaymentViewHolder holder, int position) {
        Payment payment = payments.get(position);
        holder.clientNameTextView.setText(payment.getClientName());
        holder.amountTextView.setText(payment.getAmount());
        holder.dateTextView.setText(payment.getDate());
        holder.statusTextView.setText(payment.getStatus());
        
        // Set status color
        int statusColor;
        if ("Completed".equals(payment.getStatus())) {
            statusColor = holder.itemView.getContext().getResources().getColor(R.color.green_card);
        } else {
            statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.holo_orange_dark);
        }
        holder.statusTextView.setTextColor(statusColor);
    }

    @Override
    public int getItemCount() {
        return payments.size();
    }

    static class PaymentViewHolder extends RecyclerView.ViewHolder {
        TextView clientNameTextView;
        TextView amountTextView;
        TextView dateTextView;
        TextView statusTextView;
        CardView cardView;

        PaymentViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.paymentCard);
            clientNameTextView = itemView.findViewById(R.id.paymentClientName);
            amountTextView = itemView.findViewById(R.id.paymentAmount);
            dateTextView = itemView.findViewById(R.id.paymentDate);
            statusTextView = itemView.findViewById(R.id.paymentStatus);
        }
    }
}






