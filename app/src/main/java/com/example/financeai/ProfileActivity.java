package com.example.financeai;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends BaseActivity {

    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfileInitial, about;

    private TextView security;
    private ImageView ivEditProfile;
    private LinearLayout layoutEditProfile;
    private LinearLayout layoutAppTheme;

    private Button btnLogout;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private int currentThemeId;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        currentThemeId = ThemeManager.getSavedTheme(this);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Find Views
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvProfileInitial = findViewById(R.id.tvProfileInitial);
        if (tvProfileInitial != null) {
            tvProfileInitial.setTextColor(ThemeManager.getButtonTextColor(this));
        }

        about = findViewById(R.id.about);
        security = findViewById(R.id.security);

        ivEditProfile = findViewById(R.id.ivEditProfile);
        layoutEditProfile = findViewById(R.id.layoutEditProfile);
        layoutAppTheme = findViewById(R.id.layoutAppTheme);

        btnLogout = findViewById(R.id.btnLogout);

        setupBottomNavigation(R.id.nav_profile);

        // App Theme click
        if (layoutAppTheme != null) {
            layoutAppTheme.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, ThemeSelectionActivity.class);
                startActivity(intent);
            });
        }

        // Notifications
        LinearLayout layoutNotifications = findViewById(R.id.layoutNotifications);
        if (layoutNotifications != null) {
            layoutNotifications.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, NotificationActivity.class);
                startActivity(intent);
            });
        }

        if (security != null) {
            security.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, SecurityActivity.class);
                startActivity(intent);
            });
        }

        View layoutSecurity = findViewById(R.id.layoutSecurity);
        if (layoutSecurity != null) {
            layoutSecurity.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, SecurityActivity.class);
                startActivity(intent);
            });
        }

        View layoutAbout = findViewById(R.id.layoutAbout);
        if (layoutAbout != null) {
            layoutAbout.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, AboutFinanceActivity.class);
                startActivity(intent);
            });
        }

        // Load current user
        loadUserProfile();

        // Edit Profile
        ivEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            startActivity(intent);
        });

        layoutEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            startActivity(intent);
        });

        // about
        if (about != null) {
            about.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, AboutFinanceActivity.class);
                startActivity(intent);
            });
        }

        // Logout
        btnLogout.setOnClickListener(v -> logoutUser());
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (currentThemeId != ThemeManager.getSavedTheme(this)) {
            currentThemeId = ThemeManager.getSavedTheme(this);
            recreate();
        }
    }

    private void loadUserProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            goToLogin();
            return;
        }

        String email = currentUser.getEmail();

        if (email != null && !email.isEmpty()) {
            tvProfileEmail.setText(email);
        }

        tvProfileName.setText("User");
        tvProfileInitial.setText("U");

        String uid = currentUser.getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");

                        if (name == null || name.trim().isEmpty()) {
                            name = documentSnapshot.getString("fullName");
                        }

                        if (name != null && !name.trim().isEmpty()) {
                            name = name.trim();
                            tvProfileName.setText(name);
                            String firstLetter = name.substring(0, 1).toUpperCase();
                            tvProfileInitial.setText(firstLetter);
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(
                        ProfileActivity.this,
                        "Unable to load profile",
                        Toast.LENGTH_SHORT
                ).show());
    }

    private void logoutUser() {
        mAuth.signOut();
        Toast.makeText(ProfileActivity.this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
