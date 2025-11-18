package com.example.wifi_admin;

public class Client {
    private String name;
    private String email;
    private String phone;
    private String status;
    private String plan;
    private String userId;
    private String documentId;

    public Client() {
        // Default constructor for Firestore
    }

    public Client(String name, String email, String phone, String status, String plan) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.plan = plan;
    }

    public Client(String name, String email, String phone, String status, String plan, String userId, String documentId) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.plan = plan;
        this.userId = userId;
        this.documentId = documentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPlan() {
        return plan;
    }

    public void setPlan(String plan) {
        this.plan = plan;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }
}




