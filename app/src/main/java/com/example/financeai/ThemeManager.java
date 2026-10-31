package com.example.financeai;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.Window;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class ThemeManager {

    private static final String PREF_NAME = "finance_ai_theme_prefs";
    private static final String KEY_THEME = "selected_theme";

    public static final int THEME_GOLDEN_BLACK = 0;
    public static final int THEME_WHITE = 1;
    public static final int THEME_PURE_BLACK = 2;
    public static final int THEME_PURPLE_PEACH = 3;

    public static int getSavedTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_THEME, THEME_GOLDEN_BLACK);
    }

    public static void setSavedTheme(Context context, int theme) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_THEME, theme).apply();
    }

    public static int getThemeStyleRes(int theme) {
        switch (theme) {
            case THEME_WHITE:
                return R.style.Theme_FinanceAI_White;
            case THEME_PURE_BLACK:
                return R.style.Theme_FinanceAI_PureBlack;
            case THEME_PURPLE_PEACH:
                return R.style.Theme_FinanceAI_PurplePeach;
            case THEME_GOLDEN_BLACK:
            default:
                return R.style.Theme_FinanceAI_GoldenBlack;
        }
    }

    public static void applyTheme(Activity activity) {
        int theme = getSavedTheme(activity);
        activity.setTheme(getThemeStyleRes(theme));

        Window window = activity.getWindow();
        if (window != null) {
            int statusNavBgColor = getBackgroundColor(activity, theme);
            window.setStatusBarColor(statusNavBgColor);
            window.setNavigationBarColor(statusNavBgColor);

            WindowInsetsControllerCompat controller =
                    WindowCompat.getInsetsController(window, window.getDecorView());
            if (controller != null) {
                boolean isLightStatus = (theme == THEME_WHITE);
                controller.setAppearanceLightStatusBars(isLightStatus);
                controller.setAppearanceLightNavigationBars(isLightStatus);
            }
        }
    }

    public static int getBackgroundColor(Context context) {
        return getBackgroundColor(context, getSavedTheme(context));
    }

    public static int getBackgroundColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#FFFFFF");
            case THEME_PURE_BLACK:
                return Color.parseColor("#000000");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#312C51");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#17191B");
        }
    }

    public static int getCardBackgroundColor(Context context) {
        return getCardBackgroundColor(context, getSavedTheme(context));
    }

    public static int getCardBackgroundColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#F5F5F5");
            case THEME_PURE_BLACK:
                return Color.parseColor("#1C1C1C");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#48426D");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#242629");
        }
    }

    public static int getPrimaryColor(Context context) {
        return getPrimaryColor(context, getSavedTheme(context));
    }

    public static int getPrimaryColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
            case THEME_GOLDEN_BLACK:
                return Color.parseColor("#D9A45B");
            case THEME_PURE_BLACK:
                return Color.parseColor("#FFFFFF");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#F0C38E");
            default:
                return Color.parseColor("#D9A45B");
        }
    }

    public static int getAccentColor(Context context) {
        return getAccentColor(context, getSavedTheme(context));
    }

    public static int getAccentColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
            case THEME_GOLDEN_BLACK:
                return Color.parseColor("#F2C879");
            case THEME_PURE_BLACK:
                return Color.parseColor("#D9A45B");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#F1AA9B");
            default:
                return Color.parseColor("#F2C879");
        }
    }

    public static int getTextPrimaryColor(Context context) {
        return getTextPrimaryColor(context, getSavedTheme(context));
    }

    public static int getTextPrimaryColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#17191B");
            case THEME_PURE_BLACK:
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#FFFFFF");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#F5F2EA");
        }
    }

    public static int getTextSecondaryColor(Context context) {
        return getTextSecondaryColor(context, getSavedTheme(context));
    }

    public static int getTextSecondaryColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#757575");
            case THEME_PURE_BLACK:
                return Color.parseColor("#B0B0B0");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#D0CCDF");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#929292");
        }
    }

    public static int getButtonTextColor(Context context) {
        return getButtonTextColor(context, getSavedTheme(context));
    }

    public static int getButtonTextColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
            case THEME_GOLDEN_BLACK:
                return Color.parseColor("#17191B");
            case THEME_PURE_BLACK:
                return Color.parseColor("#000000");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#312C51");
            default:
                return Color.parseColor("#17191B");
        }
    }

    public static int getIncomeColor(Context context) {
        return getIncomeColor(context, getSavedTheme(context));
    }

    public static int getIncomeColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#B88230");
            case THEME_PURE_BLACK:
                return Color.parseColor("#F2C879");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#F0C38E");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#D9A45B");
        }
    }

    public static int getExpenseColor(Context context) {
        return getExpenseColor(context, getSavedTheme(context));
    }

    public static int getExpenseColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#C62828");
            case THEME_PURE_BLACK:
                return Color.parseColor("#F1AA9B");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#F1AA9B");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#F1AA9B");
        }
    }

    public static int getIncomeBgColor(Context context) {
        return getIncomeBgColor(context, getSavedTheme(context));
    }

    public static int getIncomeBgColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#20B88230");
            case THEME_PURE_BLACK:
                return Color.parseColor("#33F2C879");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#2AF0C38E");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#2AD9A45B");
        }
    }

    public static int getExpenseBgColor(Context context) {
        return getExpenseBgColor(context, getSavedTheme(context));
    }

    public static int getExpenseBgColor(Context context, int theme) {
        switch (theme) {
            case THEME_WHITE:
                return Color.parseColor("#20C62828");
            case THEME_PURE_BLACK:
                return Color.parseColor("#33F1AA9B");
            case THEME_PURPLE_PEACH:
                return Color.parseColor("#2AF1AA9B");
            case THEME_GOLDEN_BLACK:
            default:
                return Color.parseColor("#2AF1AA9B");
        }
    }

    public static ColorStateList getNavColorStateList(Context context) {
        int activeColor = getPrimaryColor(context);
        int inactiveColor = getTextSecondaryColor(context);

        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };

        int[] colors = new int[]{
                activeColor,
                inactiveColor
        };

        return new ColorStateList(states, colors);
    }
}
