package com.example.wifi_admin;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SignupActivity extends AppCompatActivity {

    private TextInputEditText nameEditText;
    private TextInputEditText phoneEditText;
    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private MaterialButton signUpButton;
    private TextView signInLink;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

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
                window.setStatusBarColor(getResources().getColor(R.color.white, getTheme()));
            } catch (Exception e) {
                // Fallback if color not found
            }
        }
        
        setContentView(R.layout.activity_signup);

        // Initialize Firebase Auth and Firestore
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        nameEditText = findViewById(R.id.nameEditText);
        phoneEditText = findViewById(R.id.phoneEditText);
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        signUpButton = findViewById(R.id.signUpButton);
        signInLink = findViewById(R.id.signInLink);
        progressBar = findViewById(R.id.progressBar);

        if (signUpButton == null || nameEditText == null || phoneEditText == null || 
            emailEditText == null || passwordEditText == null || signInLink == null) {
            return; // Prevent crash if views not found
        }

        signUpButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = nameEditText.getText().toString().trim();
                String phone = phoneEditText.getText().toString().trim();
                String email = emailEditText.getText().toString().trim();
                String password = passwordEditText.getText().toString().trim();

                if (name.isEmpty() || phone.isEmpty() || email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(SignupActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                } else if (password.length() < 6) {
                    Toast.makeText(SignupActivity.this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                } else {
                    registerUser(name, phone, email, password);
                }
            }
        });

        signInLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
    
    private void registerUser(String name, String phone, String email, String password) {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        signUpButton.setEnabled(false);
        
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Sign up success, create user profile in Firestore
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            // Save admin data to Firestore under "admin" collection
                            // This keeps admins separate from regular users
                            Map<String, Object> adminData = new HashMap<>();
                            adminData.put("name", name);
                            adminData.put("phone", phone);
                            adminData.put("email", email);
                            adminData.put("userId", user.getUid());
                            adminData.put("status", "Active");
                            adminData.put("role", "admin");
                            adminData.put("createdAt", com.google.firebase.Timestamp.now());
                            
                            // Save to admin collection (separate from users)
                            db.collection("admin").document(user.getUid())
                                    .set(adminData)
                                    .addOnSuccessListener(aVoid -> {
                                        if (progressBar != null) {
                                            progressBar.setVisibility(View.GONE);
                                        }
                                        signUpButton.setEnabled(true);
                                        
                                        Toast.makeText(SignupActivity.this, "Admin registration successful!", Toast.LENGTH_SHORT).show();
                                        
                                        // Navigate to MainActivity
                                        Intent intent = new Intent(SignupActivity.this, MainActivity.class);
                                        startActivity(intent);
                                        finish();
                                    })
                                    .addOnFailureListener(e -> {
                                        if (progressBar != null) {
                                            progressBar.setVisibility(View.GONE);
                                        }
                                        signUpButton.setEnabled(true);
                                        Toast.makeText(SignupActivity.this, "Registration successful, but failed to save admin data: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                        
                                        // Still navigate to MainActivity
                                        Intent intent = new Intent(SignupActivity.this, MainActivity.class);
                                        startActivity(intent);
                                        finish();
                                    });
                        }
                    } else {
                        // Sign up failed
                        if (progressBar != null) {
                            progressBar.setVisibility(View.GONE);
                        }
                        signUpButton.setEnabled(true);
                        
                        String errorMessage = "Registration failed";
                        if (task.getException() != null) {
                            errorMessage = task.getException().getMessage();
                        }
                        Toast.makeText(SignupActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }
}

