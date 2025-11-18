package com.example.wifi_admin;

import android.app.Dialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {
    
    private List<ChatMessage> chats;
    private Runnable onReplySentCallback;

    public ChatAdapter(List<ChatMessage> chats) {
        this.chats = chats != null ? chats : new java.util.ArrayList<>();
    }
    
    public void updateChats(List<ChatMessage> newChats) {
        this.chats = newChats != null ? newChats : new java.util.ArrayList<>();
        notifyDataSetChanged();
    }
    
    public void setOnReplySentCallback(Runnable callback) {
        this.onReplySentCallback = callback;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage chat = chats.get(position);
        holder.clientNameTextView.setText(chat.getClientName());
        holder.messageTextView.setText(chat.getMessage());
        holder.timeTextView.setText(chat.getTime());
        
        if ("Unread".equals(chat.getStatus())) {
            holder.unreadBadge.setVisibility(View.VISIBLE);
            holder.cardView.setAlpha(1.0f);
        } else {
            holder.unreadBadge.setVisibility(View.GONE);
            holder.cardView.setAlpha(0.9f);
        }
        
        // Add click listener to show message dialog
        holder.cardView.setOnClickListener(v -> {
            showChatMessageDialog(holder.itemView.getContext(), chat);
        });
    }
    
    private void showChatMessageDialog(android.content.Context context, ChatMessage chat) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_chat_message);
        
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        TextView clientNameView = dialog.findViewById(R.id.dialogChatClientName);
        TextView timeView = dialog.findViewById(R.id.dialogChatTime);
        TextView messageView = dialog.findViewById(R.id.dialogChatMessage);
        Button closeButton = dialog.findViewById(R.id.dialogChatCloseButton);
        Button replyButton = dialog.findViewById(R.id.dialogChatReplyButton);
        
        if (clientNameView != null) {
            clientNameView.setText(chat.getClientName());
        }
        if (timeView != null) {
            timeView.setText(chat.getTime());
        }
        if (messageView != null) {
            messageView.setText(chat.getMessage());
        }
        if (closeButton != null) {
            closeButton.setOnClickListener(v -> dialog.dismiss());
        }
        if (replyButton != null) {
            replyButton.setOnClickListener(v -> {
                dialog.dismiss();
                showReplyDialog(context, chat);
            });
        }
        
        dialog.show();
    }
    
    private void showReplyDialog(android.content.Context context, ChatMessage chat) {
        Dialog replyDialog = new Dialog(context);
        replyDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        replyDialog.setContentView(R.layout.dialog_reply);
        
        Window window = replyDialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        TextView clientNameView = replyDialog.findViewById(R.id.dialogReplyClientName);
        TextInputEditText replyEditText = replyDialog.findViewById(R.id.replyEditText);
        Button cancelButton = replyDialog.findViewById(R.id.dialogReplyCancelButton);
        Button sendButton = replyDialog.findViewById(R.id.dialogReplySendButton);
        
        if (clientNameView != null) {
            clientNameView.setText("Reply to " + chat.getClientName());
        }
        
        if (cancelButton != null) {
            cancelButton.setOnClickListener(v -> replyDialog.dismiss());
        }
        
        if (sendButton != null) {
            sendButton.setOnClickListener(v -> {
                if (replyEditText != null) {
                    String replyText = replyEditText.getText().toString().trim();
                    if (!replyText.isEmpty()) {
                        sendReplyToFirestore(context, chat, replyText, replyDialog);
                    } else {
                        Toast.makeText(context, "Please enter a reply", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }
        
        replyDialog.show();
    }
    
    private void sendReplyToFirestore(android.content.Context context, ChatMessage chat, String replyText, Dialog replyDialog) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // Create reply document
        Map<String, Object> replyData = new HashMap<>();
        replyData.put("message", replyText);
        replyData.put("senderName", "Admin");
        replyData.put("sender", "admin");
        replyData.put("clientName", chat.getClientName());
        replyData.put("originalMessageId", chat.getDocumentId());
        replyData.put("timestamp", Timestamp.now());
        replyData.put("createdAt", Timestamp.now());
        replyData.put("status", "sent");
        replyData.put("isReply", true);
        replyData.put("isRead", false);
        
        // Save reply to chatMessages collection
        db.collection("chatMessages")
                .add(replyData)
                .addOnSuccessListener(documentReference -> {
                    // Also update the original message to mark it as replied
                    if (chat.getDocumentId() != null && !chat.getDocumentId().isEmpty()) {
                        Map<String, Object> updateData = new HashMap<>();
                        updateData.put("status", "Replied");
                        updateData.put("isRead", true);
                        updateData.put("repliedAt", Timestamp.now());
                        updateData.put("replyMessage", replyText);
                        
                        db.collection("chatMessages").document(chat.getDocumentId())
                                .update(updateData)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(context, "Reply sent to " + chat.getClientName(), Toast.LENGTH_SHORT).show();
                                    replyDialog.dismiss();
                                    // Refresh the chat list
                                    if (onReplySentCallback != null) {
                                        onReplySentCallback.run();
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    // Reply was saved but update failed, still show success
                                    Toast.makeText(context, "Reply sent to " + chat.getClientName(), Toast.LENGTH_SHORT).show();
                                    replyDialog.dismiss();
                                    // Refresh the chat list
                                    if (onReplySentCallback != null) {
                                        onReplySentCallback.run();
                                    }
                                });
                    } else {
                        Toast.makeText(context, "Reply sent to " + chat.getClientName(), Toast.LENGTH_SHORT).show();
                        replyDialog.dismiss();
                        // Refresh the chat list
                        if (onReplySentCallback != null) {
                            onReplySentCallback.run();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Error sending reply: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public int getItemCount() {
        return chats != null ? chats.size() : 0;
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        TextView clientNameTextView;
        TextView messageTextView;
        TextView timeTextView;
        View unreadBadge;
        CardView cardView;

        ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.chatCard);
            clientNameTextView = itemView.findViewById(R.id.chatClientName);
            messageTextView = itemView.findViewById(R.id.chatMessage);
            timeTextView = itemView.findViewById(R.id.chatTime);
            unreadBadge = itemView.findViewById(R.id.unreadBadge);
        }
    }
}


