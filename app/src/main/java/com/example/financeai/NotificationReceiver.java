package com.example.financeai;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.Locale;

public class NotificationReceiver extends BroadcastReceiver {

    // =========================================================
    // ACTIONS
    // =========================================================

    public static final String ACTION_CHECK_BUDGET =
            "com.example.financeai.ACTION_CHECK_BUDGET";

    public static final String ACTION_MONTHLY_REPORT =
            "com.example.financeai.ACTION_MONTHLY_REPORT";


    // =========================================================
    // NOTIFICATION IDs
    // =========================================================

    private static final int EXPENSE_NOTIFICATION_ID = 1001;

    private static final int BUDGET_80_NOTIFICATION_ID = 2001;

    private static final int BUDGET_100_NOTIFICATION_ID = 2002;

    private static final int MONTHLY_REPORT_NOTIFICATION_ID = 3001;


    // =========================================================
    // ON RECEIVE
    // =========================================================

    @Override
    public void onReceive(Context context, Intent intent) {

        SharedPreferences prefs =
                context.getSharedPreferences(
                        "NotificationSettings",
                        Context.MODE_PRIVATE
                );

        // =====================================================
        // MASTER SWITCH CHECK
        // =====================================================

        boolean masterEnabled =
                prefs.getBoolean(
                        "master_notifications",
                        false
                );

        if (!masterEnabled) {
            return;
        }


        // =====================================================
        // ANDROID 13+ NOTIFICATION PERMISSION CHECK
        // =====================================================

        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU) {

            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                return;
            }
        }


        // =====================================================
        // GET ACTION
        // =====================================================

        String action =
                intent != null
                        ? intent.getAction()
                        : null;


        // =====================================================
        // 1. BUDGET ALERT
        // =====================================================

        if (ACTION_CHECK_BUDGET.equals(action)) {

            boolean budgetAlertEnabled =
                    prefs.getBoolean(
                            "budget_alerts",
                            false
                    );

            if (!budgetAlertEnabled) {
                return;
            }

            checkBudgetAndNotify(context);

            return;
        }


        // =====================================================
        // 2. MONTHLY REPORT
        // =====================================================

        if (ACTION_MONTHLY_REPORT.equals(action)) {

            boolean monthlyReportEnabled =
                    prefs.getBoolean(
                            "monthly_reports",
                            false
                    );

            if (!monthlyReportEnabled) {
                return;
            }

            sendMonthlyReport(context);

            return;
        }


        // =====================================================
        // 3. EXPENSE REMINDER
        // =====================================================

        boolean expenseReminderEnabled =
                prefs.getBoolean(
                        "expense_reminders",
                        false
                );

        if (!expenseReminderEnabled) {
            return;
        }

        NotificationHelper notificationHelper =
                new NotificationHelper(context);

        notificationHelper.showNotification(
                EXPENSE_NOTIFICATION_ID,
                "Expense Reminder 💰",
                "Don't forget to record today's expenses."
        );
    }


    // =========================================================
    // CHECK CURRENT MONTH BUDGET
    // =========================================================

    private void checkBudgetAndNotify(Context context) {

        FirebaseAuth auth =
                FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            return;
        }

        String userId =
                auth.getCurrentUser().getUid();

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(
                        queryDocumentSnapshots -> {

                            double totalIncome = 0;

                            double totalExpense = 0;


                            // -----------------------------------------
                            // CURRENT MONTH
                            // -----------------------------------------

                            Calendar calendar =
                                    Calendar.getInstance();

                            int currentMonth =
                                    calendar.get(Calendar.MONTH) + 1;

                            int currentYear =
                                    calendar.get(Calendar.YEAR);


                            // -----------------------------------------
                            // READ TRANSACTIONS
                            // -----------------------------------------

                            for (
                                    QueryDocumentSnapshot document :
                                    queryDocumentSnapshots
                            ) {

                                String date =
                                        document.getString("date");

                                if (!isCurrentMonth(
                                        date,
                                        currentMonth,
                                        currentYear
                                )) {
                                    continue;
                                }


                                String type =
                                        document.getString("type");

                                Object amountObject =
                                        document.get("amount");


                                if (amountObject == null ||
                                        type == null) {

                                    continue;
                                }


                                double amount;

                                try {

                                    amount =
                                            Double.parseDouble(
                                                    amountObject.toString()
                                            );

                                } catch (Exception e) {

                                    continue;
                                }


                                if ("income".equals(type)) {

                                    totalIncome += amount;

                                } else if ("expense".equals(type)) {

                                    totalExpense += amount;
                                }
                            }


                            // -----------------------------------------
                            // NO INCOME = NO BUDGET
                            // -----------------------------------------

                            if (totalIncome <= 0) {
                                return;
                            }


                            // -----------------------------------------
                            // CALCULATE PERCENTAGE
                            // -----------------------------------------

                            double percentage =
                                    (totalExpense /
                                            totalIncome) * 100;


                            SharedPreferences prefs =
                                    context.getSharedPreferences(
                                            "NotificationSettings",
                                            Context.MODE_PRIVATE
                                    );


                            String monthKey =
                                    currentYear +
                                            "_" +
                                            currentMonth;


                            // =========================================
                            // 100% BUDGET REACHED
                            // =========================================

                            if (percentage >= 100) {

                                boolean alreadyNotified =
                                        prefs.getBoolean(
                                                "budget_100_" + monthKey,
                                                false
                                        );


                                if (!alreadyNotified) {

                                    NotificationHelper helper =
                                            new NotificationHelper(
                                                    context
                                            );


                                    helper.showNotification(
                                            BUDGET_100_NOTIFICATION_ID,
                                            "Budget Alert 🚨",
                                            "You have reached your monthly budget."
                                    );


                                    prefs.edit()
                                            .putBoolean(
                                                    "budget_100_" + monthKey,
                                                    true
                                            )
                                            .putBoolean(
                                                    "budget_80_" + monthKey,
                                                    true
                                            )
                                            .apply();
                                }

                            }


                            // =========================================
                            // 80% BUDGET USED
                            // =========================================

                            else if (percentage >= 80) {

                                boolean alreadyNotified =
                                        prefs.getBoolean(
                                                "budget_80_" + monthKey,
                                                false
                                        );


                                if (!alreadyNotified) {

                                    int roundedPercentage =
                                            (int) Math.round(
                                                    percentage
                                            );


                                    NotificationHelper helper =
                                            new NotificationHelper(
                                                    context
                                            );


                                    helper.showNotification(
                                            BUDGET_80_NOTIFICATION_ID,
                                            "Budget Alert ⚠️",
                                            "You have used "
                                                    + roundedPercentage
                                                    + "% of your monthly budget."
                                    );


                                    prefs.edit()
                                            .putBoolean(
                                                    "budget_80_" + monthKey,
                                                    true
                                            )
                                            .apply();
                                }
                            }
                        }
                );
    }


    // =========================================================
    // MONTHLY REPORT
    // =========================================================

    private void sendMonthlyReport(Context context) {

        FirebaseAuth auth =
                FirebaseAuth.getInstance();


        // -----------------------------------------
        // USER NOT LOGGED IN
        // -----------------------------------------

        if (auth.getCurrentUser() == null) {

            // Schedule next month
            NotificationScheduler.scheduleMonthlyReport(context);

            return;
        }


        String userId =
                auth.getCurrentUser().getUid();


        FirebaseFirestore db =
                FirebaseFirestore.getInstance();


        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(
                        queryDocumentSnapshots -> {

                            double totalIncome = 0;

                            double totalExpense = 0;


                            // -----------------------------------------
                            // CURRENT MONTH
                            // -----------------------------------------

                            Calendar calendar =
                                    Calendar.getInstance();


                            int currentMonth =
                                    calendar.get(Calendar.MONTH) + 1;


                            int currentYear =
                                    calendar.get(Calendar.YEAR);


                            // -----------------------------------------
                            // READ TRANSACTIONS
                            // -----------------------------------------

                            for (
                                    QueryDocumentSnapshot document :
                                    queryDocumentSnapshots
                            ) {

                                String date =
                                        document.getString("date");


                                if (!isCurrentMonth(
                                        date,
                                        currentMonth,
                                        currentYear
                                )) {
                                    continue;
                                }


                                String type =
                                        document.getString("type");


                                Object amountObject =
                                        document.get("amount");


                                if (amountObject == null ||
                                        type == null) {

                                    continue;
                                }


                                double amount;

                                try {

                                    amount =
                                            Double.parseDouble(
                                                    amountObject.toString()
                                            );

                                } catch (Exception e) {

                                    continue;
                                }


                                if ("income".equals(type)) {

                                    totalIncome += amount;

                                } else if ("expense".equals(type)) {

                                    totalExpense += amount;
                                }
                            }


                            // -----------------------------------------
                            // SAVINGS
                            // -----------------------------------------

                            double savings =
                                    totalIncome -
                                            totalExpense;


                            // -----------------------------------------
                            // MONTH NAME
                            // -----------------------------------------

                            String monthName =
                                    new java.text.SimpleDateFormat(
                                            "MMMM",
                                            Locale.ENGLISH
                                    ).format(
                                            calendar.getTime()
                                    );


                            // -----------------------------------------
                            // FORMAT CURRENCY
                            // -----------------------------------------

                            String incomeText =
                                    formatAmount(totalIncome);


                            String expenseText =
                                    formatAmount(totalExpense);


                            String savingsText =
                                    formatAmount(savings);


                            // -----------------------------------------
                            // MONTHLY REPORT MESSAGE
                            // -----------------------------------------

                            String message =
                                    monthName +
                                            " report: Income " +
                                            incomeText +
                                            " • Expense " +
                                            expenseText +
                                            " • Savings " +
                                            savingsText;


                            // -----------------------------------------
                            // SEND NOTIFICATION
                            // -----------------------------------------

                            NotificationHelper helper =
                                    new NotificationHelper(
                                            context
                                    );


                            helper.showNotification(
                                    MONTHLY_REPORT_NOTIFICATION_ID,
                                    "Monthly Report 📊",
                                    message
                            );


                            // -----------------------------------------
                            // SCHEDULE NEXT MONTH
                            // -----------------------------------------

                            NotificationScheduler
                                    .scheduleMonthlyReport(context);
                        }
                )
                .addOnFailureListener(
                        e -> {

                            // Even if Firestore fails,
                            // schedule next month's report.

                            NotificationScheduler
                                    .scheduleMonthlyReport(context);
                        }
                );
    }


    // =========================================================
    // FORMAT AMOUNT
    // =========================================================

    private String formatAmount(double amount) {

        NumberFormat numberFormat =
                NumberFormat.getNumberInstance(
                        new Locale("en", "IN")
                );

        numberFormat.setMaximumFractionDigits(2);

        return "₹" +
                numberFormat.format(amount);
    }


    // =========================================================
    // CHECK CURRENT MONTH
    // =========================================================

    private boolean isCurrentMonth(
            String date,
            int currentMonth,
            int currentYear
    ) {

        if (date == null ||
                date.trim().isEmpty()) {

            return false;
        }


        try {

            String[] parts =
                    date.split("/");


            if (parts.length != 3) {
                return false;
            }


            int month =
                    Integer.parseInt(parts[1]);


            int year =
                    Integer.parseInt(parts[2]);


            return month == currentMonth &&
                    year == currentYear;

        } catch (Exception e) {

            return false;
        }
    }
}