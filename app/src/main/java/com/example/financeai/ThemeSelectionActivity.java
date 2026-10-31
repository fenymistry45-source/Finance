package com.example.financeai;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ThemeSelectionActivity extends AppCompatActivity {

    private ImageView btnBack;

    private LinearLayout layoutThemeGoldenBlack;
    private LinearLayout layoutThemeWhite;
    private LinearLayout layoutThemePureBlack;
    private LinearLayout layoutThemePurplePeach;

    private TextView tvThemeGoldenBlackCheck;
    private TextView tvThemeWhiteCheck;
    private TextView tvThemePureBlackCheck;
    private TextView tvThemePurplePeachCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_theme_selection);

        btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        layoutThemeGoldenBlack = findViewById(R.id.layoutThemeGoldenBlack);
        layoutThemeWhite = findViewById(R.id.layoutThemeWhite);
        layoutThemePureBlack = findViewById(R.id.layoutThemePureBlack);
        layoutThemePurplePeach = findViewById(R.id.layoutThemePurplePeach);

        tvThemeGoldenBlackCheck = findViewById(R.id.tvThemeGoldenBlackCheck);
        tvThemeWhiteCheck = findViewById(R.id.tvThemeWhiteCheck);
        tvThemePureBlackCheck = findViewById(R.id.tvThemePureBlackCheck);
        tvThemePurplePeachCheck = findViewById(R.id.tvThemePurplePeachCheck);

        layoutThemeGoldenBlack.setOnClickListener(v -> selectTheme(ThemeManager.THEME_GOLDEN_BLACK));
        layoutThemeWhite.setOnClickListener(v -> selectTheme(ThemeManager.THEME_WHITE));
        layoutThemePureBlack.setOnClickListener(v -> selectTheme(ThemeManager.THEME_PURE_BLACK));
        layoutThemePurplePeach.setOnClickListener(v -> selectTheme(ThemeManager.THEME_PURPLE_PEACH));

        updateThemeSelectionUI();
    }

    private void selectTheme(int themeId) {
        if (ThemeManager.getSavedTheme(this) == themeId) {
            return;
        }
        ThemeManager.setSavedTheme(this, themeId);
        Toast.makeText(this, "Theme updated", Toast.LENGTH_SHORT).show();
        recreate();
    }

    private void updateThemeSelectionUI() {
        int currentTheme = ThemeManager.getSavedTheme(this);

        tvThemeGoldenBlackCheck.setVisibility(currentTheme == ThemeManager.THEME_GOLDEN_BLACK ? View.VISIBLE : View.GONE);
        tvThemeWhiteCheck.setVisibility(currentTheme == ThemeManager.THEME_WHITE ? View.VISIBLE : View.GONE);
        tvThemePureBlackCheck.setVisibility(currentTheme == ThemeManager.THEME_PURE_BLACK ? View.VISIBLE : View.GONE);
        tvThemePurplePeachCheck.setVisibility(currentTheme == ThemeManager.THEME_PURPLE_PEACH ? View.VISIBLE : View.GONE);
    }
}
