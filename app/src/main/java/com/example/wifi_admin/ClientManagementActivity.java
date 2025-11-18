package com.example.wifi_admin;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ClientManagementActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ClientAdapter adapter;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String filter;
    private List<Client> clients;
    private TextView totalClientsValue;
    private TextView activeClientsValue;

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
        
        setContentView(R.layout.activity_client_management);
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        clients = new ArrayList<>();
        
        // Get filter from intent
        filter = getIntent().getStringExtra("filter");
        if (filter == null) {
            filter = "all";
        }
        
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                String title = "Client Management";
                if ("active".equals(filter)) {
                    title = "Active Users";
                } else if ("expired".equals(filter)) {
                    title = "Expired Subscriptions";
                } else {
                    title = "Total Clients";
                }
                getSupportActionBar().setTitle(title);
            }
        }
        
        // Setup RecyclerView
        recyclerView = findViewById(R.id.clientsRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        totalClientsValue = findViewById(R.id.totalClientsValue);
        activeClientsValue = findViewById(R.id.activeClientsValue);
        
        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
            adapter = new ClientAdapter(clients);
            recyclerView.setAdapter(adapter);
        }
        
        // Initialize counts to 0
        if (totalClientsValue != null) {
            totalClientsValue.setText("0");
        }
        if (activeClientsValue != null) {
            activeClientsValue.setText("0");
        }
        
        // Load data based on filter
        loadClients();
    }
    
    private void loadClients() {
        if (progressBar != null) {
            progressBar.setVisibility(android.view.View.VISIBLE);
        }
        
        clients.clear();
        
        if ("all".equals(filter)) {
            loadAllClients();
        } else if ("active".equals(filter)) {
            loadActiveUsers();
        } else if ("expired".equals(filter)) {
            loadExpiredUsers();
        }
    }
    
    private void loadAllClients() {
        // Fetch all users from all Firestore collections
        Map<String, Client> clientMap = new HashMap<>();
        int[] completedTasks = {0};
        int totalTasks = 3; // users, active_users, expired_users
        
        // Fetch from users collection
        db.collection("users")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Client client = createClientFromDocument(document);
                            if (client.getEmail() != null && !client.getEmail().isEmpty()) {
                                clientMap.put(client.getEmail(), client);
                            }
                        }
                    }
                    completedTasks[0]++;
                    if (completedTasks[0] == totalTasks) {
                        clients.clear();
                        clients.addAll(clientMap.values());
                        updateSummaryCounts();
                        updateUI();
                    }
                });
        
        // Fetch from active_users collection
        db.collection("active_users")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Client client = createClientFromDocument(document);
                            if (client.getEmail() != null && !client.getEmail().isEmpty()) {
                                // Update if exists, add if new
                                if (clientMap.containsKey(client.getEmail())) {
                                    // Update status to Active if in active_users
                                    clientMap.get(client.getEmail()).setStatus("Active");
                                } else {
                                    clientMap.put(client.getEmail(), client);
                                }
                            }
                        }
                    }
                    completedTasks[0]++;
                    if (completedTasks[0] == totalTasks) {
                        clients.clear();
                        clients.addAll(clientMap.values());
                        updateSummaryCounts();
                        updateUI();
                    }
                });
        
        // Fetch from expired_users collection
        db.collection("expired_users")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Client client = createClientFromDocument(document);
                            if (client.getEmail() != null && !client.getEmail().isEmpty()) {
                                // Update if exists, add if new
                                if (clientMap.containsKey(client.getEmail())) {
                                    // Update status to Expired if in expired_users
                                    clientMap.get(client.getEmail()).setStatus("Expired");
                                } else {
                                    clientMap.put(client.getEmail(), client);
                                }
                            }
                        }
                    }
                    completedTasks[0]++;
                    if (completedTasks[0] == totalTasks) {
                        clients.clear();
                        clients.addAll(clientMap.values());
                        updateSummaryCounts();
                        updateUI();
                    }
                });
        
        // Note: Firebase Auth user listing requires Admin SDK on server side
        // For now, we use Firestore data which should contain all registered users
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
    
    private void loadActiveUsers() {
        db.collection("active_users")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Client client = createClientFromDocument(document);
                            if (client.getStatus() == null || client.getStatus().isEmpty()) {
                                client.setStatus("Active");
                            }
                            clients.add(client);
                        }
                        updateSummaryCounts();
                        updateUI();
                    } else {
                        Toast.makeText(this, "Error loading active users: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        if (progressBar != null) {
                            progressBar.setVisibility(android.view.View.GONE);
                        }
                    }
                });
    }
    
    private void loadExpiredUsers() {
        db.collection("expired_users")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Client client = createClientFromDocument(document);
                            if (client.getStatus() == null || client.getStatus().isEmpty()) {
                                client.setStatus("Expired");
                            }
                            clients.add(client);
                        }
                        updateSummaryCounts();
                        updateUI();
                    } else {
                        Toast.makeText(this, "Error loading expired users: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        if (progressBar != null) {
                            progressBar.setVisibility(android.view.View.GONE);
                        }
                    }
                });
    }
    
    private void updateSummaryCounts() {
        runOnUiThread(() -> {
            try {
                int totalCount = clients != null ? clients.size() : 0;
                int activeCount = 0;
                
                // Count active clients
                if (clients != null) {
                    for (Client client : clients) {
                        String status = client.getStatus();
                        if (status != null && (status.equals("Active") || status.equals("active"))) {
                            activeCount++;
                        }
                    }
                }
                
                // Update UI
                if (totalClientsValue != null) {
                    totalClientsValue.setText(String.valueOf(totalCount));
                }
                if (activeClientsValue != null) {
                    activeClientsValue.setText(String.valueOf(activeCount));
                }
            } catch (Exception e) {
                android.util.Log.e("ClientManagementActivity", "Error updating summary counts: " + e.getMessage());
            }
        });
    }
    
    private void updateUI() {
        if (progressBar != null) {
            progressBar.setVisibility(android.view.View.GONE);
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
}

