package com.example.financeai;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

public class NotificationScheduler {

    private static final int EXPENSE_REMINDER_REQUEST_CODE = 1001;
    private static final int MONTHLY_REPORT_REQUEST_CODE = 3001;

    // =========================================================
    // EXPENSE REMINDER
    // Daily at 8:00 PM
    // =========================================================

    public static void scheduleExpenseReminder(Context context) {

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        Intent intent =
                new Intent(context, NotificationReceiver.class);

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        context,
                        EXPENSE_REMINDER_REQUEST_CODE,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.HOUR_OF_DAY, 20);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <=
                System.currentTimeMillis()) {

            calendar.add(
                    Calendar.DAY_OF_YEAR,
                    1
            );
        }

        if (alarmManager != null) {

            alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
            );
        }
    }


    // =========================================================
    // CANCEL EXPENSE REMINDER
    // =========================================================

    public static void cancelExpenseReminder(Context context) {

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        Intent intent =
                new Intent(context, NotificationReceiver.class);

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        context,
                        EXPENSE_REMINDER_REQUEST_CODE,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }

        pendingIntent.cancel();
    }


    // =========================================================
    // MONTHLY REPORT
    // Last day of every month at 8:30 PM
    // =========================================================

    public static void scheduleMonthlyReport(Context context) {

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        Intent intent =
                new Intent(
                        context,
                        NotificationReceiver.class
                );

        intent.setAction(
                NotificationReceiver.ACTION_MONTHLY_REPORT
        );

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        context,
                        MONTHLY_REPORT_REQUEST_CODE,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        Calendar calendar =
                Calendar.getInstance();

        // Find last day of current month
        calendar.set(
                Calendar.DAY_OF_MONTH,
                calendar.getActualMaximum(
                        Calendar.DAY_OF_MONTH
                )
        );

        // Monthly report at 8:30 PM
        calendar.set(
                Calendar.HOUR_OF_DAY,
                20
        );

        calendar.set(
                Calendar.MINUTE,
                30
        );

        calendar.set(
                Calendar.SECOND,
                0
        );

        calendar.set(
                Calendar.MILLISECOND,
                0
        );

        // If this month's time has passed,
        // schedule for next month's last day.
        if (calendar.getTimeInMillis() <=
                System.currentTimeMillis()) {

            calendar.add(
                    Calendar.MONTH,
                    1
            );

            calendar.set(
                    Calendar.DAY_OF_MONTH,
                    calendar.getActualMaximum(
                            Calendar.DAY_OF_MONTH)
                    );

            calendar.set(
                    Calendar.HOUR_OF_DAY,
                    20
            );

            calendar.set(
                    Calendar.MINUTE,
                    30
            );

            calendar.set(
                    Calendar.SECOND,
                    0
            );

            calendar.set(
                    Calendar.MILLISECOND,
                    0
            );
        }

        if (alarmManager != null) {

            alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );
        }
    }


    // =========================================================
    // CANCEL MONTHLY REPORT
    // =========================================================

    public static void cancelMonthlyReport(Context context) {

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        Intent intent =
                new Intent(
                        context,
                        NotificationReceiver.class
                );

        intent.setAction(
                NotificationReceiver.ACTION_MONTHLY_REPORT
        );

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        context,
                        MONTHLY_REPORT_REQUEST_CODE,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }

        pendingIntent.cancel();
    }
}