package com.example.financeai;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ImageView;
import android.widget.Toast;
import com.google.firebase.auth.AuthCredential;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangePasswordActivity extends AppCompatActivity {

    private ImageView btnBack;

    private TextInputEditText edtCurrentPassword;
    private TextInputEditText edtNewPassword;
    private TextInputEditText edtConfirmPassword;

    private TextInputLayout currentPasswordLayout;
    private TextInputLayout newPasswordLayout;
    private TextInputLayout confirmPasswordLayout;

    private MaterialButton btnChangePassword;

    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        // Firebase
        firebaseAuth = FirebaseAuth.getInstance();

        // Find Views
        btnBack = findViewById(R.id.btnBack);

        edtCurrentPassword = findViewById(R.id.edtCurrentPassword);
        edtNewPassword = findViewById(R.id.edtNewPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);

        currentPasswordLayout = findViewById(R.id.currentPasswordLayout);
        newPasswordLayout = findViewById(R.id.newPasswordLayout);
        confirmPasswordLayout = findViewById(R.id.confirmPasswordLayout);

        btnChangePassword = findViewById(R.id.btnChangePassword);

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Change Password
        btnChangePassword.setOnClickListener(v -> changePassword());
    }

    private void changePassword() {

        // Clear previous errors
        currentPasswordLayout.setError(null);
        newPasswordLayout.setError(null);
        confirmPasswordLayout.setError(null);

        String currentPassword =
                edtCurrentPassword.getText() != null
                        ? edtCurrentPassword.getText().toString().trim()
                        : "";

        String newPassword =
                edtNewPassword.getText() != null
                        ? edtNewPassword.getText().toString().trim()
                        : "";

        String confirmPassword =
                edtConfirmPassword.getText() != null
                        ? edtConfirmPassword.getText().toString().trim()
                        : "";

        // ================= VALIDATION =================

        if (TextUtils.isEmpty(currentPassword)) {
            currentPasswordLayout.setError("Enter your current password");
            edtCurrentPassword.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(newPassword)) {
            newPasswordLayout.setError("Enter a new password");
            edtNewPassword.requestFocus();
            return;
        }

        if (newPassword.length() < 6) {
            newPasswordLayout.setError("Password must be at least 6 characters");
            edtNewPassword.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordLayout.setError("Confirm your new password");
            edtConfirmPassword.requestFocus();
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            confirmPasswordLayout.setError("Passwords do not match");
            edtConfirmPassword.requestFocus();
            return;
        }

        if (currentPassword.equals(newPassword)) {
            newPasswordLayout.setError(
                    "New password must be different from current password"
            );
            edtNewPassword.requestFocus();
            return;
        }

        // ================= CURRENT USER =================

        FirebaseUser user = firebaseAuth.getCurrentUser();

        if (user == null) {
            Toast.makeText(
                    this,
                    "Please login again",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        // Firebase Email Authentication
        if (user.getEmail() == null) {
            Toast.makeText(
                    this,
                    "Unable to verify your account",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        // Disable button while processing
        btnChangePassword.setEnabled(false);
        btnChangePassword.setText("Updating...");

        // ================= RE-AUTHENTICATE =================

        AuthCredential credential =
                EmailAuthProvider.getCredential(
                        user.getEmail(),
                        currentPassword
                );

        user.reauthenticate(credential)
                .addOnCompleteListener(reauthTask -> {

                    if (reauthTask.isSuccessful()) {

                        // ================= UPDATE PASSWORD =================

                        user.updatePassword(newPassword)
                                .addOnCompleteListener(updateTask -> {

                                    btnChangePassword.setEnabled(true);
                                    btnChangePassword.setText("Change Password");

                                    if (updateTask.isSuccessful()) {

                                        Toast.makeText(
                                                ChangePasswordActivity.this,
                                                "Password changed successfully",
                                                Toast.LENGTH_LONG
                                        ).show();

                                        // Clear fields
                                        edtCurrentPassword.setText("");
                                        edtNewPassword.setText("");
                                        edtConfirmPassword.setText("");

                                        // Go back to Security page
                                        finish();

                                    } else {

                                        String errorMessage =
                                                updateTask.getException() != null
                                                        ? updateTask.getException().getMessage()
                                                        : "Unable to change password";

                                        Toast.makeText(
                                                ChangePasswordActivity.this,
                                                errorMessage,
                                                Toast.LENGTH_LONG
                                        ).show();
                                    }
                                });

                    } else {

                        btnChangePassword.setEnabled(true);
                        btnChangePassword.setText("Change Password");

                        currentPasswordLayout.setError(
                                "Current password is incorrect"
                        );

                        edtCurrentPassword.requestFocus();
                    }
                });
    }
}