package com.example.wifi_admin;

public class Plan {
    private String name;
    private String price;
    private String speed;
    private String devices;
    private String validity;

    public Plan(String name, String price, String speed, String devices, String validity) {
        this.name = name;
        this.price = price;
        this.speed = speed;
        this.devices = devices;
        this.validity = validity;
    }

    public String getName() {
        return name;
    }

    public String getPrice() {
        return price;
    }

    public String getSpeed() {
        return speed;
    }

    public String getDevices() {
        return devices;
    }

    public String getValidity() {
        return validity;
    }
}









