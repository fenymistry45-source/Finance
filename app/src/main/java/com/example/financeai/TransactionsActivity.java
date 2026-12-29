package com.example.financeai;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class TransactionsActivity extends BaseActivity {

    TextView tvBack;
    TextView tvMonth;
    TextView tvMonthIncome;
    TextView tvMonthExpense;

    LinearLayout allTransactionContainer;

    FirebaseAuth mAuth;
    FirebaseFirestore db;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_transactions);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvBack = findViewById(R.id.tvBack);
        tvMonth = findViewById(R.id.tvMonth);
        tvMonthIncome = findViewById(R.id.tvMonthIncome);
        tvMonthExpense = findViewById(R.id.tvMonthExpense);

        allTransactionContainer = findViewById(R.id.allTransactionContainer);

        tvBack.setOnClickListener(v -> finish());

        Calendar calendar = Calendar.getInstance();
        String monthName = new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.getTime());
        tvMonth.setText(monthName);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMonthlyTransactions();
    }

    private void loadMonthlyTransactions() {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        FinancialRepository.getInstance().getTransactions(userId, false, (documents, isFromCache) -> {
            Executors.newSingleThreadExecutor().execute(() -> {
                double income = 0;
                double expense = 0;

                List<QueryDocumentSnapshot> monthDocs = new ArrayList<>();

                Calendar current = Calendar.getInstance();
                int currentMonth = current.get(Calendar.MONTH);
                int currentYear = current.get(Calendar.YEAR);

                if (documents != null) {
                    for (QueryDocumentSnapshot document : documents) {
                        if (!FinancialRepository.isTransactionInMonthYear(document, currentMonth, currentYear)) {
                            continue;
                        }

                        monthDocs.add(document);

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
                            income += amount;
                        } else if ("expense".equals(type)) {
                            expense += amount;
                        }
                    }

                    Collections.sort(monthDocs, (d1, d2) -> {
                        Long time1 = d1.getLong("createdAt");
                        Long time2 = d2.getLong("createdAt");
                        if (time1 == null) time1 = 0L;
                        if (time2 == null) time2 = 0L;
                        return time2.compareTo(time1);
                    });
                }

                final double finalIncome = income;
                final double finalExpense = expense;

                mainHandler.post(() -> {
                    allTransactionContainer.removeAllViews();

                    if (monthDocs.isEmpty()) {
                        tvMonthIncome.setText("₹0");
                        tvMonthExpense.setText("₹0");
                        showEmptyMessage();
                        return;
                    }

                    tvMonthIncome.setText(formatMoney(finalIncome));
                    tvMonthExpense.setText(formatMoney(finalExpense));

                    for (QueryDocumentSnapshot document : monthDocs) {
                        addTransactionCard(document);
                    }
                });
            });
        });
    }

    private void showEmptyMessage() {
        TextView emptyText = new TextView(this);
        emptyText.setText("No transactions this month");
        emptyText.setTextSize(15);
        emptyText.setTextColor(ThemeManager.getTextSecondaryColor(this));
        emptyText.setGravity(Gravity.CENTER);
        emptyText.setPadding(20, 50, 20, 50);

        allTransactionContainer.addView(emptyText);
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

        GradientDrawable cardBackground = new GradientDrawable();
        cardBackground.setColor(ThemeManager.getCardBackgroundColor(this));
        cardBackground.setCornerRadius(22);
        card.setBackground(cardBackground);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                82
        );
        cardParams.setMargins(0, 0, 0, 10);
        card.setLayoutParams(cardParams);

        int incomeColor = ThemeManager.getIncomeColor(this);
        int expenseColor = ThemeManager.getExpenseColor(this);

        TextView icon = new TextView(this);
        icon.setText("•••");
        icon.setGravity(Gravity.CENTER);
        icon.setTextSize(18);
        icon.setTextColor(isIncome ? incomeColor : expenseColor);

        GradientDrawable iconBackground = new GradientDrawable();
        iconBackground.setColor(isIncome ? ThemeManager.getIncomeBgColor(this) : ThemeManager.getExpenseBgColor(this));
        iconBackground.setCornerRadius(18);
        icon.setBackground(iconBackground);

        card.addView(icon, new LinearLayout.LayoutParams(48, 48));

        LinearLayout middle = new LinearLayout(this);
        middle.setOrientation(LinearLayout.VERTICAL);
        middle.setPadding(13, 0, 5, 0);

        TextView titleText = new TextView(this);
        if (title != null && !title.isEmpty()) {
            titleText.setText(title);
        } else if (category != null) {
            titleText.setText(category);
        } else {
            titleText.setText("Transaction");
        }
        titleText.setTextSize(16);
        titleText.setTextColor(ThemeManager.getTextPrimaryColor(this));
        titleText.setTypeface(null, Typeface.BOLD);

        TextView dateText = new TextView(this);
        dateText.setText(date != null ? date : "");
        dateText.setTextSize(12);
        dateText.setTextColor(ThemeManager.getTextSecondaryColor(this));
        dateText.setPadding(0, 3, 0, 0);

        middle.addView(titleText);
        middle.addView(dateText);

        LinearLayout.LayoutParams middleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        card.addView(middle, middleParams);

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);

        TextView amountText = new TextView(this);
        String sign = isIncome ? "+₹" : "-₹";
        amountText.setText(sign + formatNumber(amount));
        amountText.setTextSize(16);
        amountText.setTextColor(isIncome ? incomeColor : expenseColor);
        amountText.setTypeface(null, Typeface.BOLD);

        TextView categoryText = new TextView(this);
        categoryText.setText(category != null ? category : "");
        categoryText.setTextSize(11);
        categoryText.setTextColor(ThemeManager.getTextSecondaryColor(this));

        right.addView(amountText);
        right.addView(categoryText);

        card.addView(right);
        allTransactionContainer.addView(card);
    }

    private String formatMoney(double amount) {
        return "₹" + formatNumber(amount);
    }

    private String formatNumber(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return formatter.format(amount);
    }
}
