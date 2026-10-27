package com.example.financeai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private EditText etName;
    private EditText etEmail;

    private TextView tvEditInitial;

    private Button btnSaveProfile;
    private ImageView btnBack;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        currentUser = mAuth.getCurrentUser();

        // Find Views
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);

        tvEditInitial = findViewById(R.id.tvEditInitial);

        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnBack = findViewById(R.id.btnBack);

        // Check user
        if (currentUser == null) {
            goToLogin();
            return;
        }

        // Load existing profile
        loadProfile();

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Save profile
        btnSaveProfile.setOnClickListener(v -> saveProfile());
    }

    // ==========================================
    // LOAD PROFILE
    // ==========================================

    private void loadProfile() {

        String email = currentUser.getEmail();

        if (email != null) {
            etEmail.setText(email);
        }

        String uid = currentUser.getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        String name =
                                documentSnapshot.getString("name");

                        if (name == null || name.trim().isEmpty()) {

                            name = documentSnapshot.getString("fullName");
                        }

                        if (name != null && !name.trim().isEmpty()) {

                            name = name.trim();

                            etName.setText(name);

                            tvEditInitial.setText(
                                    name.substring(0, 1).toUpperCase()
                            );
                        }
                    }

                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            EditProfileActivity.this,
                            "Unable to load profile",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    // ==========================================
    // SAVE PROFILE
    // ==========================================

    private void saveProfile() {

        String name = etName.getText().toString().trim();

        // Validation
        if (name.isEmpty()) {

            etName.setError("Please enter your name");
            etName.requestFocus();

            return;
        }

        if (name.length() < 2) {

            etName.setError("Name must contain at least 2 characters");
            etName.requestFocus();

            return;
        }

        String uid = currentUser.getUid();

        // Disable button while saving
        btnSaveProfile.setEnabled(false);
        btnSaveProfile.setText("Saving...");

        // Data to update
        Map<String, Object> profileData = new HashMap<>();

        profileData.put("name", name);

        // Update Firestore
        db.collection("users")
                .document(uid)
                .set(profileData,
                        com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            EditProfileActivity.this,
                            "Profile updated successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                    // Return to Profile screen
                    Intent intent = new Intent(
                            EditProfileActivity.this,
                            ProfileActivity.class
                    );

                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

                    startActivity(intent);

                    finish();

                })
                .addOnFailureListener(e -> {

                    btnSaveProfile.setEnabled(true);
                    btnSaveProfile.setText("Save Changes");

                    Toast.makeText(
                            EditProfileActivity.this,
                            "Failed to update profile",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    // ==========================================
    // GO TO LOGIN
    // ==========================================

    private void goToLogin() {

        Intent intent = new Intent(
                EditProfileActivity.this,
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
