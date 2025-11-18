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

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private MaterialButton loginButton;
    private TextView signUpLink;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;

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
        
        setContentView(R.layout.activity_login);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();
        
        // Check if user is already logged in
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            // User is already logged in, navigate to MainActivity
            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        signUpLink = findViewById(R.id.signUpLink);
        progressBar = findViewById(R.id.progressBar);

        if (loginButton == null || emailEditText == null || passwordEditText == null || signUpLink == null) {
            return; // Prevent crash if views not found
        }

        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailEditText.getText().toString().trim();
                String password = passwordEditText.getText().toString().trim();

                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Please enter email and password", Toast.LENGTH_SHORT).show();
                } else {
                    // Explicitly reject any hardcoded admin credentials
                    // All users must register and login through Firebase Authentication
                    if (isHardcodedCredentials(email, password)) {
                        Toast.makeText(LoginActivity.this, "Invalid credentials. Please sign up first.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    loginUser(email, password);
                }
            }
        });

        signUpLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, SignupActivity.class);
                startActivity(intent);
            }
        });
    }
    
    /**
     * Check if the provided credentials match any hardcoded admin credentials.
     * This ensures that no hardcoded credentials can bypass Firebase Authentication.
     * All users must register through the signup process.
     */
    private boolean isHardcodedCredentials(String email, String password) {
        // List of common hardcoded credentials to reject
        String[] blockedEmails = {"admin", "admin@", "admin@admin", "admin@admin.com"};
        String[] blockedPasswords = {"admin", "admin123", "123456", "password"};
        
        String emailLower = email.toLowerCase();
        String passwordLower = password.toLowerCase();
        
        // Check if email matches any blocked email pattern
        for (String blockedEmail : blockedEmails) {
            if (emailLower.contains(blockedEmail.toLowerCase())) {
                // Check if password also matches blocked password
                for (String blockedPassword : blockedPasswords) {
                    if (passwordLower.equals(blockedPassword.toLowerCase())) {
                        return true;
                    }
                }
            }
        }
        
        // Also check direct matches
        if ((emailLower.equals("admin") || emailLower.equals("admin@admin.com")) && 
            (passwordLower.equals("admin") || passwordLower.equals("admin123"))) {
            return true;
        }
        
        return false;
    }
    
    private void loginUser(String email, String password) {
        // Double-check: Ensure no hardcoded credentials can bypass
        if (isHardcodedCredentials(email, password)) {
            Toast.makeText(LoginActivity.this, "Invalid credentials. Please sign up to create an account.", Toast.LENGTH_LONG).show();
            return;
        }
        
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        loginButton.setEnabled(false);
        
        // Only Firebase Authentication is allowed - no hardcoded credentials
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (progressBar != null) {
                        progressBar.setVisibility(View.GONE);
                    }
                    loginButton.setEnabled(true);
                    
                    if (task.isSuccessful()) {
                        // Verify the user exists in Firebase Auth (not a hardcoded bypass)
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null && user.getEmail() != null) {
                            Toast.makeText(LoginActivity.this, "Login successful!", Toast.LENGTH_SHORT).show();
                            
                            // Navigate to MainActivity
                            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                            startActivity(intent);
                            finish();
                        } else {
                            // User object is null - sign out and show error
                            mAuth.signOut();
                            Toast.makeText(LoginActivity.this, "Authentication failed. Please try again.", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        // Sign in failed - user must register first
                        String errorMessage = "Login failed. Please check your credentials or sign up if you don't have an account.";
                        if (task.getException() != null) {
                            String exceptionMessage = task.getException().getMessage();
                            if (exceptionMessage != null && exceptionMessage.contains("no user record")) {
                                errorMessage = "No account found with this email. Please sign up first.";
                            } else if (exceptionMessage != null && exceptionMessage.contains("password")) {
                                errorMessage = "Incorrect password. Please try again or sign up if you don't have an account.";
                            } else {
                                errorMessage = exceptionMessage;
                            }
                        }
                        Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }
}

