package com.example.wifi_admin;

public class Subscription {
    private String planName;
    private String clientName;
    private String expiryDate;
    private String status;

    public Subscription(String planName, String clientName, String expiryDate, String status) {
        this.planName = planName;
        this.clientName = clientName;
        this.expiryDate = expiryDate;
        this.status = status;
    }

    public String getPlanName() {
        return planName;
    }

    public String getClientName() {
        return clientName;
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    public String getStatus() {
        return status;
    }
}









