package com.example.wifi_admin;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private TextView totalClientsValue;
    private TextView activeSubscriptionsValue;
    private TextView expiredSubscriptionsValue;
    private TextView totalRevenueValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Force light mode
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        
        // Set status bar color to purple
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            try {
                window.setStatusBarColor(getResources().getColor(R.color.purple, getTheme()));
            } catch (Exception e) {
                // Fallback if color not found
            }
        }
        
        // Initialize Firebase Auth and Firestore
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        // Check if user is authenticated
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            // User is not logged in, redirect to LoginActivity
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.activity_main);
        
        // Initialize summary card TextViews
        totalClientsValue = findViewById(R.id.totalClientsValue);
        activeSubscriptionsValue = findViewById(R.id.activeSubscriptionsValue);
        expiredSubscriptionsValue = findViewById(R.id.expiredSubscriptionsValue);
        totalRevenueValue = findViewById(R.id.totalRevenueValue);
        
        // Set up click listeners for management cards
        CardView clientManagementCard = findViewById(R.id.clientManagementCard);
        CardView paymentsCard = findViewById(R.id.paymentsCard);
        CardView chatSupportCard = findViewById(R.id.chatSupportCard);
        CardView planManagementCard = findViewById(R.id.planManagementCard);
        
        if (clientManagementCard != null) {
            clientManagementCard.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, ClientManagementOptionsActivity.class);
                startActivity(intent);
            });
        }
        
        if (paymentsCard != null) {
            paymentsCard.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, PaymentsActivity.class);
                startActivity(intent);
            });
        }
        
        if (chatSupportCard != null) {
            chatSupportCard.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, ChatSupportActivity.class);
                startActivity(intent);
            });
        }
        
        if (planManagementCard != null) {
            planManagementCard.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, PlanManagementActivity.class);
                startActivity(intent);
            });
        }
        
        // Load summary data from Firestore
        loadSummaryData();
    }
    
    private void loadSummaryData() {
        loadTotalClients();
        loadActiveSubscriptions();
        loadExpiredSubscriptions();
        loadTotalRevenue();
    }
    
    private void loadTotalClients() {
        try {
            // First, fetch all admin user IDs from the "admin" collection
            // Then count unique clients from all collections, excluding all admin users
            db.collection("admin")
                    .get()
                    .addOnCompleteListener(adminTask -> {
                        try {
                            Set<String> adminUserIds = new HashSet<>();
                            
                            // Also exclude the current logged-in user (if they're an admin)
                            FirebaseUser currentUser = mAuth.getCurrentUser();
                            if (currentUser != null && currentUser.getUid() != null) {
                                adminUserIds.add(currentUser.getUid());
                            }
                            
                            // Collect all admin user IDs
                            if (adminTask.isSuccessful() && adminTask.getResult() != null) {
                                for (QueryDocumentSnapshot document : adminTask.getResult()) {
                                    String adminId = document.getId();
                                    if (adminId != null && !adminId.isEmpty()) {
                                        adminUserIds.add(adminId);
                                    }
                                    // Also check if userId field exists
                                    String userId = document.getString("userId");
                                    if (userId != null && !userId.isEmpty()) {
                                        adminUserIds.add(userId);
                                    }
                                    // Also check email field to match by email if needed
                                    String email = document.getString("email");
                                    if (email != null && !email.isEmpty()) {
                                        // Store email for later comparison
                                        adminUserIds.add("email:" + email.toLowerCase());
                                    }
                                }
                            }
                            
                            // Now count clients, excluding all admin users
                            final Set<String> finalAdminUserIds = adminUserIds;
                            Set<String> uniqueClientIds = new HashSet<>();
                            int[] completedTasks = {0};
                            int totalTasks = 3; // 3 user collections
                            
                            // Helper method to check if a user should be excluded
                            // Returns true if the user should be excluded (is an admin)
                            java.util.function.Function<QueryDocumentSnapshot, Boolean> shouldExcludeUser = document -> {
                                String userId = document.getId();
                                if (userId != null && finalAdminUserIds.contains(userId)) {
                                    return true;
                                }
                                // Check userId field
                                String docUserId = document.getString("userId");
                                if (docUserId != null && !docUserId.isEmpty() && finalAdminUserIds.contains(docUserId)) {
                                    return true;
                                }
                                // Check email field
                                String email = document.getString("email");
                                if (email != null && !email.isEmpty() && finalAdminUserIds.contains("email:" + email.toLowerCase())) {
                                    return true;
                                }
                                return false;
                            };
                            
                            // Count from users collection (exclude all admin users)
                            db.collection("users")
                                    .get()
                                    .addOnCompleteListener(task -> {
                                        try {
                                            if (task.isSuccessful() && task.getResult() != null) {
                                                for (QueryDocumentSnapshot document : task.getResult()) {
                                                    if (!shouldExcludeUser.apply(document)) {
                                                        String userId = document.getId();
                                                        if (userId != null && !userId.isEmpty()) {
                                                            uniqueClientIds.add(userId);
                                                        }
                                                    }
                                                }
                                            }
                                        } catch (Exception e) {
                                            // Handle any errors silently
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
                            
                            // Count from active_users collection (exclude all admin users)
                            db.collection("active_users")
                                    .get()
                                    .addOnCompleteListener(task -> {
                                        try {
                                            if (task.isSuccessful() && task.getResult() != null) {
                                                for (QueryDocumentSnapshot document : task.getResult()) {
                                                    if (!shouldExcludeUser.apply(document)) {
                                                        String userId = document.getId();
                                                        if (userId != null && !userId.isEmpty()) {
                                                            uniqueClientIds.add(userId);
                                                        }
                                                    }
                                                }
                                            }
                                        } catch (Exception e) {
                                            // Handle any errors silently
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
                            
                            // Count from expired_users collection (exclude all admin users)
                            db.collection("expired_users")
                                    .get()
                                    .addOnCompleteListener(task -> {
                                        try {
                                            if (task.isSuccessful() && task.getResult() != null) {
                                                for (QueryDocumentSnapshot document : task.getResult()) {
                                                    if (!shouldExcludeUser.apply(document)) {
                                                        String userId = document.getId();
                                                        if (userId != null && !userId.isEmpty()) {
                                                            uniqueClientIds.add(userId);
                                                        }
                                                    }
                                                }
                                            }
                                        } catch (Exception e) {
                                            // Handle any errors silently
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
                            // If admin fetch fails, still try to count clients (just won't exclude admins)
                            updateTotalClients(0);
                        }
                    })
                    .addOnFailureListener(e -> {
                        // If admin fetch fails, set to 0
                        updateTotalClients(0);
                    });
        } catch (Exception e) {
            // If anything fails, set to 0
            updateTotalClients(0);
        }
    }
    
    private void updateTotalClients(int count) {
        runOnUiThread(() -> {
            if (totalClientsValue != null) {
                totalClientsValue.setText(String.valueOf(count));
            }
        });
    }
    
    private void loadActiveSubscriptions() {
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
                                if (activeSubscriptionsValue != null) {
                                    activeSubscriptionsValue.setText(String.valueOf(count));
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (activeSubscriptionsValue != null) {
                                    activeSubscriptionsValue.setText("0");
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            if (activeSubscriptionsValue != null) {
                                activeSubscriptionsValue.setText("0");
                            }
                        });
                    });
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (activeSubscriptionsValue != null) {
                    activeSubscriptionsValue.setText("0");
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
                                if (expiredSubscriptionsValue != null) {
                                    expiredSubscriptionsValue.setText(String.valueOf(count));
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (expiredSubscriptionsValue != null) {
                                    expiredSubscriptionsValue.setText("0");
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            if (expiredSubscriptionsValue != null) {
                                expiredSubscriptionsValue.setText("0");
                            }
                        });
                    });
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (expiredSubscriptionsValue != null) {
                    expiredSubscriptionsValue.setText("0");
                }
            });
        }
    }
    
    private void loadTotalRevenue() {
        try {
            // Use the same approach as PaymentsActivity: load payments and calculate revenue
            db.collection("payments")
                    .get()
                    .addOnCompleteListener(task -> {
                        try {
                            double totalRevenue = 0.0;
                            if (task.isSuccessful() && task.getResult() != null) {
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    try {
                                        // Parse amount using same logic as PaymentsActivity
                                        String amountStr = getAmountFromDocument(document);
                                        
                                        if (amountStr != null && !amountStr.isEmpty()) {
                                            // Remove currency symbols and extract number (same as PaymentsActivity)
                                            amountStr = amountStr.replaceAll("[^0-9.]", "");
                                            if (!amountStr.isEmpty()) {
                                                double amount = Double.parseDouble(amountStr);
                                                
                                                // Get status using same logic as PaymentsActivity
                                                String status = getStatusFromDocument(document);
                                                
                                                // Calculate revenue using same logic as PaymentsActivity.calculateAndUpdateSummary()
                                                if (status != null) {
                                                    status = status.toLowerCase();
                                                    if (status.contains("completed") || 
                                                        status.contains("success") || 
                                                        status.contains("paid")) {
                                                        totalRevenue += amount;
                                                    }
                                                }
                                            }
                                        }
                                    } catch (Exception e) {
                                        // Skip this document if there's an error
                                    }
                                }
                            }
                            final double finalTotalRevenue = totalRevenue;
                            runOnUiThread(() -> {
                                if (totalRevenueValue != null) {
                                    // Format the revenue with currency symbol (same as PaymentsActivity)
                                    String formattedRevenue = String.format("Ksh %,.0f", finalTotalRevenue);
                                    totalRevenueValue.setText(formattedRevenue);
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                if (totalRevenueValue != null) {
                                    totalRevenueValue.setText("Ksh 0");
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            if (totalRevenueValue != null) {
                                totalRevenueValue.setText("Ksh 0");
                            }
                        });
                    });
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (totalRevenueValue != null) {
                    totalRevenueValue.setText("Ksh 0");
                }
            });
        }
    }
    
    // Helper method to get amount from document (same logic as PaymentsActivity)
    private String getAmountFromDocument(QueryDocumentSnapshot document) {
        // Try as string first
        String amount = getStringField(document, "amount");
        if (amount == null || amount.isEmpty()) {
            amount = getStringField(document, "paymentAmount");
        }
        if (amount == null || amount.isEmpty()) {
            amount = getStringField(document, "total");
        }
        if (amount == null || amount.isEmpty()) {
            amount = getStringField(document, "price");
        }
        if (amount == null || amount.isEmpty()) {
            amount = getStringField(document, "value");
        }
        // Try as number if string didn't work
        if (amount == null || amount.isEmpty()) {
            amount = getNumberAsString(document, "amount");
        }
        if (amount == null || amount.isEmpty()) {
            amount = getNumberAsString(document, "paymentAmount");
        }
        if (amount == null || amount.isEmpty()) {
            amount = getNumberAsString(document, "total");
        }
        if (amount == null || amount.isEmpty()) {
            amount = getNumberAsString(document, "price");
        }
        return amount;
    }
    
    // Helper method to get status from document (same logic as PaymentsActivity)
    private String getStatusFromDocument(QueryDocumentSnapshot document) {
        String status = getStringField(document, "status");
        if (status == null || status.isEmpty()) {
            status = getStringField(document, "paymentStatus");
        }
        if (status == null || status.isEmpty()) {
            status = getStringField(document, "state");
        }
        return status;
    }
    
    // Helper method to safely get string field (same as PaymentsActivity)
    private String getStringField(QueryDocumentSnapshot document, String fieldName) {
        try {
            return document.getString(fieldName);
        } catch (Exception e) {
            return null;
        }
    }
    
    // Helper method to get number field as string (same as PaymentsActivity)
    private String getNumberAsString(QueryDocumentSnapshot document, String fieldName) {
        try {
            Object obj = document.get(fieldName);
            if (obj != null) {
                if (obj instanceof Number) {
                    return String.valueOf(((Number) obj).doubleValue());
                } else {
                    return String.valueOf(obj);
                }
            }
        } catch (Exception e) {
            // Ignore
        }
        return null;
    }
    
    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    @Override
    protected void onStart() {
        super.onStart();
        // Check if user is still authenticated
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            // User has been logged out, redirect to LoginActivity
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        } else {
            // Refresh summary data when activity resumes
            loadSummaryData();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh summary data when activity resumes
        if (mAuth.getCurrentUser() != null) {
            loadSummaryData();
        }
    }
}