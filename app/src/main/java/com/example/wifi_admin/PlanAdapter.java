package com.example.wifi_admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PlanAdapter extends RecyclerView.Adapter<PlanAdapter.PlanViewHolder> {
    
    private List<Plan> plans;

    public PlanAdapter(List<Plan> plans) {
        this.plans = plans;
    }

    @NonNull
    @Override
    public PlanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_plan, parent, false);
        return new PlanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlanViewHolder holder, int position) {
        Plan plan = plans.get(position);
        holder.nameTextView.setText(plan.getName());
        holder.priceTextView.setText(plan.getPrice());
        holder.speedTextView.setText("Speed: " + plan.getSpeed());
        holder.devicesTextView.setText("Devices: " + plan.getDevices());
        holder.validityTextView.setText("Validity: " + plan.getValidity());
    }

    @Override
    public int getItemCount() {
        return plans.size();
    }

    static class PlanViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView;
        TextView priceTextView;
        TextView speedTextView;
        TextView devicesTextView;
        TextView validityTextView;
        CardView cardView;

        PlanViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.planCard);
            nameTextView = itemView.findViewById(R.id.planName);
            priceTextView = itemView.findViewById(R.id.planPrice);
            speedTextView = itemView.findViewById(R.id.planSpeed);
            devicesTextView = itemView.findViewById(R.id.planDevices);
            validityTextView = itemView.findViewById(R.id.planValidity);
        }
    }
}









