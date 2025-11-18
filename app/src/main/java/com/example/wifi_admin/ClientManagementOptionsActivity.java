package com.example.wifi_admin;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashSet;
import java.util.Set;

public class ClientManagementOptionsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private TextView totalClientsCount;
    private TextView activeUsersCount;
    private TextView expiredSubscriptionsCount;
    private TextView suspendPlanCount;
    private TextView deleteUserCount;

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
                window.setStatusBarColor(getResources().getColor(R.color.blue_card, getTheme()));
            } catch (Exception e) {
                // Fallback if color not found
            }
        }
        
        setContentView(R.layout.activity_client_management_options);
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        
        // Initialize count TextViews
        totalClientsCount = findViewById(R.id.totalClientsCount);
        activeUsersCount = findViewById(R.id.activeUsersCount);
        expiredSubscriptionsCount = findViewById(R.id.expiredSubscriptionsCount);
        suspendPlanCount = findViewById(R.id.suspendPlanCount);
        deleteUserCount = findViewById(R.id.deleteUserCount);
        
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Client Management");
            }
        }
        
        // Setup click listeners with null checks
        CardView totalClientsCard = findViewById(R.id.totalClientsCard);
        CardView activeUsersCard = findViewById(R.id.activeUsersCard);
        CardView expiredSubscriptionsCard = findViewById(R.id.expiredSubscriptionsCard);
        CardView suspendPlanCard = findViewById(R.id.suspendPlanCard);
        CardView deleteUserCard = findViewById(R.id.deleteUserCard);
        
        if (totalClientsCard != null) {
            totalClientsCard.setOnClickListener(v -> {
                Intent intent = new Intent(ClientManagementOptionsActivity.this, ClientManagementActivity.class);
                intent.putExtra("filter", "all");
                startActivity(intent);
            });
        }
        
        if (activeUsersCard != null) {
            activeUsersCard.setOnClickListener(v -> {
                Intent intent = new Intent(ClientManagementOptionsActivity.this, ClientManagementActivity.class);
                intent.putExtra("filter", "active");
                startActivity(intent);
            });
        }
        
        if (expiredSubscriptionsCard != null) {
            expiredSubscriptionsCard.setOnClickListener(v -> {
                Intent intent = new Intent(ClientManagementOptionsActivity.this, ClientManagementActivity.class);
                intent.putExtra("filter", "expired");
                startActivity(intent);
            });
        }
        
        if (suspendPlanCard != null) {
            suspendPlanCard.setOnClickListener(v -> {
                // Navigate to Suspend Plan activity
                Intent intent = new Intent(ClientManagementOptionsActivity.this, SuspendPlanActivity.class);
                startActivity(intent);
            });
        }
        
        if (deleteUserCard != null) {
            deleteUserCard.setOnClickListener(v -> {
                // Navigate to Delete User activity
                Intent intent = new Intent(ClientManagementOptionsActivity.this, DeleteUserActivity.class);
                startActivity(intent);
            });
        }
        
        // Load counts from Firestore
        loadCounts();
    }
    
    private void loadCounts() {
        loadTotalClients();
        loadActiveUsers();
        loadExpiredSubscriptions();
        loadSuspendedUsers();
        loadAllUsers(); // For delete user count
    }
    
    private void loadTotalClients() {
        try {
            Set<String> uniqueClientIds = new HashSet<>();
            int[] completedTasks = {0};
            int totalTasks = 3;
            
            // Count from users collection
            db.collection("users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            if (task.isSuccessful() && task.getResult() != null) {
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    String userId = document.getId();
                                    if (userId != null) {
                                        uniqueClientIds.add(userId);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle errors silently
                        }
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateTotalClients(uniqueClientIds.size());
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateTotalClients(uniqueClientIds.size());
                        }
                    });
            
            // Count from active_users collection
            db.collection("active_users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            if (task.isSuccessful() && task.getResult() != null) {
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    String userId = document.getId();
                                    if (userId != null) {
                                        uniqueClientIds.add(userId);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle errors silently
                        }
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateTotalClients(uniqueClientIds.size());
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateTotalClients(uniqueClientIds.size());
                        }
                    });
            
            // Count from expired_users collection
            db.collection("expired_users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            if (task.isSuccessful() && task.getResult() != null) {
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    String userId = document.getId();
                                    if (userId != null) {
                                        uniqueClientIds.add(userId);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle errors silently
                        }
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateTotalClients(uniqueClientIds.size());
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateTotalClients(uniqueClientIds.size());
                        }
                    });
        } catch (Exception e) {
            updateTotalClients(0);
        }
    }
    
    private void updateTotalClients(int count) {
        runOnUiThread(() -> {
            if (totalClientsCount != null) {
                totalClientsCount.setText(count + " Clients");
            }
        });
    }
    
    private void loadActiveUsers() {
        try {
            db.collection("active_users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            final int count;
                            if (task.isSuccessful() && task.getResult() != null) {
                                count = task.getResult().size();
                            } else {
                                count = 0;
                            }
                            runOnUiThread(() -> {
                                if (activeUsersCount != null) {
                                    activeUsersCount.setText(count + " Active");
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (activeUsersCount != null) {
                                    activeUsersCount.setText("0 Active");
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            if (activeUsersCount != null) {
                                activeUsersCount.setText("0 Active");
                            }
                        });
                    });
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (activeUsersCount != null) {
                    activeUsersCount.setText("0 Active");
                }
            });
        }
    }
    
    private void loadExpiredSubscriptions() {
        try {
            db.collection("expired_users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            final int count;
                            if (task.isSuccessful() && task.getResult() != null) {
                                count = task.getResult().size();
                            } else {
                                count = 0;
                            }
                            runOnUiThread(() -> {
                                if (expiredSubscriptionsCount != null) {
                                    expiredSubscriptionsCount.setText(count + " Expired");
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (expiredSubscriptionsCount != null) {
                                    expiredSubscriptionsCount.setText("0 Expired");
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            if (expiredSubscriptionsCount != null) {
                                expiredSubscriptionsCount.setText("0 Expired");
                            }
                        });
                    });
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (expiredSubscriptionsCount != null) {
                    expiredSubscriptionsCount.setText("0 Expired");
                }
            });
        }
    }
    
    private void loadSuspendedUsers() {
        try {
            // Count users with status "Suspended" from users collection
            db.collection("users")
                    .whereEqualTo("status", "Suspended")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            final int count;
                            if (task.isSuccessful() && task.getResult() != null) {
                                count = task.getResult().size();
                            } else {
                                count = 0;
                            }
                            runOnUiThread(() -> {
                                if (suspendPlanCount != null) {
                                    suspendPlanCount.setText(count + " Suspended");
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (suspendPlanCount != null) {
                                    suspendPlanCount.setText("0 Suspended");
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            if (suspendPlanCount != null) {
                                suspendPlanCount.setText("0 Suspended");
                            }
                        });
                    });
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (suspendPlanCount != null) {
                    suspendPlanCount.setText("0 Suspended");
                }
            });
        }
    }
    
    private void loadAllUsers() {
        try {
            // Count all users for delete user count
            Set<String> uniqueUserIds = new HashSet<>();
            int[] completedTasks = {0};
            int totalTasks = 3;
            
            db.collection("users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            if (task.isSuccessful() && task.getResult() != null) {
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    String userId = document.getId();
                                    if (userId != null) {
                                        uniqueUserIds.add(userId);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle errors
                        }
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateDeleteUserCount(uniqueUserIds.size());
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateDeleteUserCount(uniqueUserIds.size());
                        }
                    });
            
            db.collection("active_users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            if (task.isSuccessful() && task.getResult() != null) {
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    String userId = document.getId();
                                    if (userId != null) {
                                        uniqueUserIds.add(userId);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle errors
                        }
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateDeleteUserCount(uniqueUserIds.size());
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateDeleteUserCount(uniqueUserIds.size());
                        }
                    });
            
            db.collection("expired_users")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            if (task.isSuccessful() && task.getResult() != null) {
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    String userId = document.getId();
                                    if (userId != null) {
                                        uniqueUserIds.add(userId);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle errors
                        }
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateDeleteUserCount(uniqueUserIds.size());
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedTasks[0]++;
                        if (completedTasks[0] == totalTasks) {
                            updateDeleteUserCount(uniqueUserIds.size());
                        }
                    });
        } catch (Exception e) {
            updateDeleteUserCount(0);
        }
    }
    
    private void updateDeleteUserCount(int count) {
        runOnUiThread(() -> {
            if (deleteUserCount != null) {
                deleteUserCount.setText(count + " Users");
            }
        });
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh counts when activity resumes
        loadCounts();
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

