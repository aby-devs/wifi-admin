package com.example.wifi_admin;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class WifiAdminApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Force light mode regardless of system setting
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}









