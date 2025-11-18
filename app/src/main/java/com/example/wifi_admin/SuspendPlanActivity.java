package com.example.wifi_admin;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.app.Dialog;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class SuspendPlanActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SuspendAdapter adapter;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private List<Client> activeClients;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Force light mode
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        
        // Set status bar color
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            try {
                window.setStatusBarColor(getResources().getColor(R.color.purple, getTheme()));
            } catch (Exception e) {
                // Fallback if color not found
            }
        }
        
        setContentView(R.layout.activity_suspend_plan);
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        activeClients = new ArrayList<>();
        
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Suspend Plan");
            }
        }
        
        // Setup RecyclerView
        recyclerView = findViewById(R.id.suspendRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
            adapter = new SuspendAdapter(activeClients);
            recyclerView.setAdapter(adapter);
        }
        
        // Load active users from Firestore
        loadActiveUsers();
    }
    
    private void loadActiveUsers() {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        
        activeClients.clear();
        
        db.collection("active_users")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Client client = new Client();
                            client.setDocumentId(document.getId());
                            
                            String name = document.getString("name");
                            String email = document.getString("email");
                            String phone = document.getString("phone");
                            String status = document.getString("status");
                            String plan = document.getString("plan");
                            String userId = document.getString("userId");
                            
                            if (name == null) name = "";
                            if (email == null) email = "";
                            if (phone == null) phone = "";
                            if (status == null) status = "Active";
                            if (plan == null) plan = "No Plan";
                            
                            client.setName(name);
                            client.setEmail(email);
                            client.setPhone(phone);
                            client.setStatus(status);
                            client.setPlan(plan);
                            client.setUserId(userId);
                            
                            activeClients.add(client);
                        }
                        updateUI();
                    } else {
                        Toast.makeText(this, "Error loading active users: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        if (progressBar != null) {
                            progressBar.setVisibility(View.GONE);
                        }
                    }
                });
    }
    
    private void updateUI() {
        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private class SuspendAdapter extends RecyclerView.Adapter<SuspendAdapter.SuspendViewHolder> {
        private List<Client> clients;
        
        public SuspendAdapter(List<Client> clients) {
            this.clients = clients;
        }
        
        @NonNull
        @Override
        public SuspendViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_suspend, parent, false);
            return new SuspendViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull SuspendViewHolder holder, int position) {
            Client client = clients.get(position);
            holder.nameTextView.setText(client.getName());
            holder.emailTextView.setText(client.getEmail());
            holder.phoneTextView.setText(client.getPhone());
            holder.planTextView.setText(client.getPlan());
            
            holder.suspendButton.setOnClickListener(v -> {
                showSuspendDialog(client, position);
            });
        }
        
        @Override
        public int getItemCount() {
            return clients.size();
        }
        
        class SuspendViewHolder extends RecyclerView.ViewHolder {
            TextView nameTextView;
            TextView emailTextView;
            TextView phoneTextView;
            TextView planTextView;
            Button suspendButton;
            
            SuspendViewHolder(@NonNull View itemView) {
                super(itemView);
                nameTextView = itemView.findViewById(R.id.suspendClientName);
                emailTextView = itemView.findViewById(R.id.suspendClientEmail);
                phoneTextView = itemView.findViewById(R.id.suspendClientPhone);
                planTextView = itemView.findViewById(R.id.suspendClientPlan);
                suspendButton = itemView.findViewById(R.id.suspendButton);
            }
        }
    }
    
    private void showSuspendDialog(Client client, int position) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_suspend);
        
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        TextView messageView = dialog.findViewById(R.id.dialogSuspendMessage);
        Button cancelButton = dialog.findViewById(R.id.dialogSuspendCancelButton);
        Button confirmButton = dialog.findViewById(R.id.dialogSuspendConfirmButton);
        
        if (messageView != null) {
            messageView.setText("Are you sure you want to suspend " + client.getName() + "'s plan?");
        }
        
        if (cancelButton != null) {
            cancelButton.setOnClickListener(v -> dialog.dismiss());
        }
        
        if (confirmButton != null) {
            confirmButton.setOnClickListener(v -> {
                // Suspend the user in Firestore
                if (client.getDocumentId() != null && !client.getDocumentId().isEmpty()) {
                    // Update status in active_users collection
                    db.collection("active_users").document(client.getDocumentId())
                            .update("status", "Suspended")
                            .addOnSuccessListener(aVoid -> {
                                // Optionally move to expired_users or another collection
                                activeClients.remove(position);
                                adapter.notifyItemRemoved(position);
                                adapter.notifyItemRangeChanged(position, activeClients.size());
                                Toast.makeText(this, client.getName() + "'s plan has been suspended", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Error suspending user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            });
                } else {
                    Toast.makeText(this, "Error: User document ID not found", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }
            });
        }
        
        dialog.show();
    }
}

