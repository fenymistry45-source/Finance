package com.example.financeai;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends BaseActivity {

    TextView tvWelcome;
    TextView tvMonthlyExpense;
    TextView tvBudgetPercent;
    TextView tvRemaining;

    TextView tvIncome;
    TextView tvExpense;
    TextView tvSavings;
    TextView tvViewAll;

    TextView tvNoTransactions;

    LinearLayout transactionContainer;

    ProgressBar progressBudget;

    FirebaseAuth mAuth;
    FirebaseFirestore db;

    private final List<QueryDocumentSnapshot> transactionList =
            new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Views
        tvWelcome = findViewById(R.id.tvWelcome);
        tvMonthlyExpense = findViewById(R.id.tvMonthlyExpense);
        tvBudgetPercent = findViewById(R.id.tvBudgetPercent);
        tvRemaining = findViewById(R.id.tvRemaining);

        tvIncome = findViewById(R.id.tvIncome);
        tvExpense = findViewById(R.id.tvExpense);
        tvSavings = findViewById(R.id.tvSavings);

        transactionContainer = findViewById(R.id.transactionContainer);
        tvNoTransactions = findViewById(R.id.tvNoTransactions);
        progressBudget = findViewById(R.id.progressBudget);

        // Bottom Navigation
        setupBottomNavigation(R.id.nav_home);

        tvViewAll = findViewById(R.id.tvViewAll);

        tvViewAll.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, TransactionsActivity.class);
            startActivity(intent);
        });

        View cardOpenBudgetPlanner = findViewById(R.id.cardOpenBudgetPlanner);
        if (cardOpenBudgetPlanner != null) {
            cardOpenBudgetPlanner.setOnClickListener(v -> {
                Intent intent = new Intent(DashboardActivity.this, BudgetPlannerActivity.class);
                startActivity(intent);
            });
        }

        // Load user
        loadUser();

        // Initial values
        resetDashboard();

        // Load transactions
        loadTransactions();
    }

    private void loadUser() {
        if (mAuth.getCurrentUser() == null) {
            tvWelcome.setText("Welcome back! 👋");
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        if (name != null && !name.trim().isEmpty()) {
                            tvWelcome.setText("Welcome back, " + name.trim() + " 👋");
                        } else {
                            tvWelcome.setText("Welcome back! 👋");
                        }
                    } else {
                        tvWelcome.setText("Welcome back! 👋");
                    }
                })
                .addOnFailureListener(e -> tvWelcome.setText("Welcome back! 👋"));
    }

    private void resetDashboard() {
        tvMonthlyExpense.setText("₹0");
        tvIncome.setText("₹0");
        tvExpense.setText("₹0");
        tvSavings.setText("₹0");

        tvBudgetPercent.setText("0%");
        tvRemaining.setText("Remaining: ₹0");

        progressBudget.setProgress(0);

        transactionContainer.removeAllViews();

        TextView emptyText = new TextView(this);
        emptyText.setText("No transactions yet");
        emptyText.setTextSize(15);
        emptyText.setTextColor(ThemeManager.getTextSecondaryColor(this));
        emptyText.setGravity(Gravity.CENTER);
        emptyText.setPadding(20, 30, 20, 30);

        transactionContainer.addView(emptyText);
    }

    private boolean isCurrentMonthTransaction(QueryDocumentSnapshot document) {
        Calendar current = Calendar.getInstance();
        int currentMonth = current.get(Calendar.MONTH);
        int currentYear = current.get(Calendar.YEAR);

        String dateStr = document.getString("date");
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                String[] parts = dateStr.trim().split("/");
                if (parts.length == 3) {
                    int month = Integer.parseInt(parts[1].trim()) - 1;
                    int year = Integer.parseInt(parts[2].trim());
                    return month == currentMonth && year == currentYear;
                }
            } catch (Exception ignored) {
            }
        }

        Long createdAt = document.getLong("createdAt");
        if (createdAt != null && createdAt > 0) {
            Calendar txCalendar = Calendar.getInstance();
            txCalendar.setTimeInMillis(createdAt);
            int txMonth = txCalendar.get(Calendar.MONTH);
            int txYear = txCalendar.get(Calendar.YEAR);
            return txMonth == currentMonth && txYear == currentYear;
        }

        return false;
    }

    private void loadTransactions() {
        if (mAuth.getCurrentUser() == null) {
            resetDashboard();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double totalIncome = 0;
                    double totalExpense = 0;

                    transactionList.clear();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        if (!isCurrentMonthTransaction(document)) {
                            continue;
                        }

                        transactionList.add(document);

                        Object amountObject = document.get("amount");
                        String type = document.getString("type");

                        if (amountObject == null || type == null) {
                            continue;
                        }

                        double amount;
                        try {
                            amount = Double.parseDouble(amountObject.toString());
                        } catch (Exception e) {
                            continue;
                        }

                        if ("income".equals(type)) {
                            totalIncome += amount;
                        } else if ("expense".equals(type)) {
                            totalExpense += amount;
                        }
                    }

                    if (transactionList.isEmpty()) {
                        resetDashboard();
                        return;
                    }

                    double savings = totalIncome - totalExpense;

                    tvIncome.setText(formatMoney(totalIncome));
                    tvExpense.setText(formatMoney(totalExpense));
                    tvSavings.setText(formatMoney(savings));
                    tvMonthlyExpense.setText(formatMoney(totalExpense));

                    double budget = totalIncome;
                    double percentage = 0;

                    if (budget > 0) {
                        percentage = (totalExpense / budget) * 100;
                    }

                    if (percentage > 100) {
                        percentage = 100;
                    }

                    int progress = (int) Math.round(percentage);
                    progressBudget.setProgress(progress);
                    tvBudgetPercent.setText(progress + "%");

                    double remaining = totalIncome - totalExpense;
                    if (remaining < 0) {
                        remaining = 0;
                    }

                    tvRemaining.setText("Remaining: " + formatMoney(remaining));

                    showRecentTransactions();
                })
                .addOnFailureListener(e -> Toast.makeText(
                        DashboardActivity.this,
                        "Unable to load transactions: " + e.getMessage(),
                        Toast.LENGTH_SHORT
                ).show());
    }

    private void showRecentTransactions() {
        transactionContainer.removeAllViews();

        if (transactionList.isEmpty()) {
            resetDashboard();
            return;
        }

        Collections.sort(transactionList, (d1, d2) -> {
            Long time1 = d1.getLong("createdAt");
            Long time2 = d2.getLong("createdAt");
            if (time1 == null) time1 = 0L;
            if (time2 == null) time2 = 0L;
            return time2.compareTo(time1);
        });

        int count = Math.min(transactionList.size(), 5);

        for (int i = 0; i < count; i++) {
            QueryDocumentSnapshot document = transactionList.get(i);
            addTransactionCard(document);
        }
    }

    private void addTransactionCard(QueryDocumentSnapshot document) {
        String type = document.getString("type");
        String category = document.getString("category");
        String title = document.getString("title");
        String date = document.getString("date");
        Object amountObject = document.get("amount");

        double amount = 0;
        if (amountObject != null) {
            try {
                amount = Double.parseDouble(amountObject.toString());
            } catch (Exception ignored) {
            }
        }

        boolean isIncome = "income".equals(type);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(14, 12, 14, 12);

        GradientDrawable background = new GradientDrawable();
        background.setColor(ThemeManager.getCardBackgroundColor(this));
        background.setCornerRadius(20);

        card.setBackground(background);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                88
        );
        cardParams.setMargins(0, 0, 0, 20);
        card.setLayoutParams(cardParams);

        int incomeColor = ThemeManager.getIncomeColor(this);
        int expenseColor = ThemeManager.getExpenseColor(this);

        TextView icon = new TextView(this);
        icon.setText("•••");
        icon.setTextSize(18);
        icon.setGravity(Gravity.CENTER);
        icon.setTextColor(isIncome ? incomeColor : expenseColor);

        GradientDrawable iconBackground = new GradientDrawable();
        iconBackground.setColor(isIncome ? ThemeManager.getIncomeBgColor(this) : ThemeManager.getExpenseBgColor(this));
        iconBackground.setCornerRadius(16);
        icon.setBackground(iconBackground);

        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(48, 48);
        card.addView(icon, iconParams);

        LinearLayout middle = new LinearLayout(this);
        middle.setOrientation(LinearLayout.VERTICAL);
        middle.setPadding(13, 0, 5, 0);

        TextView titleText = new TextView(this);
        String displayTitle = (title != null && !title.isEmpty()) ? title : ((category != null && !category.isEmpty()) ? category : "Transaction");
        titleText.setText(displayTitle);
        titleText.setTextSize(16);
        titleText.setTextColor(ThemeManager.getTextPrimaryColor(this));
        titleText.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView dateText = new TextView(this);
        dateText.setText(date != null && !date.isEmpty() ? date : "");
        dateText.setTextSize(12);
        dateText.setTextColor(ThemeManager.getTextSecondaryColor(this));
        dateText.setPadding(0, 5, 0, 0);

        middle.addView(titleText);
        middle.addView(dateText);

        LinearLayout.LayoutParams middleParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1
        );
        card.addView(middle, middleParams);

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);

        TextView amountText = new TextView(this);
        String sign = isIncome ? "+₹" : "-₹";
        amountText.setText(sign + formatNumber(amount));
        amountText.setTextSize(16);
        amountText.setTextColor(isIncome ? incomeColor : expenseColor);
        amountText.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView categoryText = new TextView(this);
        categoryText.setText(category != null ? category : "");
        categoryText.setTextSize(11);
        categoryText.setTextColor(ThemeManager.getTextSecondaryColor(this));

        right.addView(amountText);
        right.addView(categoryText);

        card.addView(right);
        transactionContainer.addView(card);
    }

    private String formatMoney(double amount) {
        return "₹" + formatNumber(amount);
    }

    private String formatNumber(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return formatter.format(amount);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mAuth != null) {
            loadUser();
            loadTransactions();
        }
    }
}
