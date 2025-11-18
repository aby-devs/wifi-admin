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

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class PaymentsActivity extends AppCompatActivity {

    private RecyclerView paymentsRecyclerView;
    private PaymentAdapter paymentAdapter;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private List<Payment> payments;
    private TextView totalRevenueValue;
    private TextView pendingRevenueValue;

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
                window.setStatusBarColor(getResources().getColor(R.color.green_renew, getTheme()));
            } catch (Exception e) {
                // Fallback if color not found
            }
        }
        
        setContentView(R.layout.activity_payments);
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        payments = new ArrayList<>();
        
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Payment");
            }
        }
        
        // Initialize summary TextViews
        totalRevenueValue = findViewById(R.id.totalRevenueValue);
        pendingRevenueValue = findViewById(R.id.pendingRevenueValue);
        
        // Setup Payments RecyclerView
        paymentsRecyclerView = findViewById(R.id.paymentsRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        if (paymentsRecyclerView != null) {
            paymentsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            paymentAdapter = new PaymentAdapter(payments);
            paymentsRecyclerView.setAdapter(paymentAdapter);
        }
        
        // Load payments from Firestore
        loadPayments();
    }
    
    private void loadPayments() {
        runOnUiThread(() -> {
            if (progressBar != null) {
                progressBar.setVisibility(android.view.View.VISIBLE);
            }
        });
        
        payments.clear();
        
        // Fetch from "payments" collection (as defined in firestore.rules)
        // This is a top-level collection: payments/{paymentId}
        db.collection("payments")
                .get()
                .addOnCompleteListener(task -> {
                    runOnUiThread(() -> {
                        try {
                            if (progressBar != null) {
                                progressBar.setVisibility(android.view.View.GONE);
                            }
                            
                            if (task.isSuccessful() && task.getResult() != null) {
                                payments.clear();
                                int totalDocuments = task.getResult().size();
                                int successfullyParsed = 0;
                                
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    try {
                                        Payment payment = createPaymentFromDocument(document);
                                        if (payment != null) {
                                            payments.add(payment);
                                            successfullyParsed++;
                                        }
                                    } catch (Exception e) {
                                        // Log error for debugging but continue
                                        android.util.Log.e("PaymentsActivity", "Error parsing payment document: " + e.getMessage());
                                    }
                                }
                                
                                // Fetch user names for payments that don't have client names
                                fetchUserNamesForPayments();
                                
                                // Sort payments by date (most recent first)
                                sortPaymentsByDate();
                                calculateAndUpdateSummary();
                                updateUI();
                                
                                if (payments.isEmpty()) {
                                    if (totalDocuments > 0) {
                                        Toast.makeText(PaymentsActivity.this, "Found " + totalDocuments + " payment(s) but couldn't parse them. Check field names.", Toast.LENGTH_LONG).show();
                                    } else {
                                        Toast.makeText(PaymentsActivity.this, "No payments found in Firestore", Toast.LENGTH_SHORT).show();
                                    }
                                } else {
                                    // Successfully loaded payments
                                    android.util.Log.d("PaymentsActivity", "Successfully loaded " + successfullyParsed + " payment(s) out of " + totalDocuments);
                                }
                            } else {
                                // Error loading payments
                                payments.clear();
                                updateUI();
                                if (task.getException() != null) {
                                    String errorMsg = task.getException().getMessage();
                                    if (errorMsg != null) {
                                        if (errorMsg.contains("PERMISSION_DENIED")) {
                                            Toast.makeText(PaymentsActivity.this, "Permission denied. Please check Firestore rules.", Toast.LENGTH_LONG).show();
                                        } else {
                                            Toast.makeText(PaymentsActivity.this, "Error loading payments: " + errorMsg, Toast.LENGTH_SHORT).show();
                                        }
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle any errors
                            if (progressBar != null) {
                                progressBar.setVisibility(android.view.View.GONE);
                            }
                            payments.clear();
                            updateUI();
                            Toast.makeText(PaymentsActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        if (progressBar != null) {
                            progressBar.setVisibility(android.view.View.GONE);
                        }
                        payments.clear();
                        updateUI();
                        String errorMsg = e.getMessage();
                        if (errorMsg != null && errorMsg.contains("PERMISSION_DENIED")) {
                            Toast.makeText(PaymentsActivity.this, "Permission denied. Please check Firestore rules.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(PaymentsActivity.this, "Error: " + errorMsg, Toast.LENGTH_SHORT).show();
                        }
                    });
                });
    }
    
    private void loadPaymentsFromUsers() {
        // Load payments from user subcollections (users/{userId}/payments)
        // Also check active_users and expired_users collections
        java.util.List<String> collectionsToCheck = new java.util.ArrayList<>();
        collectionsToCheck.add("users");
        collectionsToCheck.add("active_users");
        collectionsToCheck.add("expired_users");
        
        int[] completedCollections = {0};
        int totalCollections = collectionsToCheck.size();
        payments.clear();
        
        for (String collectionName : collectionsToCheck) {
            db.collection(collectionName)
                    .get()
                    .addOnCompleteListener(task -> {
                        runOnUiThread(() -> {
                            try {
                                if (task.isSuccessful() && task.getResult() != null) {
                                    int[] completedUsers = {0};
                                    int totalUsers = task.getResult().size();
                                    
                                    if (totalUsers == 0) {
                                        // No users in this collection, mark collection as complete
                                        completedCollections[0]++;
                                        if (completedCollections[0] == totalCollections) {
                                            runOnUiThread(() -> {
                                                sortPaymentsByDate();
                                                if (progressBar != null) {
                                                    progressBar.setVisibility(android.view.View.GONE);
                                                }
                                                calculateAndUpdateSummary();
                                                updateUI();
                                            });
                                        }
                                    } else {
                                        for (QueryDocumentSnapshot userDoc : task.getResult()) {
                                            String userId = userDoc.getId();
                                            String userName = userDoc.getString("name");
                                            if (userName == null || userName.isEmpty()) {
                                                userName = userDoc.getString("email");
                                            }
                                            if (userName == null || userName.isEmpty()) {
                                                userName = "Unknown User";
                                            }
                                            
                                            final String finalUserName = userName;
                                            
                                            // Load payments for this user from the collection
                                            db.collection(collectionName).document(userId).collection("payments")
                                                    .get()
                                                    .addOnCompleteListener(paymentTask -> {
                                                        try {
                                                            if (paymentTask.isSuccessful() && paymentTask.getResult() != null) {
                                                                for (QueryDocumentSnapshot paymentDoc : paymentTask.getResult()) {
                                                                    try {
                                                                        Payment payment = createPaymentFromDocument(paymentDoc);
                                                                        if (payment != null) {
                                                                            // Set client name from user if not present
                                                                            if (payment.getClientName() == null || payment.getClientName().isEmpty() || payment.getClientName().equals("Unknown Client")) {
                                                                                payment.setClientName(finalUserName);
                                                                            }
                                                                            payments.add(payment);
                                                                        }
                                                                    } catch (Exception e) {
                                                                        // Skip invalid documents
                                                                    }
                                                                }
                                                            }
                                                        } catch (Exception e) {
                                                            // Handle errors
                                                        } finally {
                                                            completedUsers[0]++;
                                                            if (completedUsers[0] == totalUsers) {
                                                                completedCollections[0]++;
                                                                if (completedCollections[0] == totalCollections) {
                                                                    runOnUiThread(() -> {
                                                                        // Sort payments by date (most recent first)
                                                                        sortPaymentsByDate();
                                                                        if (progressBar != null) {
                                                                            progressBar.setVisibility(android.view.View.GONE);
                                                                        }
                                                                        if (payments.isEmpty()) {
                                                                            Toast.makeText(PaymentsActivity.this, "No payments found in Firestore", Toast.LENGTH_LONG).show();
                                                                        }
                                                                        calculateAndUpdateSummary();
                                                                        updateUI();
                                                                    });
                                                                }
                                                            }
                                                        }
                                                    })
                                                    .addOnFailureListener(e -> {
                                                        completedUsers[0]++;
                                                        if (completedUsers[0] == totalUsers) {
                                                            completedCollections[0]++;
                                                            if (completedCollections[0] == totalCollections) {
                                                                runOnUiThread(() -> {
                                                                    sortPaymentsByDate();
                                                                    if (progressBar != null) {
                                                                        progressBar.setVisibility(android.view.View.GONE);
                                                                    }
                                                                    calculateAndUpdateSummary();
                                                                    updateUI();
                                                                });
                                                            }
                                                        }
                                                    });
                                        }
                                    }
                                } else {
                                    // Error loading collection
                                    completedCollections[0]++;
                                    if (completedCollections[0] == totalCollections) {
                                        runOnUiThread(() -> {
                                            sortPaymentsByDate();
                                            if (progressBar != null) {
                                                progressBar.setVisibility(android.view.View.GONE);
                                            }
                                            calculateAndUpdateSummary();
                                            updateUI();
                                        });
                                    }
                                }
                            } catch (Exception e) {
                                completedCollections[0]++;
                                if (completedCollections[0] == totalCollections) {
                                    runOnUiThread(() -> {
                                        sortPaymentsByDate();
                                        if (progressBar != null) {
                                            progressBar.setVisibility(android.view.View.GONE);
                                        }
                                        calculateAndUpdateSummary();
                                        updateUI();
                                    });
                                }
                            }
                        });
                    })
                    .addOnFailureListener(e -> {
                        completedCollections[0]++;
                        if (completedCollections[0] == totalCollections) {
                            runOnUiThread(() -> {
                                sortPaymentsByDate();
                                if (progressBar != null) {
                                    progressBar.setVisibility(android.view.View.GONE);
                                }
                                calculateAndUpdateSummary();
                                updateUI();
                            });
                        }
                    });
        }
    }
    
    private void loadPaymentsWithoutOrder() {
        runOnUiThread(() -> {
            if (progressBar != null) {
                progressBar.setVisibility(android.view.View.VISIBLE);
            }
        });
        
        payments.clear();
        
        // Load without orderBy to avoid index requirements
        db.collection("payments")
                .get()
                .addOnCompleteListener(task -> {
                    runOnUiThread(() -> {
                        if (progressBar != null) {
                            progressBar.setVisibility(android.view.View.GONE);
                        }
                        
                        if (task.isSuccessful() && task.getResult() != null) {
                            try {
                                payments.clear();
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    try {
                                        Payment payment = createPaymentFromDocument(document);
                                        if (payment != null) {
                                            payments.add(payment);
                                        }
                                    } catch (Exception e) {
                                        // Skip invalid documents
                                    }
                                }
                                updateUI();
                            } catch (Exception e) {
                                // Handle errors
                                updateUI();
                            }
                        } else {
                            // Error loading, show empty list
                            payments.clear();
                            updateUI();
                            if (task.getException() != null && task.getException().getMessage() != null 
                                    && !task.getException().getMessage().contains("PERMISSION_DENIED")) {
                                Toast.makeText(PaymentsActivity.this, "Error loading payments: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                });
    }
    
    private Payment createPaymentFromDocument(QueryDocumentSnapshot document) {
        Payment payment = new Payment();
        
        try {
            if (document == null) {
                payment.setClientName("No document");
                payment.setAmount("0");
                payment.setDate("Unknown");
                payment.setStatus("Error");
                return payment;
            }
            
            String documentId = document.getId();
            if (documentId != null) {
                payment.setDocumentId(documentId);
            }
            
            // Get all data from document to see what fields exist
            java.util.Map<String, Object> data = document.getData();
            if (data != null) {
                android.util.Log.d("PaymentsActivity", "Payment document ID: " + documentId);
                android.util.Log.d("PaymentsActivity", "Document fields: " + data.keySet().toString());
                // Log all field values for debugging
                for (String key : data.keySet()) {
                    Object value = data.get(key);
                    android.util.Log.d("PaymentsActivity", "  " + key + " = " + (value != null ? value.toString() : "null"));
                }
            }
            
            // Fetch client name - try multiple field names from "payments" collection
            String clientName = getStringField(document, "clientName");
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "name");
            }
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "customerName");
            }
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "userName");
            }
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "user");
            }
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "customer");
            }
            
            // Get userId - we'll use this to lookup the user's name
            String userId = getStringField(document, "userId");
            if (userId == null || userId.isEmpty()) {
                userId = getStringField(document, "user_id");
            }
            if (userId == null || userId.isEmpty()) {
                userId = getStringField(document, "uid");
            }
            if (userId == null || userId.isEmpty()) {
                // Try to get from nested user object
                try {
                    Object userObj = document.get("user");
                    if (userObj instanceof java.util.Map) {
                        @SuppressWarnings("unchecked")
                        java.util.Map<String, Object> userMap = (java.util.Map<String, Object>) userObj;
                        Object uidObj = userMap.get("userId");
                        if (uidObj != null) {
                            userId = String.valueOf(uidObj);
                        }
                        if (userId == null || userId.isEmpty()) {
                            uidObj = userMap.get("uid");
                            if (uidObj != null) {
                                userId = String.valueOf(uidObj);
                            }
                        }
                    }
                } catch (Exception e) {
                    // Ignore
                }
            }
            
            // Store userId in payment for later lookup
            if (userId != null && !userId.isEmpty()) {
                payment.setUserId(userId);
            }
            
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "email");
            }
            if (clientName == null || clientName.isEmpty()) {
                // Try to get from nested object
                try {
                    Object userObj = document.get("user");
                    if (userObj instanceof java.util.Map) {
                        @SuppressWarnings("unchecked")
                        java.util.Map<String, Object> userMap = (java.util.Map<String, Object>) userObj;
                        Object nameObj = userMap.get("name");
                        if (nameObj != null) {
                            clientName = String.valueOf(nameObj);
                        }
                    }
                } catch (Exception e) {
                    // Ignore nested object errors
                }
            }
            
            // Fetch amount - try multiple field names and types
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
            // Try to get as number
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
            
            // Fetch date - try multiple field names
            String date = getStringField(document, "date");
            if (date == null || date.isEmpty()) {
                date = getStringField(document, "paymentDate");
            }
            if (date == null || date.isEmpty()) {
                date = getStringField(document, "transactionDate");
            }
            if (date == null || date.isEmpty()) {
                date = getTimestampAsString(document, "paymentDate");
            }
            if (date == null || date.isEmpty()) {
                date = getTimestampAsString(document, "createdAt");
            }
            if (date == null || date.isEmpty()) {
                date = getTimestampAsString(document, "timestamp");
            }
            if (date == null || date.isEmpty()) {
                date = getTimestampAsString(document, "date");
            }
            if (date == null || date.isEmpty()) {
                date = getTimestampAsString(document, "created_at");
            }
            if (date == null || date.isEmpty()) {
                date = getTimestampAsString(document, "time");
            }
            
            // Fetch status
            String status = getStringField(document, "status");
            if (status == null || status.isEmpty()) {
                status = getStringField(document, "paymentStatus");
            }
            if (status == null || status.isEmpty()) {
                status = getStringField(document, "state");
            }
            
            // Set defaults if still null - but don't use documentId as clientName
            // If we have userId, we'll look it up later, so use a placeholder
            if (clientName == null || clientName.isEmpty()) {
                if (userId != null && !userId.isEmpty()) {
                    // We'll look up the name, use placeholder for now
                    clientName = "Loading...";
                } else {
                    clientName = "Unknown Client";
                }
            }
            if (amount == null || amount.isEmpty()) {
                amount = "0";
            }
            if (date == null || date.isEmpty()) {
                date = "Unknown date";
            }
            if (status == null || status.isEmpty()) {
                status = "Pending";
            }
            
            payment.setClientName(clientName);
            payment.setAmount(amount);
            payment.setDate(date);
            payment.setStatus(status);
            
            // Log for debugging - show what fields were found
            android.util.Log.d("PaymentsActivity", "Parsed payment - ID: " + documentId + 
                ", Client: " + clientName + ", Amount: " + amount + ", Date: " + date + ", Status: " + status);
            
            return payment;
        } catch (Exception e) {
            // Log the error with full stack trace
            android.util.Log.e("PaymentsActivity", "Error parsing payment document " + (document != null ? document.getId() : "null"), e);
            
            // Try to get at least the document ID
            if (document != null) {
                payment.setDocumentId(document.getId());
                // Try to get any readable fields even if parsing failed
                try {
                    java.util.Map<String, Object> data = document.getData();
                    if (data != null) {
                        android.util.Log.e("PaymentsActivity", "Available fields in document: " + data.keySet());
                    }
                } catch (Exception ex) {
                    // Ignore
                }
            }
            payment.setClientName("Error parsing");
            payment.setAmount("0");
            payment.setDate("Unknown");
            payment.setStatus("Error");
            return payment;
        }
    }
    
    // Helper method to safely get string field
    private String getStringField(QueryDocumentSnapshot document, String fieldName) {
        try {
            return document.getString(fieldName);
        } catch (Exception e) {
            return null;
        }
    }
    
    // Helper method to get number field as string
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
    
    // Helper method to get timestamp field as formatted string
    private String getTimestampAsString(QueryDocumentSnapshot document, String fieldName) {
        try {
            com.google.firebase.Timestamp timestamp = document.getTimestamp(fieldName);
            if (timestamp != null) {
                return new java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                        .format(timestamp.toDate());
            }
        } catch (Exception e) {
            // Ignore
        }
        return null;
    }
    
    // Fetch user names for payments that don't have client names
    private void fetchUserNamesForPayments() {
        // Collect all unique userIds that need lookup
        java.util.Set<String> userIdsToLookup = new java.util.HashSet<>();
        for (Payment payment : payments) {
            if ((payment.getClientName() == null || payment.getClientName().isEmpty() || 
                 payment.getClientName().equals("Unknown Client") || payment.getClientName().equals("Error parsing") ||
                 payment.getClientName().equals("Loading...")) 
                && payment.getUserId() != null && !payment.getUserId().isEmpty()) {
                userIdsToLookup.add(payment.getUserId());
                android.util.Log.d("PaymentsActivity", "Need to lookup name for userId: " + payment.getUserId());
            }
        }
        
        if (userIdsToLookup.isEmpty()) {
            android.util.Log.d("PaymentsActivity", "No userIds to lookup - all payments have names or no userIds found");
            return; // All payments already have client names
        }
        
        android.util.Log.d("PaymentsActivity", "Looking up " + userIdsToLookup.size() + " user(s)");
        
        // Create a map to store userId -> userName mappings
        java.util.Map<String, String> userIdToNameMap = new java.util.HashMap<>();
        int[] completedLookups = {0};
        int totalLookups = userIdsToLookup.size() * 3; // Check 3 collections
        
        // Check users collection
        for (String userId : userIdsToLookup) {
            db.collection("users").document(userId)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            String name = task.getResult().getString("name");
                            if (name == null || name.isEmpty()) {
                                name = task.getResult().getString("email");
                            }
                            if (name != null && !name.isEmpty()) {
                                userIdToNameMap.put(userId, name);
                                android.util.Log.d("PaymentsActivity", "Found name in users: " + userId + " -> " + name);
                            }
                        }
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updatePaymentNames(userIdToNameMap);
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updatePaymentNames(userIdToNameMap);
                        }
                    });
            
            // Check active_users collection
            db.collection("active_users").document(userId)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            String name = task.getResult().getString("name");
                            if (name == null || name.isEmpty()) {
                                name = task.getResult().getString("email");
                            }
                            if (name != null && !name.isEmpty()) {
                                userIdToNameMap.put(userId, name);
                                android.util.Log.d("PaymentsActivity", "Found name in active_users: " + userId + " -> " + name);
                            }
                        }
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updatePaymentNames(userIdToNameMap);
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updatePaymentNames(userIdToNameMap);
                        }
                    });
            
            // Check expired_users collection
            db.collection("expired_users").document(userId)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            String name = task.getResult().getString("name");
                            if (name == null || name.isEmpty()) {
                                name = task.getResult().getString("email");
                            }
                            if (name != null && !name.isEmpty()) {
                                userIdToNameMap.put(userId, name);
                                android.util.Log.d("PaymentsActivity", "Found name in expired_users: " + userId + " -> " + name);
                            }
                        }
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updatePaymentNames(userIdToNameMap);
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updatePaymentNames(userIdToNameMap);
                        }
                    });
        }
    }
    
    private void updatePaymentNames(java.util.Map<String, String> userIdToNameMap) {
        boolean updated = false;
        android.util.Log.d("PaymentsActivity", "Updating payment names. Map size: " + userIdToNameMap.size());
        
        for (Payment payment : payments) {
            if (payment.getUserId() != null && !payment.getUserId().isEmpty()) {
                String userName = userIdToNameMap.get(payment.getUserId());
                if (userName != null && !userName.isEmpty()) {
                    if (payment.getClientName() == null || payment.getClientName().isEmpty() || 
                        payment.getClientName().equals("Unknown Client") || payment.getClientName().equals("Error parsing") ||
                        payment.getClientName().equals("Loading...")) {
                        payment.setClientName(userName);
                        updated = true;
                        android.util.Log.d("PaymentsActivity", "Updated payment " + payment.getDocumentId() + " with name: " + userName);
                    }
                } else {
                    android.util.Log.d("PaymentsActivity", "No name found for userId: " + payment.getUserId());
                }
            } else {
                android.util.Log.d("PaymentsActivity", "Payment " + payment.getDocumentId() + " has no userId");
            }
        }
        
        if (updated) {
            runOnUiThread(() -> {
                updateUI();
            });
        } else {
            android.util.Log.d("PaymentsActivity", "No payment names were updated");
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh payments when activity resumes
        loadPayments();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up resources if needed
    }
    
    private void sortPaymentsByDate() {
        Collections.sort(payments, new Comparator<Payment>() {
            @Override
            public int compare(Payment p1, Payment p2) {
                // Try to parse dates and sort by most recent first
                try {
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault());
                    java.util.Date date1 = sdf.parse(p1.getDate());
                    java.util.Date date2 = sdf.parse(p2.getDate());
                    if (date1 != null && date2 != null) {
                        return date2.compareTo(date1); // Descending order (most recent first)
                    }
                } catch (Exception e) {
                    // If parsing fails, keep original order
                }
                return 0;
            }
        });
    }
    
    private void calculateAndUpdateSummary() {
        double totalRevenue = 0.0;
        double pendingRevenue = 0.0;
        
        for (Payment payment : payments) {
            try {
                String amountStr = payment.getAmount();
                if (amountStr != null && !amountStr.isEmpty()) {
                    // Remove currency symbols and extract number
                    amountStr = amountStr.replaceAll("[^0-9.]", "");
                    if (!amountStr.isEmpty()) {
                        double amount = Double.parseDouble(amountStr);
                        String status = payment.getStatus();
                        if (status != null) {
                            status = status.toLowerCase();
                            if (status.contains("completed") || status.contains("success") || status.contains("paid")) {
                                totalRevenue += amount;
                            } else if (status.contains("pending") || status.contains("waiting") || status.contains("processing")) {
                                pendingRevenue += amount;
                            } else {
                                // For other statuses, check if it's not explicitly failed/cancelled
                                if (!status.contains("failed") && !status.contains("cancelled") && !status.contains("rejected")) {
                                    // Assume pending if not explicitly completed
                                    pendingRevenue += amount;
                                }
                            }
                        } else {
                            // If no status, assume pending
                            pendingRevenue += amount;
                        }
                    }
                }
            } catch (NumberFormatException e) {
                // Skip invalid amounts
            }
        }
        
        // Create final copies for use in lambda
        final double finalTotalRevenue = totalRevenue;
        final double finalPendingRevenue = pendingRevenue;
        
        // Update UI with calculated values
        runOnUiThread(() -> {
            if (totalRevenueValue != null) {
                String formattedRevenue = String.format("Ksh %,.0f", finalTotalRevenue);
                totalRevenueValue.setText(formattedRevenue);
            }
            if (pendingRevenueValue != null) {
                String formattedPending = String.format("Ksh %,.0f", finalPendingRevenue);
                pendingRevenueValue.setText(formattedPending);
            }
        });
    }
    
    private void updateUI() {
        runOnUiThread(() -> {
            try {
                if (progressBar != null) {
                    progressBar.setVisibility(android.view.View.GONE);
                }
                if (paymentAdapter != null) {
                    // Update the adapter with the new payments list
                    paymentAdapter.updatePayments(payments);
                } else if (paymentsRecyclerView != null) {
                    // Create adapter if it doesn't exist
                    paymentAdapter = new PaymentAdapter(payments);
                    paymentsRecyclerView.setAdapter(paymentAdapter);
                }
            } catch (Exception e) {
                // Handle any UI update errors silently
            }
        });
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

