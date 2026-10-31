package com.example.financeai;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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

public class BudgetPlannerActivity extends BaseActivity {

    private ImageView btnBack;
    private ImageView btnEditBudget;

    private TextView tvSelectedMonthYear;
    private TextView tvPlannedBudget;
    private TextView tvActualSpent;
    private TextView tvBudgetRemaining;
    private TextView tvBudgetUtilPercent;

    private ProgressBar progressBudgetUtil;

    private Spinner spinnerBudgetMonth;
    private Spinner spinnerBudgetYear;

    private LinearLayout cardCategoryBudgets;
    private LinearLayout cardYearlyBudget;
    private LinearLayout cardPurchasePlanner;
    private LinearLayout cardSavingsGoals;
    private LinearLayout cardAIBudgetAdvisor;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private final String[] monthNames = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private int selectedMonth;
    private int selectedYear;

    private double plannedMonthlyBudget = 0;
    private double annualSavingsTarget = 0;
    private double actualSpent = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget_planner);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnBack = findViewById(R.id.btnBack);
        btnEditBudget = findViewById(R.id.btnEditBudget);

        tvSelectedMonthYear = findViewById(R.id.tvSelectedMonthYear);
        tvPlannedBudget = findViewById(R.id.tvPlannedBudget);
        tvActualSpent = findViewById(R.id.tvActualSpent);
        tvBudgetRemaining = findViewById(R.id.tvBudgetRemaining);
        tvBudgetUtilPercent = findViewById(R.id.tvBudgetUtilPercent);

        progressBudgetUtil = findViewById(R.id.progressBudgetUtil);

        spinnerBudgetMonth = findViewById(R.id.spinnerBudgetMonth);
        spinnerBudgetYear = findViewById(R.id.spinnerBudgetYear);

        cardCategoryBudgets = findViewById(R.id.cardCategoryBudgets);
        cardYearlyBudget = findViewById(R.id.cardYearlyBudget);
        cardPurchasePlanner = findViewById(R.id.cardPurchasePlanner);
        cardSavingsGoals = findViewById(R.id.cardSavingsGoals);
        cardAIBudgetAdvisor = findViewById(R.id.cardAIBudgetAdvisor);

        btnBack.setOnClickListener(v -> finish());

        Calendar calendar = Calendar.getInstance();
        selectedMonth = calendar.get(Calendar.MONTH);
        selectedYear = calendar.get(Calendar.YEAR);

        setupSpinners();

        btnEditBudget.setOnClickListener(v -> showEditBudgetDialog());

        cardCategoryBudgets.setOnClickListener(v -> {
            Intent intent = new Intent(BudgetPlannerActivity.this, CategoryBudgetsActivity.class);
            intent.putExtra("month", selectedMonth);
            intent.putExtra("year", selectedYear);
            startActivity(intent);
        });

        cardYearlyBudget.setOnClickListener(v -> {
            Intent intent = new Intent(BudgetPlannerActivity.this, YearlyBudgetActivity.class);
            intent.putExtra("year", selectedYear);
            startActivity(intent);
        });

        cardPurchasePlanner.setOnClickListener(v -> {
            Intent intent = new Intent(BudgetPlannerActivity.this, PurchasePlannerActivity.class);
            startActivity(intent);
        });

        cardSavingsGoals.setOnClickListener(v -> {
            Intent intent = new Intent(BudgetPlannerActivity.this, SavingsGoalsActivity.class);
            startActivity(intent);
        });

        cardAIBudgetAdvisor.setOnClickListener(v -> {
            Intent intent = new Intent(BudgetPlannerActivity.this, AIBudgetAdvisorActivity.class);
            intent.putExtra("month", selectedMonth);
            intent.putExtra("year", selectedYear);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBudgetData();
    }

    private void setupSpinners() {
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                monthNames
        );
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBudgetMonth.setAdapter(monthAdapter);
        spinnerBudgetMonth.setSelection(selectedMonth);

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
        spinnerBudgetYear.setAdapter(yearAdapter);

        int yearIndex = years.indexOf(String.valueOf(selectedYear));
        if (yearIndex >= 0) {
            spinnerBudgetYear.setSelection(yearIndex);
        }

        spinnerBudgetMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = position;
                updateSubtitleAndLoad();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spinnerBudgetYear.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                try {
                    selectedYear = Integer.parseInt(years.get(position));
                    updateSubtitleAndLoad();
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateSubtitleAndLoad() {
        tvSelectedMonthYear.setText(monthNames[selectedMonth] + " " + selectedYear);
        loadBudgetData();
    }

    private void loadBudgetData() {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String budgetDocId = userId + "_" + selectedYear + "_" + selectedMonth;

        db.collection("budgets")
                .document(budgetDocId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Double budgetVal = documentSnapshot.getDouble("totalBudget");
                        Double savingsVal = documentSnapshot.getDouble("annualSavingsTarget");
                        plannedMonthlyBudget = budgetVal != null ? budgetVal : 0;
                        annualSavingsTarget = savingsVal != null ? savingsVal : 0;
                    } else {
                        plannedMonthlyBudget = 0;
                        annualSavingsTarget = 0;
                    }
                    calculateActualSpentAndRender();
                })
                .addOnFailureListener(e -> calculateActualSpentAndRender());
    }

    private void calculateActualSpentAndRender() {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    actualSpent = 0;

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String type = document.getString("type");
                        if (!"expense".equalsIgnoreCase(type)) {
                            continue;
                        }

                        if (isTransactionInMonthYear(document, selectedMonth, selectedYear)) {
                            Object amtObj = document.get("amount");
                            if (amtObj != null) {
                                try {
                                    actualSpent += Double.parseDouble(amtObj.toString());
                                } catch (Exception ignored) {
                                }
                            }
                        }
                    }

                    renderBudgetSummary();
                });
    }

    private boolean isTransactionInMonthYear(QueryDocumentSnapshot doc, int targetMonth, int targetYear) {
        String dateStr = doc.getString("date");
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                String[] parts = dateStr.trim().split("/");
                if (parts.length == 3) {
                    int month = Integer.parseInt(parts[1].trim()) - 1;
                    int year = Integer.parseInt(parts[2].trim());
                    return month == targetMonth && year == targetYear;
                }
            } catch (Exception ignored) {
            }
        }

        Long createdAt = doc.getLong("createdAt");
        if (createdAt != null && createdAt > 0) {
            Calendar txCalendar = Calendar.getInstance();
            txCalendar.setTimeInMillis(createdAt);
            return txCalendar.get(Calendar.MONTH) == targetMonth && txCalendar.get(Calendar.YEAR) == targetYear;
        }

        return false;
    }

    private void renderBudgetSummary() {
        tvPlannedBudget.setText(formatMoney(plannedMonthlyBudget));
        tvActualSpent.setText(formatMoney(actualSpent));

        double remaining = plannedMonthlyBudget - actualSpent;
        tvBudgetRemaining.setText(formatMoney(remaining));

        double utilPercent = 0;
        if (plannedMonthlyBudget > 0) {
            utilPercent = (actualSpent / plannedMonthlyBudget) * 100;
        }

        int progress = (int) Math.round(utilPercent);
        if (progress > 100) progress = 100;

        progressBudgetUtil.setProgress(progress);
        tvBudgetUtilPercent.setText(String.format(Locale.getDefault(), "%.1f%% Budget Used", utilPercent));

        // Check for budget alerts
        checkBudgetAlert(utilPercent);
    }

    private void checkBudgetAlert(double utilPercent) {
        if (utilPercent >= 100 && plannedMonthlyBudget > 0) {
            tvBudgetUtilPercent.setText(String.format(Locale.getDefault(), "⚠️ %.1f%% - Budget Exceeded!", utilPercent));
        } else if (utilPercent >= 80 && plannedMonthlyBudget > 0) {
            tvBudgetUtilPercent.setText(String.format(Locale.getDefault(), "⚠️ %.1f%% - 80%% Budget Reached!", utilPercent));
        }
    }

    private void showEditBudgetDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_edit_monthly_budget);

        TextView tvDialogMonthYear = dialog.findViewById(R.id.tvDialogMonthYear);
        EditText etDialogMonthlyBudget = dialog.findViewById(R.id.etDialogMonthlyBudget);
        EditText etDialogAnnualSavingsTarget = dialog.findViewById(R.id.etDialogAnnualSavingsTarget);
        Button btnCancel = dialog.findViewById(R.id.btnCancelBudgetDialog);
        Button btnSave = dialog.findViewById(R.id.btnSaveBudgetDialog);

        tvDialogMonthYear.setText(monthNames[selectedMonth] + " " + selectedYear);

        if (plannedMonthlyBudget > 0) {
            etDialogMonthlyBudget.setText(String.valueOf((long) plannedMonthlyBudget));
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
                Toast.makeText(this, "Please enter valid amounts", Toast.LENGTH_SHORT).show();
                return;
            }

            if (mAuth.getCurrentUser() == null) return;

            String userId = mAuth.getCurrentUser().getUid();
            String budgetDocId = userId + "_" + selectedYear + "_" + selectedMonth;

            Map<String, Object> budgetData = new HashMap<>();
            budgetData.put("userId", userId);
            budgetData.put("month", selectedMonth);
            budgetData.put("year", selectedYear);
            budgetData.put("totalBudget", newBudget);
            budgetData.put("annualSavingsTarget", newSavings);
            budgetData.put("updatedAt", System.currentTimeMillis());

            db.collection("budgets")
                    .document(budgetDocId)
                    .set(budgetData, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(BudgetPlannerActivity.this, "Budget saved successfully!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadBudgetData();
                    })
                    .addOnFailureListener(e -> Toast.makeText(BudgetPlannerActivity.this, "Failed to save budget: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        dialog.show();
    }

    private String formatMoney(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return "₹" + formatter.format(amount);
    }
}
