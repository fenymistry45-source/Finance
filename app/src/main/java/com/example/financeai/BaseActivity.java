package com.example.financeai;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class BaseActivity extends AppCompatActivity {

    protected BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        getWindow().setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );

        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
    }

    @Override
    public void setContentView(int layoutResID) {
        View baseLayout = getLayoutInflater()
                .inflate(R.layout.activity_base, null);

        FrameLayout contentFrame =
                baseLayout.findViewById(R.id.content_frame);

        getLayoutInflater().inflate(
                layoutResID,
                contentFrame,
                true
        );

        super.setContentView(baseLayout);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (bottomNavigation != null) {
            if (this instanceof DashboardActivity) {
                bottomNavigation.setSelectedItemId(R.id.nav_home);
            } else if (this instanceof ReportsActivity) {
                bottomNavigation.setSelectedItemId(R.id.nav_reports);
            } else if (this instanceof AddTransactionActivity) {
                bottomNavigation.setSelectedItemId(R.id.nav_add);
            } else if (this instanceof AIAssistantActivity) {
                bottomNavigation.setSelectedItemId(R.id.nav_ai);
            } else if (this instanceof ProfileActivity) {
                bottomNavigation.setSelectedItemId(R.id.nav_profile);
            }
        }
    }

    protected void setupBottomNavigation(int selectedItemId) {
        bottomNavigation = findViewById(R.id.bottomNavigation);

        if (bottomNavigation != null) {
            ColorStateList colorStateList = ThemeManager.getNavColorStateList(this);
            bottomNavigation.setItemIconTintList(colorStateList);
            bottomNavigation.setItemTextColor(colorStateList);
            bottomNavigation.setBackgroundColor(ThemeManager.getCardBackgroundColor(this));

            bottomNavigation.setOnItemSelectedListener(item -> {
                int id = item.getItemId();

                if (id == selectedItemId) {
                    return true;
                }

                Intent intent = null;

                if (id == R.id.nav_home) {
                    intent = new Intent(this, DashboardActivity.class);
                } else if (id == R.id.nav_reports) {
                    intent = new Intent(this, ReportsActivity.class);
                } else if (id == R.id.nav_add) {
                    intent = new Intent(this, AddTransactionActivity.class);
                } else if (id == R.id.nav_ai) {
                    intent = new Intent(this, AIAssistantActivity.class);
                } else if (id == R.id.nav_profile) {
                    intent = new Intent(this, ProfileActivity.class);
                }

                if (intent != null) {
                    startActivity(intent);
                    overridePendingTransition(0, 0);
                    return true;
                }

                return false;
            });

            bottomNavigation.setSelectedItemId(selectedItemId);
        }
    }

    protected void setupKeyboardNavigation() {
        if (bottomNavigation == null) {
            bottomNavigation = findViewById(R.id.bottomNavigation);
        }

        if (bottomNavigation == null) {
            return;
        }

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                getWindow().getDecorView(),
                (v, insets) -> {
                    boolean keyboardVisible =
                            insets.isVisible(
                                    androidx.core.view.WindowInsetsCompat.Type.ime()
                            );

                    if (keyboardVisible) {
                        bottomNavigation.setVisibility(View.GONE);
                    } else {
                        bottomNavigation.setVisibility(View.VISIBLE);
                    }

                    return insets;
                }
        );
    }
}
