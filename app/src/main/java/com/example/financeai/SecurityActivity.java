package com.example.financeai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

public class SecurityActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_security);

        TextView changepass = findViewById(R.id.changepass);
        TextView forpass = findViewById(R.id.forpass);

        changepass.setOnClickListener(v -> {
            Intent intent = new Intent(SecurityActivity.this, ChangePasswordActivity.class);
            startActivity(intent);
        });

        forpass.setOnClickListener(v -> {
            Intent intent = new Intent(SecurityActivity.this, ForgotPasswordActivity.class);
            startActivity(intent);
        });

        ImageView btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }
}
