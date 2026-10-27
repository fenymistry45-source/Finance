package com.example.financeai;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class NotificationActivity extends BaseActivity {

    private ImageView btnBack;

    private Switch switchEnableNotifications;
    private Switch switchExpenseReminders;
    private Switch switchBudgetAlerts;
    private Switch switchMonthlyReports;

    private LinearLayout layoutExpenseReminders;
    private LinearLayout layoutBudgetAlerts;
    private LinearLayout layoutMonthlyReports;

    private SharedPreferences preferences;

    private static final String PREF_NAME = "NotificationSettings";

    private static final String KEY_MASTER =
            "master_notifications";

    private static final String KEY_EXPENSE =
            "expense_reminders";

    private static final String KEY_BUDGET =
            "budget_alerts";

    private static final String KEY_MONTHLY =
            "monthly_reports";

    private static final int NOTIFICATION_PERMISSION_REQUEST = 1001;


    // =========================================================
    // ON CREATE
    // =========================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_notification);


// Hide bottom navigation on Notification page
        if (bottomNavigation != null) {
            bottomNavigation.setVisibility(View.GONE);
        }

        // =====================================================
        // SHARED PREFERENCES
        // =====================================================

        preferences = getSharedPreferences(
                PREF_NAME,
                MODE_PRIVATE
        );


        // =====================================================
        // FIND VIEWS
        // =====================================================

        btnBack = findViewById(R.id.btnBack);

        switchEnableNotifications =
                findViewById(R.id.switchEnableNotifications);

        switchExpenseReminders =
                findViewById(R.id.switchExpenseReminders);

        switchBudgetAlerts =
                findViewById(R.id.switchBudgetAlerts);

        switchMonthlyReports =
                findViewById(R.id.switchMonthlyReports);


        layoutExpenseReminders =
                findViewById(R.id.layoutExpenseReminders);

        layoutBudgetAlerts =
                findViewById(R.id.layoutBudgetAlerts);

        layoutMonthlyReports =
                findViewById(R.id.layoutMonthlyReports);


        // =====================================================
        // BACK BUTTON
        // =====================================================

        btnBack.setOnClickListener(v -> finish());


        // =====================================================
        // LOAD SAVED SETTINGS
        // =====================================================

        loadNotificationSettings();


        // =====================================================
        // MASTER SWITCH
        // =====================================================

        switchEnableNotifications.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    // Ignore programmatic changes
                    if (!buttonView.isPressed()) {
                        return;
                    }


                    // Save master setting
                    preferences.edit()
                            .putBoolean(
                                    KEY_MASTER,
                                    isChecked
                            )
                            .apply();


                    // =================================================
                    // MASTER ON
                    // =================================================

                    if (isChecked) {

                        // ---------------------------------------------
                        // SHOW ALL NOTIFICATION OPTIONS
                        // ---------------------------------------------

                        layoutExpenseReminders
                                .setVisibility(LinearLayout.VISIBLE);

                        layoutBudgetAlerts
                                .setVisibility(LinearLayout.VISIBLE);

                        layoutMonthlyReports
                                .setVisibility(LinearLayout.VISIBLE);


                        // ---------------------------------------------
                        // All sub-options OFF initially
                        // ---------------------------------------------

                        switchExpenseReminders
                                .setChecked(false);

                        switchBudgetAlerts
                                .setChecked(false);

                        switchMonthlyReports
                                .setChecked(false);


                        // ---------------------------------------------
                        // Save sub-options OFF
                        // ---------------------------------------------

                        preferences.edit()
                                .putBoolean(
                                        KEY_EXPENSE,
                                        false
                                )
                                .putBoolean(
                                        KEY_BUDGET,
                                        false
                                )
                                .putBoolean(
                                        KEY_MONTHLY,
                                        false
                                )
                                .apply();


                        // ---------------------------------------------
                        // Request notification permission
                        // ---------------------------------------------

                        requestNotificationPermission();


                        Toast.makeText(
                                this,
                                "Notifications enabled",
                                Toast.LENGTH_SHORT
                        ).show();


                    }

                    // =================================================
                    // MASTER OFF
                    // =================================================

                    else {

                        // ---------------------------------------------
                        // HIDE ALL OPTIONS
                        // ---------------------------------------------

                        layoutExpenseReminders
                                .setVisibility(LinearLayout.GONE);

                        layoutBudgetAlerts
                                .setVisibility(LinearLayout.GONE);

                        layoutMonthlyReports
                                .setVisibility(LinearLayout.GONE);


                        // ---------------------------------------------
                        // Turn all switches OFF
                        // ---------------------------------------------

                        switchExpenseReminders
                                .setChecked(false);

                        switchBudgetAlerts
                                .setChecked(false);

                        switchMonthlyReports
                                .setChecked(false);


                        // ---------------------------------------------
                        // Cancel scheduled notifications
                        // ---------------------------------------------

                        NotificationScheduler.cancelExpenseReminder(
                                NotificationActivity.this
                        );

                        NotificationScheduler.cancelMonthlyReport(
                                NotificationActivity.this
                        );


                        // ---------------------------------------------
                        // Save all OFF
                        // ---------------------------------------------

                        preferences.edit()
                                .putBoolean(
                                        KEY_EXPENSE,
                                        false
                                )
                                .putBoolean(
                                        KEY_BUDGET,
                                        false
                                )
                                .putBoolean(
                                        KEY_MONTHLY,
                                        false
                                )
                                .apply();


                        Toast.makeText(
                                this,
                                "Notifications disabled",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );


        // =========================================================
        // EXPENSE REMINDERS
        // =========================================================

        switchExpenseReminders.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    // Ignore programmatic changes
                    if (!buttonView.isPressed()) {
                        return;
                    }


                    // Save setting
                    preferences.edit()
                            .putBoolean(
                                    KEY_EXPENSE,
                                    isChecked
                            )
                            .apply();


                    // =================================================
                    // EXPENSE ON
                    // =================================================

                    if (isChecked) {

                        requestNotificationPermission();


                        // Schedule daily expense reminder
                        NotificationScheduler.scheduleExpenseReminder(
                                NotificationActivity.this
                        );


                        Toast.makeText(
                                this,
                                "Expense reminders enabled",
                                Toast.LENGTH_SHORT
                        ).show();


                    }

                    // =================================================
                    // EXPENSE OFF
                    // =================================================

                    else {

                        // Cancel daily expense reminder
                        NotificationScheduler.cancelExpenseReminder(
                                NotificationActivity.this
                        );


                        Toast.makeText(
                                this,
                                "Expense reminders disabled",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );


        // =========================================================
        // BUDGET ALERTS
        // =========================================================

        switchBudgetAlerts.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    // Ignore programmatic changes
                    if (!buttonView.isPressed()) {
                        return;
                    }


                    // Save setting
                    preferences.edit()
                            .putBoolean(
                                    KEY_BUDGET,
                                    isChecked
                            )
                            .apply();


                    // =================================================
                    // BUDGET ON
                    // =================================================

                    if (isChecked) {

                        requestNotificationPermission();


                        Toast.makeText(
                                this,
                                "Budget alerts enabled",
                                Toast.LENGTH_SHORT
                        ).show();


                    }

                    // =================================================
                    // BUDGET OFF
                    // =================================================

                    else {

                        Toast.makeText(
                                this,
                                "Budget alerts disabled",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );


        // =========================================================
        // MONTHLY REPORTS
        // =========================================================

        switchMonthlyReports.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    // Ignore programmatic changes
                    if (!buttonView.isPressed()) {
                        return;
                    }


                    // Save setting
                    preferences.edit()
                            .putBoolean(
                                    KEY_MONTHLY,
                                    isChecked
                            )
                            .apply();


                    // =================================================
                    // MONTHLY REPORT ON
                    // =================================================

                    if (isChecked) {

                        requestNotificationPermission();


                        // Schedule monthly report
                        NotificationScheduler.scheduleMonthlyReport(
                                NotificationActivity.this
                        );


                        Toast.makeText(
                                this,
                                "Monthly report reminders enabled",
                                Toast.LENGTH_SHORT
                        ).show();


                    }

                    // =================================================
                    // MONTHLY REPORT OFF
                    // =================================================

                    else {

                        // Cancel monthly report
                        NotificationScheduler.cancelMonthlyReport(
                                NotificationActivity.this
                        );


                        Toast.makeText(
                                this,
                                "Monthly report reminders disabled",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }


    // =========================================================
    // LOAD SAVED SETTINGS
    // =========================================================

    private void loadNotificationSettings() {

        // =====================================================
        // GET SAVED VALUES
        // =====================================================

        boolean master =
                preferences.getBoolean(
                        KEY_MASTER,
                        false
                );

        boolean expense =
                preferences.getBoolean(
                        KEY_EXPENSE,
                        false
                );

        boolean budget =
                preferences.getBoolean(
                        KEY_BUDGET,
                        false
                );

        boolean monthly =
                preferences.getBoolean(
                        KEY_MONTHLY,
                        false
                );


        // =====================================================
        // MASTER ON
        // =====================================================

        if (master) {

            // Master switch ON
            switchEnableNotifications
                    .setChecked(true);


            // Show notification options
            layoutExpenseReminders
                    .setVisibility(LinearLayout.VISIBLE);

            layoutBudgetAlerts
                    .setVisibility(LinearLayout.VISIBLE);

            layoutMonthlyReports
                    .setVisibility(LinearLayout.VISIBLE);


            // Restore saved sub-switches
            switchExpenseReminders
                    .setChecked(expense);

            switchBudgetAlerts
                    .setChecked(budget);

            switchMonthlyReports
                    .setChecked(monthly);

        }

        // =====================================================
        // MASTER OFF
        // =====================================================

        else {

            // Master switch OFF
            switchEnableNotifications
                    .setChecked(false);


            // Hide notification options
            layoutExpenseReminders
                    .setVisibility(LinearLayout.GONE);

            layoutBudgetAlerts
                    .setVisibility(LinearLayout.GONE);

            layoutMonthlyReports
                    .setVisibility(LinearLayout.GONE);


            // Turn all sub-switches OFF
            switchExpenseReminders
                    .setChecked(false);

            switchBudgetAlerts
                    .setChecked(false);

            switchMonthlyReports
                    .setChecked(false);
        }
    }


    // =========================================================
    // REQUEST NOTIFICATION PERMISSION
    // =========================================================

    private void requestNotificationPermission() {

        // Android 13+
        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS
                        },
                        NOTIFICATION_PERMISSION_REQUEST
                );
            }
        }
    }


    // =========================================================
    // PERMISSION RESULT
    // =========================================================

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );


        if (requestCode ==
                NOTIFICATION_PERMISSION_REQUEST) {

            // =================================================
            // PERMISSION GRANTED
            // =================================================

            if (grantResults.length > 0 &&
                    grantResults[0] ==
                            PackageManager.PERMISSION_GRANTED) {

                Toast.makeText(
                        this,
                        "Notifications enabled",
                        Toast.LENGTH_SHORT
                ).show();

            }

            // =================================================
            // PERMISSION DENIED
            // =================================================

            else {

                Toast.makeText(
                        this,
                        "Notification permission denied",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }
}