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

import java.util.ArrayList;
import java.util.List;

public class PlanManagementActivity extends AppCompatActivity {

    private RecyclerView plansRecyclerView;
    private PlanAdapter planAdapter;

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
        
        setContentView(R.layout.activity_plan_management);
        
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Plan Management");
            }
        }
        
        // Setup RecyclerView
        plansRecyclerView = findViewById(R.id.plansRecyclerView);
        if (plansRecyclerView != null) {
            plansRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            
            // Sample plan data
            List<Plan> plans = new ArrayList<>();
            plans.add(new Plan("Basic Plan", "Ksh 1,500", "5 Mbps", "1 device", "30 days"));
            plans.add(new Plan("Standard Plan", "Ksh 2,000", "10 Mbps", "3 devices", "30 days"));
            plans.add(new Plan("Premium Plan", "Ksh 2,500", "25 Mbps", "5 devices", "30 days"));
            plans.add(new Plan("Ultimate Plan", "Ksh 3,000", "50 Mbps", "Unlimited", "30 days"));
            
            planAdapter = new PlanAdapter(plans);
            plansRecyclerView.setAdapter(planAdapter);
        }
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

