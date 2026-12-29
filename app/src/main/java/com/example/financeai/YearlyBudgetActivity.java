package com.example.financeai;

import android.app.Dialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

public class YearlyBudgetActivity extends BaseActivity {

    private ImageView btnBackYearly;
    private Spinner spinnerYearSelector;

    private TextView tvYearlySubtitle;
    private TextView tvAnnualBudget;
    private TextView tvAnnualSpent;
    private TextView tvAnnualSavingsTarget;
    private TextView tvAnnualRemaining;

    private TextView tvHighestMonth;
    private TextView tvLowestMonth;
    private TextView tvAvgMonthlyExpense;

    private Button btnSetAnnualBudget;

    private BarChart yearlyBarChart;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final String[] monthShortNames = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private int selectedYear;
    private double annualBudget = 0;
    private double annualSavingsTarget = 0;
    private final double[] monthlyActualExpenses = new double[12];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_yearly_budget);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnBackYearly = findViewById(R.id.btnBackYearly);
        spinnerYearSelector = findViewById(R.id.spinnerYearSelector);

        tvYearlySubtitle = findViewById(R.id.tvYearlySubtitle);
        tvAnnualBudget = findViewById(R.id.tvAnnualBudget);
        tvAnnualSpent = findViewById(R.id.tvAnnualSpent);
        tvAnnualSavingsTarget = findViewById(R.id.tvAnnualSavingsTarget);
        tvAnnualRemaining = findViewById(R.id.tvAnnualRemaining);

        tvHighestMonth = findViewById(R.id.tvHighestMonth);
        tvLowestMonth = findViewById(R.id.tvLowestMonth);
        tvAvgMonthlyExpense = findViewById(R.id.tvAvgMonthlyExpense);

        btnSetAnnualBudget = findViewById(R.id.btnSetAnnualBudget);
        yearlyBarChart = findViewById(R.id.yearlyBarChart);

        btnBackYearly.setOnClickListener(v -> finish());

        selectedYear = getIntent().getIntExtra("year", Calendar.getInstance().get(Calendar.YEAR));

        setupYearSpinner();
        btnSetAnnualBudget.setOnClickListener(v -> showSetAnnualBudgetDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadYearlyData();
    }

    private void setupYearSpinner() {
        List<String> years = new ArrayList<>();
        int currentYr = Calendar.getInstance().get(Calendar.YEAR);
        for (int yr = currentYr - 3; yr <= currentYr + 5; yr++) {
            years.add(String.valueOf(yr));
        }

        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                years
        );
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerYearSelector.setAdapter(yearAdapter);

        int yearIndex = years.indexOf(String.valueOf(selectedYear));
        if (yearIndex >= 0) {
            spinnerYearSelector.setSelection(yearIndex);
        }

        spinnerYearSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                try {
                    selectedYear = Integer.parseInt(years.get(position));
                    tvYearlySubtitle.setText(selectedYear + " 12-Month Performance");
                    loadYearlyData();
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadYearlyData() {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String yearlyDocId = userId + "_" + selectedYear;

        db.collection("yearly_budgets")
                .document(yearlyDocId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Double ab = documentSnapshot.getDouble("annualBudget");
                        Double st = documentSnapshot.getDouble("annualSavingsTarget");
                        annualBudget = ab != null ? ab : 0;
                        annualSavingsTarget = st != null ? st : 0;
                    } else {
                        annualBudget = 0;
                        annualSavingsTarget = 0;
                    }
                    loadActualYearlyExpenses(userId);
                })
                .addOnFailureListener(e -> loadActualYearlyExpenses(userId));
    }

    private void loadActualYearlyExpenses(String userId) {
        FinancialRepository.getInstance().getTransactions(userId, false, (queryDocumentSnapshots, isFromCache) -> {
            Executors.newSingleThreadExecutor().execute(() -> {
                for (int i = 0; i < 12; i++) {
                    monthlyActualExpenses[i] = 0;
                }

                if (queryDocumentSnapshots != null) {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String type = document.getString("type");
                        if (!"expense".equalsIgnoreCase(type)) {
                            continue;
                        }

                        int month = getTransactionMonthForYear(document, selectedYear);
                        if (month >= 0 && month < 12) {
                            Object amtObj = document.get("amount");
                            if (amtObj != null) {
                                try {
                                    monthlyActualExpenses[month] += Double.parseDouble(amtObj.toString());
                                } catch (Exception ignored) {
                                }
                            }
                        }
                    }
                }

                mainHandler.post(this::renderYearlyUI);
            });
        });
    }

    private int getTransactionMonthForYear(QueryDocumentSnapshot doc, int targetYear) {
        String dateStr = doc.getString("date");
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                String[] parts = dateStr.trim().split("/");
                if (parts.length == 3) {
                    int month = Integer.parseInt(parts[1].trim()) - 1;
                    int year = Integer.parseInt(parts[2].trim());
                    if (year == targetYear && month >= 0 && month < 12) {
                        return month;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        Long createdAt = doc.getLong("createdAt");
        if (createdAt != null && createdAt > 0) {
            Calendar txCalendar = Calendar.getInstance();
            txCalendar.setTimeInMillis(createdAt);
            if (txCalendar.get(Calendar.YEAR) == targetYear) {
                return txCalendar.get(Calendar.MONTH);
            }
        }

        return -1;
    }

    private void renderYearlyUI() {
        double totalActualSpent = 0;
        double maxExpense = -1;
        double minExpense = Double.MAX_VALUE;
        int maxMonthIdx = -1;
        int minMonthIdx = -1;

        for (int i = 0; i < 12; i++) {
            double expense = monthlyActualExpenses[i];
            totalActualSpent += expense;

            if (expense > maxExpense) {
                maxExpense = expense;
                maxMonthIdx = i;
            }
            if (expense < minExpense) {
                minExpense = expense;
                minMonthIdx = i;
            }
        }

        tvAnnualBudget.setText(formatMoney(annualBudget));
        tvAnnualSpent.setText(formatMoney(totalActualSpent));
        tvAnnualSavingsTarget.setText(formatMoney(annualSavingsTarget));

        double remaining = annualBudget - totalActualSpent;
        tvAnnualRemaining.setText(formatMoney(remaining));

        if (maxMonthIdx >= 0) {
            tvHighestMonth.setText("Highest Spending Month: " + monthShortNames[maxMonthIdx] + " (" + formatMoney(maxExpense) + ")");
        } else {
            tvHighestMonth.setText("Highest Spending Month: -");
        }

        if (minMonthIdx >= 0 && minExpense < Double.MAX_VALUE) {
            tvLowestMonth.setText("Lowest Spending Month: " + monthShortNames[minMonthIdx] + " (" + formatMoney(minExpense) + ")");
        } else {
            tvLowestMonth.setText("Lowest Spending Month: -");
        }

        double avgExpense = totalActualSpent / 12.0;
        tvAvgMonthlyExpense.setText("Average Monthly Expense: " + formatMoney(avgExpense));

        renderBarChart();
    }

    private void renderBarChart() {
        ArrayList<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            entries.add(new BarEntry(i, (float) monthlyActualExpenses[i]));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Monthly Expenses");
        dataSet.setColor(ThemeManager.getPrimaryColor(this));
        dataSet.setValueTextColor(ThemeManager.getTextPrimaryColor(this));
        dataSet.setValueTextSize(9f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f);

        int textSec = ThemeManager.getTextSecondaryColor(this);

        yearlyBarChart.setData(barData);
        yearlyBarChart.getDescription().setEnabled(false);
        yearlyBarChart.getAxisRight().setEnabled(false);
        yearlyBarChart.getAxisLeft().setAxisMinimum(0);
        yearlyBarChart.getAxisLeft().setTextColor(textSec);
        yearlyBarChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        yearlyBarChart.getXAxis().setGranularity(1f);
        yearlyBarChart.getXAxis().setLabelCount(12);
        yearlyBarChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(monthShortNames));
        yearlyBarChart.getXAxis().setTextColor(textSec);
        yearlyBarChart.getLegend().setTextColor(textSec);

        yearlyBarChart.invalidate();
    }

    private void showSetAnnualBudgetDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_edit_monthly_budget);

        TextView tvDialogMonthYear = dialog.findViewById(R.id.tvDialogMonthYear);
        EditText etDialogMonthlyBudget = dialog.findViewById(R.id.etDialogMonthlyBudget);
        EditText etDialogAnnualSavingsTarget = dialog.findViewById(R.id.etDialogAnnualSavingsTarget);
        Button btnCancel = dialog.findViewById(R.id.btnCancelBudgetDialog);
        Button btnSave = dialog.findViewById(R.id.btnSaveBudgetDialog);

        tvDialogMonthYear.setText("Annual Budget for " + selectedYear);

        if (annualBudget > 0) {
            etDialogMonthlyBudget.setText(String.valueOf((long) annualBudget));
        }
        if (annualSavingsTarget > 0) {
            etDialogAnnualSavingsTarget.setText(String.valueOf((long) annualSavingsTarget));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String budgetStr = etDialogMonthlyBudget.getText().toString().trim();
            String savingsStr = etDialogAnnualSavingsTarget.getText().toString().trim();

            double newBudget = 0;
            double newSavings = 0;

            try {
                if (!budgetStr.isEmpty()) newBudget = Double.parseDouble(budgetStr);
                if (!savingsStr.isEmpty()) newSavings = Double.parseDouble(savingsStr);
            } catch (Exception e) {
                Toast.makeText(this, "Please enter valid numbers", Toast.LENGTH_SHORT).show();
                return;
            }

            if (mAuth.getCurrentUser() == null) return;

            String userId = mAuth.getCurrentUser().getUid();
            String yearlyDocId = userId + "_" + selectedYear;

            Map<String, Object> yearlyData = new HashMap<>();
            yearlyData.put("userId", userId);
            yearlyData.put("year", selectedYear);
            yearlyData.put("annualBudget", newBudget);
            yearlyData.put("annualSavingsTarget", newSavings);
            yearlyData.put("updatedAt", System.currentTimeMillis());

            db.collection("yearly_budgets")
                    .document(yearlyDocId)
                    .set(yearlyData, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(unused -> {
                        FinancialRepository.getInstance().invalidateBudgets();
                        Toast.makeText(YearlyBudgetActivity.this, "Annual budget saved!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadYearlyData();
                    })
                    .addOnFailureListener(e -> Toast.makeText(YearlyBudgetActivity.this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        dialog.show();
    }

    private String formatMoney(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return "₹" + formatter.format(amount);
    }
}
