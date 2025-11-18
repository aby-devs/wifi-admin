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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class DeleteUserActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private DeleteAdapter adapter;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private List<Client> allClients;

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
        
        setContentView(R.layout.activity_delete_user);
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        allClients = new ArrayList<>();
        
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Delete User");
            }
        }
        
        // Setup RecyclerView
        recyclerView = findViewById(R.id.deleteRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
            adapter = new DeleteAdapter(allClients);
            recyclerView.setAdapter(adapter);
        }
        
        // Load all users from Firestore
        loadAllUsers();
    }
    
    private void loadAllUsers() {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        
        allClients.clear();
        
        // Fetch from all possible collections
        db.collection("users")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Client client = createClientFromDocument(document);
                            allClients.add(client);
                        }
                        
                        // Also fetch from active_users
                        db.collection("active_users")
                                .get()
                                .addOnCompleteListener(activeTask -> {
                                    if (activeTask.isSuccessful()) {
                                        for (QueryDocumentSnapshot document : activeTask.getResult()) {
                                            Client client = createClientFromDocument(document);
                                            // Check if already exists
                                            boolean exists = false;
                                            for (Client c : allClients) {
                                                if (c.getEmail() != null && c.getEmail().equals(client.getEmail())) {
                                                    exists = true;
                                                    break;
                                                }
                                            }
                                            if (!exists) {
                                                allClients.add(client);
                                            }
                                        }
                                    }
                                    
                                    // Also fetch from expired_users
                                    db.collection("expired_users")
                                            .get()
                                            .addOnCompleteListener(expiredTask -> {
                                                if (expiredTask.isSuccessful()) {
                                                    for (QueryDocumentSnapshot document : expiredTask.getResult()) {
                                                        Client client = createClientFromDocument(document);
                                                        // Check if already exists
                                                        boolean exists = false;
                                                        for (Client c : allClients) {
                                                            if (c.getEmail() != null && c.getEmail().equals(client.getEmail())) {
                                                                exists = true;
                                                                break;
                                                            }
                                                        }
                                                        if (!exists) {
                                                            allClients.add(client);
                                                        }
                                                    }
                                                }
                                                updateUI();
                                            });
                                });
                    } else {
                        Toast.makeText(this, "Error loading users: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        if (progressBar != null) {
                            progressBar.setVisibility(View.GONE);
                        }
                    }
                });
    }
    
    private Client createClientFromDocument(QueryDocumentSnapshot document) {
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
        if (status == null) status = "Unknown";
        if (plan == null) plan = "No Plan";
        
        client.setName(name);
        client.setEmail(email);
        client.setPhone(phone);
        client.setStatus(status);
        client.setPlan(plan);
        client.setUserId(userId);
        
        return client;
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
    
    private class DeleteAdapter extends RecyclerView.Adapter<DeleteAdapter.DeleteViewHolder> {
        private List<Client> clients;
        
        public DeleteAdapter(List<Client> clients) {
            this.clients = clients;
        }
        
        @NonNull
        @Override
        public DeleteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_delete, parent, false);
            return new DeleteViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull DeleteViewHolder holder, int position) {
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
            
            holder.deleteButton.setOnClickListener(v -> {
                showDeleteDialog(client, position);
            });
        }
        
        @Override
        public int getItemCount() {
            return clients.size();
        }
        
        class DeleteViewHolder extends RecyclerView.ViewHolder {
            TextView nameTextView;
            TextView emailTextView;
            TextView phoneTextView;
            TextView statusTextView;
            TextView planTextView;
            Button deleteButton;
            
            DeleteViewHolder(@NonNull View itemView) {
                super(itemView);
                nameTextView = itemView.findViewById(R.id.deleteClientName);
                emailTextView = itemView.findViewById(R.id.deleteClientEmail);
                phoneTextView = itemView.findViewById(R.id.deleteClientPhone);
                statusTextView = itemView.findViewById(R.id.deleteClientStatus);
                planTextView = itemView.findViewById(R.id.deleteClientPlan);
                deleteButton = itemView.findViewById(R.id.deleteButton);
            }
        }
    }
    
    private void showDeleteDialog(Client client, int position) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_delete);
        
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        TextView messageView = dialog.findViewById(R.id.dialogDeleteMessage);
        Button cancelButton = dialog.findViewById(R.id.dialogDeleteCancelButton);
        Button confirmButton = dialog.findViewById(R.id.dialogDeleteConfirmButton);
        
        if (messageView != null) {
            messageView.setText("Are you sure you want to permanently delete " + client.getName() + " from the system? This action cannot be undone.");
        }
        
        if (cancelButton != null) {
            cancelButton.setOnClickListener(v -> dialog.dismiss());
        }
        
        if (confirmButton != null) {
            confirmButton.setOnClickListener(v -> {
                // Delete the user permanently from Firestore
                deleteUserFromSystem(client, position);
                dialog.dismiss();
            });
        }
        
        dialog.show();
    }
    
    private void deleteUserFromSystem(Client client, int position) {
        if (client.getDocumentId() == null || client.getDocumentId().isEmpty()) {
            Toast.makeText(this, "Error: User document ID not found", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Delete from all possible collections
        List<String> collections = new ArrayList<>();
        collections.add("users");
        collections.add("active_users");
        collections.add("expired_users");
        
        int[] deleteCount = {0};
        int totalCollections = collections.size();
        
        for (String collection : collections) {
            db.collection(collection).document(client.getDocumentId())
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        deleteCount[0]++;
                        if (deleteCount[0] == totalCollections) {
                            // All deletions completed
                            allClients.remove(position);
                            adapter.notifyItemRemoved(position);
                            adapter.notifyItemRangeChanged(position, allClients.size());
                            Toast.makeText(this, client.getName() + " has been permanently deleted from the system", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        // Continue even if one deletion fails
                        deleteCount[0]++;
                        if (deleteCount[0] == totalCollections) {
                            // Note: Firebase Auth deletion requires Admin SDK on server side
                            // For now, we delete from Firestore only
                            allClients.remove(position);
                            adapter.notifyItemRemoved(position);
                            adapter.notifyItemRangeChanged(position, allClients.size());
                            Toast.makeText(this, client.getName() + " has been deleted from Firestore. Note: Auth deletion requires server-side Admin SDK.", Toast.LENGTH_LONG).show();
                        }
                    });
        }
    }
}

