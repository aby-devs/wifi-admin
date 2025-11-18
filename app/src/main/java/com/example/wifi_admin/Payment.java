package com.example.wifi_admin;

public class Payment {
    private String clientName;
    private String amount;
    private String date;
    private String status;
    private String documentId;
    private String userId;

    public Payment() {
        // Default constructor for Firestore
    }

    public Payment(String clientName, String amount, String date, String status) {
        this.clientName = clientName;
        this.amount = amount;
        this.date = date;
        this.status = status;
    }

    public Payment(String clientName, String amount, String date, String status, String documentId) {
        this.clientName = clientName;
        this.amount = amount;
        this.date = date;
        this.status = status;
        this.documentId = documentId;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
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

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}




