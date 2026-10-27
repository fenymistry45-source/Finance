package com.example.financeai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

public class SecurityActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_security);

        TextView changepass;
        TextView forpass;

        changepass = findViewById(R.id.changepass);
        forpass = findViewById(R.id.forpass);

        // Change Password Page
        changepass.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                Intent intent = new Intent(
                        SecurityActivity.this,
                        ChangePasswordActivity.class
                );

                startActivity(intent);
            }
        });

        // Forgot Password Page
        forpass.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                Intent intent = new Intent(
                        SecurityActivity.this,
                        ForgotPasswordActivity.class
                );

                startActivity(intent);
            }
        });
    }
}