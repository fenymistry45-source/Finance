package com.example.financeai;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CategoryBudgetsActivity extends BaseActivity {

    private ImageView btnBackCategory;
    private TextView tvCategoryMonthSubtitle;
    private TextView tvCategoryBudgetWarning;
    private Button btnSaveCategoryBudgets;
    private LinearLayout containerCategoryItems;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private final String[] categories = {
            "Food", "Travel", "Shopping", "Bills", "Petrol", "Grocery", "Other"
    };

    private final String[] monthNames = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private int selectedMonth;
    private int selectedYear;
    private double totalMonthlyBudget = 0;

    private final Map<String, Double> categoryBudgetsMap = new HashMap<>();
    private final Map<String, Double> categoryActualSpentMap = new HashMap<>();
    private final Map<String, EditText> categoryEditTextMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_budgets);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnBackCategory = findViewById(R.id.btnBackCategory);
        tvCategoryMonthSubtitle = findViewById(R.id.tvCategoryMonthSubtitle);
        tvCategoryBudgetWarning = findViewById(R.id.tvCategoryBudgetWarning);
        btnSaveCategoryBudgets = findViewById(R.id.btnSaveCategoryBudgets);
        containerCategoryItems = findViewById(R.id.containerCategoryItems);

        btnBackCategory.setOnClickListener(v -> finish());

        selectedMonth = getIntent().getIntExtra("month", Calendar.getInstance().get(Calendar.MONTH));
        selectedYear = getIntent().getIntExtra("year", Calendar.getInstance().get(Calendar.YEAR));

        tvCategoryMonthSubtitle.setText(monthNames[selectedMonth] + " " + selectedYear + " - Category Limits");

        btnSaveCategoryBudgets.setOnClickListener(v -> saveCategoryBudgetsToFirestore());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBudgetsAndTransactions();
    }

    private void loadBudgetsAndTransactions() {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String budgetDocId = userId + "_" + selectedYear + "_" + selectedMonth;

        db.collection("budgets")
                .document(budgetDocId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    categoryBudgetsMap.clear();

                    if (documentSnapshot.exists()) {
                        Double total = documentSnapshot.getDouble("totalBudget");
                        totalMonthlyBudget = total != null ? total : 0;

                        Object catObj = documentSnapshot.get("categoryBudgets");
                        if (catObj instanceof Map) {
                            Map<?, ?> rawMap = (Map<?, ?>) catObj;
                            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                                if (entry.getKey() != null && entry.getValue() != null) {
                                    try {
                                        categoryBudgetsMap.put(
                                                entry.getKey().toString(),
                                                Double.parseDouble(entry.getValue().toString())
                                        );
                                    } catch (Exception ignored) {
                                    }
                                }
                            }
                        }
                    } else {
                        totalMonthlyBudget = 0;
                    }

                    loadActualCategoryExpenses();
                })
                .addOnFailureListener(e -> loadActualCategoryExpenses());
    }

    private void loadActualCategoryExpenses() {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        categoryActualSpentMap.clear();

        for (String cat : categories) {
            categoryActualSpentMap.put(cat, 0.0);
        }

        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String type = document.getString("type");
                        if (!"expense".equalsIgnoreCase(type)) {
                            continue;
                        }

                        if (isTransactionInMonthYear(document, selectedMonth, selectedYear)) {
                            String cat = document.getString("category");
                            if (cat == null || cat.trim().isEmpty()) {
                                cat = "Other";
                            }

                            Object amtObj = document.get("amount");
                            if (amtObj != null) {
                                try {
                                    double amount = Double.parseDouble(amtObj.toString());
                                    double oldVal = categoryActualSpentMap.getOrDefault(cat, 0.0);
                                    categoryActualSpentMap.put(cat, oldVal + amount);
                                } catch (Exception ignored) {
                                }
                            }
                        }
                    }

                    renderCategoryItems();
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

    private void renderCategoryItems() {
        containerCategoryItems.removeAllViews();
        categoryEditTextMap.clear();

        for (String cat : categories) {
            double budget = categoryBudgetsMap.getOrDefault(cat, 0.0);
            double spent = categoryActualSpentMap.getOrDefault(cat, 0.0);

            LinearLayout itemCard = new LinearLayout(this);
            itemCard.setOrientation(LinearLayout.VERTICAL);
            itemCard.setBackgroundResource(R.drawable.bg_white_card);
            itemCard.setPadding(16, 16, 16, 16);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 14);
            itemCard.setLayoutParams(cardParams);

            // Row 1: Category Name & Input
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView tvCatName = new TextView(this);
            tvCatName.setText(cat);
            tvCatName.setTextSize(16);
            tvCatName.setTypeface(null, Typeface.BOLD);
            tvCatName.setTextColor(ThemeManager.getTextPrimaryColor(this));

            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            topRow.addView(tvCatName, nameParams);

            TextView tvRs = new TextView(this);
            tvRs.setText("Budget: ₹");
            tvRs.setTextSize(13);
            tvRs.setTextColor(ThemeManager.getTextSecondaryColor(this));
            topRow.addView(tvRs);

            EditText etCatBudget = new EditText(this);
            etCatBudget.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            etCatBudget.setBackgroundResource(R.drawable.bg_input);
            etCatBudget.setPadding(10, 6, 10, 6);
            etCatBudget.setTextSize(14);
            etCatBudget.setTextColor(ThemeManager.getTextPrimaryColor(this));
            etCatBudget.setHint("0");
            if (budget > 0) {
                etCatBudget.setText(String.valueOf((long) budget));
            }

            LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                    110, LinearLayout.LayoutParams.WRAP_CONTENT);
            topRow.addView(etCatBudget, inputParams);

            categoryEditTextMap.put(cat, etCatBudget);
            itemCard.addView(topRow);

            // Row 2: Spent vs Budget Progress
            LinearLayout infoRow = new LinearLayout(this);
            infoRow.setOrientation(LinearLayout.HORIZONTAL);
            infoRow.setPadding(0, 10, 0, 4);

            TextView tvSpentInfo = new TextView(this);
            tvSpentInfo.setText("Spent: " + formatMoney(spent));
            tvSpentInfo.setTextSize(12);
            tvSpentInfo.setTextColor(ThemeManager.getExpenseColor(this));

            LinearLayout.LayoutParams spentParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            infoRow.addView(tvSpentInfo, spentParams);

            double utilPct = budget > 0 ? (spent / budget) * 100 : 0;
            TextView tvUtilInfo = new TextView(this);
            tvUtilInfo.setText(String.format(Locale.getDefault(), "%.0f%% used", utilPct));
            tvUtilInfo.setTextSize(12);
            tvUtilInfo.setTextColor(ThemeManager.getTextSecondaryColor(this));
            infoRow.addView(tvUtilInfo);

            itemCard.addView(infoRow);

            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            int progress = (int) Math.round(utilPct);
            if (progress > 100) progress = 100;
            pb.setMax(100);
            pb.setProgress(progress);
            pb.setProgressTintList(android.content.res.ColorStateList.valueOf(ThemeManager.getPrimaryColor(this)));

            itemCard.addView(pb);

            containerCategoryItems.addView(itemCard);

            etCatBudget.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    validateCategoryTotalSum();
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }

        validateCategoryTotalSum();
    }

    private void validateCategoryTotalSum() {
        double categorySum = 0;
        for (EditText et : categoryEditTextMap.values()) {
            String val = et.getText().toString().trim();
            if (!val.isEmpty()) {
                try {
                    categorySum += Double.parseDouble(val);
                } catch (Exception ignored) {
                }
            }
        }

        if (totalMonthlyBudget > 0 && categorySum > totalMonthlyBudget) {
            tvCategoryBudgetWarning.setVisibility(View.VISIBLE);
        } else {
            tvCategoryBudgetWarning.setVisibility(View.GONE);
        }
    }

    private void saveCategoryBudgetsToFirestore() {
        Map<String, Double> newCategoryBudgets = new HashMap<>();

        for (Map.Entry<String, EditText> entry : categoryEditTextMap.entrySet()) {
            String cat = entry.getKey();
            String val = entry.getValue().getText().toString().trim();
            double budgetVal = 0;
            if (!val.isEmpty()) {
                try {
                    budgetVal = Double.parseDouble(val);
                } catch (Exception e) {
                    Toast.makeText(this, "Enter valid numbers for " + cat, Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            newCategoryBudgets.put(cat, budgetVal);
        }

        if (mAuth.getCurrentUser() == null) return;

        String userId = mAuth.getCurrentUser().getUid();
        String budgetDocId = userId + "_" + selectedYear + "_" + selectedMonth;

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("categoryBudgets", newCategoryBudgets);
        updateData.put("updatedAt", System.currentTimeMillis());

        db.collection("budgets")
                .document(budgetDocId)
                .set(updateData, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(unused -> Toast.makeText(CategoryBudgetsActivity.this, "Category budgets saved!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(CategoryBudgetsActivity.this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private String formatMoney(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return "₹" + formatter.format(amount);
    }
}
