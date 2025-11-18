package com.example.wifi_admin;

public class ChatMessage {
    private String clientName;
    private String message;
    private String time;
    private String status;
    private String documentId;
    private String sender;
    private String userId;

    public ChatMessage() {
        // Default constructor for Firestore
    }

    public ChatMessage(String clientName, String message, String time, String status) {
        this.clientName = clientName;
        this.message = message;
        this.time = time;
        this.status = status;
    }

    public ChatMessage(String clientName, String message, String time, String status, String documentId) {
        this.clientName = clientName;
        this.message = message;
        this.time = time;
        this.status = status;
        this.documentId = documentId;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}




