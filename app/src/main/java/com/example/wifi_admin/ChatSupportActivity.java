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
import java.util.List;

public class ChatSupportActivity extends AppCompatActivity {

    private RecyclerView chatRecyclerView;
    private ChatAdapter chatAdapter;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private List<ChatMessage> chats;
    private TextView totalChatsCount;
    private TextView unreadChatsCount;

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
        
        setContentView(R.layout.activity_chat_support);
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        chats = new ArrayList<>();
        
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Chat Support");
            }
        }
        
        // Setup RecyclerView
        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        totalChatsCount = findViewById(R.id.totalChatsCount);
        unreadChatsCount = findViewById(R.id.unreadChatsCount);
        
        if (chatRecyclerView != null) {
            chatRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            chatAdapter = new ChatAdapter(chats);
            // Set callback to refresh chat list after sending reply
            chatAdapter.setOnReplySentCallback(() -> {
                loadChatMessages();
            });
            chatRecyclerView.setAdapter(chatAdapter);
        }
        
        // Initialize counts to 0
        if (totalChatsCount != null) {
            totalChatsCount.setText("0");
        }
        if (unreadChatsCount != null) {
            unreadChatsCount.setText("0");
        }
        
        // Load chat messages from Firestore
        loadChatMessages();
    }
    
    private void loadChatMessages() {
        runOnUiThread(() -> {
            if (progressBar != null) {
                progressBar.setVisibility(android.view.View.VISIBLE);
            }
        });
        
        chats.clear();
        
        // Fetch from "chatMessages" collection (as defined in firestore.rules and ChatAdapter)
        db.collection("chatMessages")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    runOnUiThread(() -> {
                        try {
                            if (progressBar != null) {
                                progressBar.setVisibility(android.view.View.GONE);
                            }
                            
                            if (task.isSuccessful() && task.getResult() != null) {
                                chats.clear();
                                int totalDocuments = task.getResult().size();
                                int successfullyParsed = 0;
                                
                                for (QueryDocumentSnapshot document : task.getResult()) {
                                    try {
                                        ChatMessage chat = createChatFromDocument(document);
                                        if (chat != null) {
                                            // Filter out admin replies - only show user messages
                                            String sender = chat.getSender();
                                            String clientName = chat.getClientName();
                                            
                                            // Add if it's a user message (not from admin)
                                            if (sender == null || (!sender.equals("admin") && !sender.equals("Admin"))) {
                                                if (clientName == null || clientName.isEmpty() || 
                                                    clientName.equals("Unknown Client") || clientName.equals("Error parsing")) {
                                                    // If no client name but has userId, we'll look it up
                                                    if (chat.getUserId() != null && !chat.getUserId().isEmpty()) {
                                                        chat.setClientName("Loading...");
                                                    }
                                                }
                                                chats.add(chat);
                                                successfullyParsed++;
                                            }
                                        }
                                    } catch (Exception e) {
                                        android.util.Log.e("ChatSupportActivity", "Error parsing chat document: " + e.getMessage());
                                    }
                                }
                                
                                // Fetch user names for chats that don't have client names
                                fetchUserNamesForChats();
                                
                                // Update counts
                                updateChatCounts();
                                
                                updateUI();
                                
                                if (chats.isEmpty()) {
                                    if (totalDocuments > 0) {
                                        Toast.makeText(ChatSupportActivity.this, "Found " + totalDocuments + " chat(s) but couldn't parse them. Check field names.", Toast.LENGTH_LONG).show();
                                    } else {
                                        Toast.makeText(ChatSupportActivity.this, "No chat messages found", Toast.LENGTH_SHORT).show();
                                    }
                                } else {
                                    android.util.Log.d("ChatSupportActivity", "Successfully loaded " + successfullyParsed + " chat(s) out of " + totalDocuments);
                                }
                            } else {
                                // Error loading chat messages
                                chats.clear();
                                updateChatCounts();
                                updateUI();
                                if (task.getException() != null) {
                                    String errorMsg = task.getException().getMessage();
                                    if (errorMsg != null) {
                                        if (errorMsg.contains("PERMISSION_DENIED")) {
                                            Toast.makeText(ChatSupportActivity.this, "Permission denied. Please check Firestore rules.", Toast.LENGTH_LONG).show();
                                        } else if (errorMsg.contains("index")) {
                                            // Index required, try without orderBy
                                            loadChatMessagesWithoutOrder();
                                            return;
                                        } else {
                                            Toast.makeText(ChatSupportActivity.this, "Error: " + errorMsg, Toast.LENGTH_SHORT).show();
                                        }
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // Handle any errors
                            if (progressBar != null) {
                                progressBar.setVisibility(android.view.View.GONE);
                            }
                            chats.clear();
                            updateChatCounts();
                            updateUI();
                            Toast.makeText(ChatSupportActivity.this, "Error loading chats: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        if (progressBar != null) {
                            progressBar.setVisibility(android.view.View.GONE);
                        }
                        chats.clear();
                        updateChatCounts();
                        updateUI();
                        String errorMsg = e.getMessage();
                        if (errorMsg != null && errorMsg.contains("PERMISSION_DENIED")) {
                            Toast.makeText(ChatSupportActivity.this, "Permission denied. Please check Firestore rules.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(ChatSupportActivity.this, "Error: " + errorMsg, Toast.LENGTH_SHORT).show();
                        }
                    });
                });
    }
    
    private void loadChatMessagesWithoutOrder() {
        // Load without orderBy to avoid index requirements
        db.collection("chatMessages")
                .get()
                .addOnCompleteListener(task -> {
                    runOnUiThread(() -> {
                        if (progressBar != null) {
                            progressBar.setVisibility(android.view.View.GONE);
                        }
                        
                        if (task.isSuccessful() && task.getResult() != null) {
                            chats.clear();
                            int totalDocuments = task.getResult().size();
                            
                            for (QueryDocumentSnapshot document : task.getResult()) {
                                try {
                                    ChatMessage chat = createChatFromDocument(document);
                                    if (chat != null) {
                                        // Filter out admin replies
                                        String sender = chat.getSender();
                                        if (sender == null || (!sender.equals("admin") && !sender.equals("Admin"))) {
                                            if (chat.getClientName() == null || chat.getClientName().isEmpty() || 
                                                chat.getClientName().equals("Unknown Client") || chat.getClientName().equals("Error parsing")) {
                                                if (chat.getUserId() != null && !chat.getUserId().isEmpty()) {
                                                    chat.setClientName("Loading...");
                                                }
                                            }
                                            chats.add(chat);
                                        }
                                    }
                                } catch (Exception e) {
                                    android.util.Log.e("ChatSupportActivity", "Error parsing chat: " + e.getMessage());
                                }
                            }
                            
                            // Fetch user names for chats that don't have client names
                            fetchUserNamesForChats();
                            
                            // Update counts
                            updateChatCounts();
                            
                            updateUI();
                            
                            if (chats.isEmpty() && totalDocuments > 0) {
                                Toast.makeText(ChatSupportActivity.this, "Found " + totalDocuments + " chat(s) but couldn't parse them.", Toast.LENGTH_LONG).show();
                            }
                        } else {
                            chats.clear();
                            updateChatCounts();
                            updateUI();
                        }
                    });
                });
    }
    
    
    private ChatMessage createChatFromDocument(QueryDocumentSnapshot document) {
        ChatMessage chat = new ChatMessage();
        
        try {
            if (document == null) {
                chat.setClientName("No document");
                chat.setMessage("No message");
                chat.setTime("Unknown");
                chat.setStatus("Error");
                return chat;
            }
            
            String documentId = document.getId();
            if (documentId != null) {
                chat.setDocumentId(documentId);
            }
            
            // Get all data from document to see what fields exist
            java.util.Map<String, Object> data = document.getData();
            if (data != null) {
                android.util.Log.d("ChatSupportActivity", "Chat document ID: " + documentId);
                android.util.Log.d("ChatSupportActivity", "Document fields: " + data.keySet().toString());
                // Log all field values for debugging
                for (String key : data.keySet()) {
                    Object value = data.get(key);
                    android.util.Log.d("ChatSupportActivity", "  " + key + " = " + (value != null ? value.toString() : "null"));
                }
            }
            
            // Fetch client name - try multiple field names
            String clientName = getStringField(document, "clientName");
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "name");
            }
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "senderName");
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
            
            // Store userId in chat for later lookup
            if (userId != null && !userId.isEmpty()) {
                chat.setUserId(userId);
            }
            
            if (clientName == null || clientName.isEmpty()) {
                clientName = getStringField(document, "email");
            }
            
            // Fetch message - try multiple field names
            String message = getStringField(document, "message");
            if (message == null || message.isEmpty()) {
                message = getStringField(document, "text");
            }
            if (message == null || message.isEmpty()) {
                message = getStringField(document, "content");
            }
            if (message == null || message.isEmpty()) {
                message = getStringField(document, "msg");
            }
            if (message == null || message.isEmpty()) {
                message = getStringField(document, "body");
            }
            
            // Fetch time/timestamp - try multiple field names
            String time = getStringField(document, "time");
            if (time == null || time.isEmpty()) {
                time = getStringField(document, "date");
            }
            if (time == null || time.isEmpty()) {
                time = getTimestampAsString(document, "timestamp");
            }
            if (time == null || time.isEmpty()) {
                time = getTimestampAsString(document, "createdAt");
            }
            if (time == null || time.isEmpty()) {
                time = getTimestampAsString(document, "date");
            }
            if (time == null || time.isEmpty()) {
                time = getTimestampAsString(document, "created_at");
            }
            if (time == null || time.isEmpty()) {
                time = getTimestampAsString(document, "time");
            }
            
            // Fetch sender
            String sender = getStringField(document, "sender");
            if (sender == null || sender.isEmpty()) {
                sender = getStringField(document, "senderName");
            }
            if (sender == null || sender.isEmpty()) {
                sender = getStringField(document, "from");
            }
            
            // Fetch status
            String status = getStringField(document, "status");
            if (status == null || status.isEmpty()) {
                status = getStringField(document, "readStatus");
            }
            if (status == null || status.isEmpty()) {
                status = getStringField(document, "read");
            }
            
            // Also check isRead boolean field
            if (status == null || status.isEmpty()) {
                try {
                    Boolean isRead = document.getBoolean("isRead");
                    if (isRead != null) {
                        status = isRead ? "Read" : "Unread";
                    }
                } catch (Exception e) {
                    // Ignore
                }
            }
            
            // Set defaults if still null - but don't use documentId as clientName
            // If we have userId, we'll look it up later
            if (clientName == null || clientName.isEmpty()) {
                if (userId != null && !userId.isEmpty()) {
                    // We'll look up the name, use placeholder for now
                    clientName = "Loading...";
                } else {
                    clientName = "Unknown Client";
                }
            }
            if (message == null || message.isEmpty()) {
                message = "No message";
            }
            if (time == null || time.isEmpty()) {
                time = "Unknown time";
            }
            if (status == null || status.isEmpty()) {
                status = "Unread";
            }
            if (sender == null || sender.isEmpty()) {
                sender = "";
            }
            
            chat.setClientName(clientName);
            chat.setMessage(message);
            chat.setTime(time);
            chat.setStatus(status);
            chat.setSender(sender);
            
            // Log for debugging
            android.util.Log.d("ChatSupportActivity", "Parsed chat - ID: " + documentId + 
                ", Client: " + clientName + ", Message: " + (message.length() > 50 ? message.substring(0, 50) + "..." : message) + 
                ", Time: " + time + ", Status: " + status + ", Sender: " + sender);
            
            return chat;
        } catch (Exception e) {
            // Log the error with full stack trace
            android.util.Log.e("ChatSupportActivity", "Error parsing chat document " + (document != null ? document.getId() : "null"), e);
            
            // Try to get at least the document ID
            if (document != null) {
                chat.setDocumentId(document.getId());
                // Try to get any readable fields even if parsing failed
                try {
                    java.util.Map<String, Object> data = document.getData();
                    if (data != null) {
                        android.util.Log.e("ChatSupportActivity", "Available fields in document: " + data.keySet());
                    }
                } catch (Exception ex) {
                    // Ignore
                }
            }
            chat.setClientName("Error parsing");
            chat.setMessage("Error");
            chat.setTime("Unknown");
            chat.setStatus("Error");
            return chat;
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
    
    // Helper method to get timestamp field as formatted string
    private String getTimestampAsString(QueryDocumentSnapshot document, String fieldName) {
        try {
            com.google.firebase.Timestamp timestamp = document.getTimestamp(fieldName);
            if (timestamp != null) {
                return new java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.getDefault())
                        .format(timestamp.toDate());
            }
        } catch (Exception e) {
            // Ignore
        }
        return null;
    }
    
    // Fetch user names for chats that don't have client names
    private void fetchUserNamesForChats() {
        // Collect all unique userIds that need lookup
        java.util.Set<String> userIdsToLookup = new java.util.HashSet<>();
        for (ChatMessage chat : chats) {
            if ((chat.getClientName() == null || chat.getClientName().isEmpty() || 
                 chat.getClientName().equals("Unknown Client") || chat.getClientName().equals("Error parsing") ||
                 chat.getClientName().equals("Loading...")) 
                && chat.getUserId() != null && !chat.getUserId().isEmpty()) {
                userIdsToLookup.add(chat.getUserId());
                android.util.Log.d("ChatSupportActivity", "Need to lookup name for userId: " + chat.getUserId());
            }
        }
        
        if (userIdsToLookup.isEmpty()) {
            android.util.Log.d("ChatSupportActivity", "No userIds to lookup - all chats have names or no userIds found");
            return; // All chats already have client names
        }
        
        android.util.Log.d("ChatSupportActivity", "Looking up " + userIdsToLookup.size() + " user(s)");
        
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
                                android.util.Log.d("ChatSupportActivity", "Found name in users: " + userId + " -> " + name);
                            }
                        }
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updateChatNames(userIdToNameMap);
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updateChatNames(userIdToNameMap);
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
                                android.util.Log.d("ChatSupportActivity", "Found name in active_users: " + userId + " -> " + name);
                            }
                        }
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updateChatNames(userIdToNameMap);
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updateChatNames(userIdToNameMap);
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
                                android.util.Log.d("ChatSupportActivity", "Found name in expired_users: " + userId + " -> " + name);
                            }
                        }
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updateChatNames(userIdToNameMap);
                        }
                    })
                    .addOnFailureListener(e -> {
                        completedLookups[0]++;
                        if (completedLookups[0] >= totalLookups) {
                            updateChatNames(userIdToNameMap);
                        }
                    });
        }
    }
    
    private void updateChatNames(java.util.Map<String, String> userIdToNameMap) {
        boolean updated = false;
        android.util.Log.d("ChatSupportActivity", "Updating chat names. Map size: " + userIdToNameMap.size());
        
        for (ChatMessage chat : chats) {
            if (chat.getUserId() != null && !chat.getUserId().isEmpty()) {
                String userName = userIdToNameMap.get(chat.getUserId());
                if (userName != null && !userName.isEmpty()) {
                    if (chat.getClientName() == null || chat.getClientName().isEmpty() || 
                        chat.getClientName().equals("Unknown Client") || chat.getClientName().equals("Error parsing") ||
                        chat.getClientName().equals("Loading...")) {
                        chat.setClientName(userName);
                        updated = true;
                        android.util.Log.d("ChatSupportActivity", "Updated chat " + chat.getDocumentId() + " with name: " + userName);
                    }
                } else {
                    android.util.Log.d("ChatSupportActivity", "No name found for userId: " + chat.getUserId());
                }
            } else {
                android.util.Log.d("ChatSupportActivity", "Chat " + chat.getDocumentId() + " has no userId");
            }
        }
        
        if (updated) {
            runOnUiThread(() -> {
                updateChatCounts();
                updateUI();
            });
        } else {
            android.util.Log.d("ChatSupportActivity", "No chat names were updated");
        }
    }
    
    // Update total chats and unread counts
    private void updateChatCounts() {
        runOnUiThread(() -> {
            try {
                int totalChats = chats != null ? chats.size() : 0;
                int unreadChats = 0;
                
                // Count unread chats
                if (chats != null) {
                    for (ChatMessage chat : chats) {
                        String status = chat.getStatus();
                        // Consider unread if:
                        // - status is null or empty (default to unread)
                        // - status is "Unread" (case-insensitive)
                        boolean isUnread = false;
                        if (status == null || status.isEmpty()) {
                            isUnread = true; // Default to unread if status is missing
                        } else {
                            String statusLower = status.toLowerCase();
                            // Explicitly unread
                            if (statusLower.equals("unread")) {
                                isUnread = true;
                            }
                        }
                        
                        if (isUnread) {
                            unreadChats++;
                        }
                    }
                }
                
                // Update UI
                if (totalChatsCount != null) {
                    totalChatsCount.setText(String.valueOf(totalChats));
                }
                if (unreadChatsCount != null) {
                    unreadChatsCount.setText(String.valueOf(unreadChats));
                }
                
                android.util.Log.d("ChatSupportActivity", "Updated counts - Total: " + totalChats + ", Unread: " + unreadChats);
            } catch (Exception e) {
                android.util.Log.e("ChatSupportActivity", "Error updating chat counts: " + e.getMessage());
            }
        });
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh chat messages when activity resumes (e.g., after sending a reply)
        loadChatMessages();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up resources if needed
    }
    
    private void updateUI() {
        runOnUiThread(() -> {
            try {
                if (progressBar != null) {
                    progressBar.setVisibility(android.view.View.GONE);
                }
                if (chatAdapter != null) {
                    // Update the adapter with the new chats list
                    chatAdapter.updateChats(chats);
                } else if (chatRecyclerView != null) {
                    // Create adapter if it doesn't exist
                    chatAdapter = new ChatAdapter(chats);
                    // Set callback to refresh chat list after sending reply
                    chatAdapter.setOnReplySentCallback(() -> {
                        loadChatMessages();
                    });
                    chatRecyclerView.setAdapter(chatAdapter);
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

