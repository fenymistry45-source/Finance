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
import android.content.Intent;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends BaseActivity {

    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfileInitial,about;

    TextView security;
    private ImageView ivEditProfile;
    private LinearLayout layoutEditProfile;

    private Button btnLogout;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Find Views
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvProfileInitial = findViewById(R.id.tvProfileInitial);

        about=findViewById(R.id.about);
        security=findViewById(R.id.security);



        ivEditProfile = findViewById(R.id.ivEditProfile);
        layoutEditProfile = findViewById(R.id.layoutEditProfile);

        btnLogout = findViewById(R.id.btnLogout);

        setupBottomNavigation(R.id.nav_profile);


        // Notifications
        LinearLayout layoutNotifications = findViewById(R.id.layoutNotifications);

        layoutNotifications.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ProfileActivity.this,
                    NotificationActivity.class
            );
            startActivity(intent);
        });

        security.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                Intent intent = new Intent(
                        ProfileActivity.this,
                        SecurityActivity.class
                );

                startActivity(intent);
            }
        });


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

        //about
        about.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, AboutFinanceActivity.class);
            startActivity(intent);
        });

        // Logout
        btnLogout.setOnClickListener(v -> logoutUser());
    }

    // ==========================================
    // LOAD USER PROFILE
    // ==========================================

    private void loadUserProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {

            goToLogin();

            return;
        }

        // Email from Firebase Authentication
        String email = currentUser.getEmail();

        if (email != null && !email.isEmpty()) {
            tvProfileEmail.setText(email);
        }

        // Default name
        tvProfileName.setText("User");

        // Default initial
        tvProfileInitial.setText("U");

        // Firestore user document
        String uid = currentUser.getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        // Try to get name
                        String name = documentSnapshot.getString("name");

                        // Some projects may use fullName
                        if (name == null || name.trim().isEmpty()) {
                            name = documentSnapshot.getString("fullName");
                        }

                        if (name != null && !name.trim().isEmpty()) {

                            name = name.trim();

                            tvProfileName.setText(name);

                            // First letter
                            String firstLetter =
                                    name.substring(0, 1).toUpperCase();

                            tvProfileInitial.setText(firstLetter);
                        }
                    }

                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            ProfileActivity.this,
                            "Unable to load profile",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    // ==========================================
    // LOGOUT
    // ==========================================

    private void logoutUser() {

        mAuth.signOut();

        Toast.makeText(
                ProfileActivity.this,
                "Logged out successfully",
                Toast.LENGTH_SHORT
        ).show();

        goToLogin();
    }

    // ==========================================
    // GO TO LOGIN
    // ==========================================

    private void goToLogin() {

        Intent intent = new Intent(
                ProfileActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }
}