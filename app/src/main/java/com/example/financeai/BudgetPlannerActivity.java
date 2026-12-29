package com.example.financeai;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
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

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BudgetPlannerActivity extends BaseActivity {

    private ImageView btnBack;
    private TextView tvSyncStatus;
    private Spinner spinnerBudgetMonth;
    private Spinner spinnerBudgetYear;

    // 5 Main Tabs
    private TextView tabOverview;
    private TextView tabBudget;
    private TextView tabGoals;
    private TextView tabPurchase;
    private TextView tabAIAdvisor;

    // 5 Sections
    private LinearLayout layoutSectionOverview;
    private LinearLayout layoutSectionBudget;
    private LinearLayout layoutSectionGoals;
    private LinearLayout layoutSectionPurchase;
    private LinearLayout layoutSectionAI;

    // Overview Section Views
    private TextView tvPlannedBudget;
    private TextView tvActualSpent;
    private TextView tvBudgetRemaining;
    private TextView tvBudgetUtilPercent;
    private ProgressBar progressBudgetUtil;
    private LinearLayout containerOverviewCategories;
    private LinearLayout containerOverviewPurchases;
    private TextView tvOverviewAiInsights;

    // Budget Sub-sections (Monthly, Yearly, Category)
    private TextView btnSubMonthly;
    private TextView btnSubYearly;
    private TextView btnSubCategory;

    private LinearLayout containerSubMonthly;
    private LinearLayout containerSubYearly;
    private LinearLayout containerSubCategory;

    private Button btnEditMonthlyLimit;
    private LinearLayout containerMonthlyCategoryList;

    // Yearly Sub-section
    private TextView tvAnnualBudget;
    private TextView tvAnnualSpent;
    private TextView tvAnnualSavingsTarget;
    private BarChart yearlyBarChart;
    private Button btnSetAnnualBudget;

    // Category Sub-section
    private TextView tvCategoryBudgetWarning;
    private LinearLayout containerCategoryBudgetItems;
    private Button btnSaveCategoryBudgets;

    // Goals Section
    private Button btnAddSavingsGoal;
    private LinearLayout containerSectionGoals;

    // Purchase Section
    private Button btnAddPurchasePlan;
    private Button btnOpenEmiCalc;
    private LinearLayout containerSectionPurchases;

    // AI Advisor Section
    private Button btnAnalyseSpendingAI;
    private TextView tvAIMonthlyHealth;
    private TextView tvAIMonthEndPrediction;
    private Spinner spinnerAIPurchasePlans;
    private TextView tvAIPurchaseAdvice;
    private TextView tvAISmartSuggestions;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FinancialRepository repository;

    private final String[] monthNames = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private final String[] monthShortNames = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private final String[] categories = {
            "Food", "Travel", "Shopping", "Bills", "Petrol", "Grocery", "Other"
    };

    private int selectedMonth;
    private int selectedYear;

    private double plannedMonthlyBudget = 0;
    private double annualSavingsTarget = 0;
    private double actualSpent = 0;
    private double totalIncome = 0;

    private double annualBudget = 0;
    private final double[] yearlyActualExpenses = new double[12];

    private final Map<String, Double> categoryBudgetsMap = new HashMap<>();
    private final Map<String, Double> categoryActualSpentMap = new HashMap<>();
    private final Map<String, EditText> categoryEditTextMap = new HashMap<>();

    private final List<QueryDocumentSnapshot> purchasePlanDocs = new ArrayList<>();
    private final List<QueryDocumentSnapshot> savingsGoalDocs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget_planner);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        repository = FinancialRepository.getInstance();

        btnBack = findViewById(R.id.btnBack);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        spinnerBudgetMonth = findViewById(R.id.spinnerBudgetMonth);
        spinnerBudgetYear = findViewById(R.id.spinnerBudgetYear);

        // Main Tabs
        tabOverview = findViewById(R.id.tabOverview);
        tabBudget = findViewById(R.id.tabBudget);
        tabGoals = findViewById(R.id.tabGoals);
        tabPurchase = findViewById(R.id.tabPurchase);
        tabAIAdvisor = findViewById(R.id.tabAIAdvisor);

        // Sections
        layoutSectionOverview = findViewById(R.id.layoutSectionOverview);
        layoutSectionBudget = findViewById(R.id.layoutSectionBudget);
        layoutSectionGoals = findViewById(R.id.layoutSectionGoals);
        layoutSectionPurchase = findViewById(R.id.layoutSectionPurchase);
        layoutSectionAI = findViewById(R.id.layoutSectionAI);

        // Overview
        tvPlannedBudget = findViewById(R.id.tvPlannedBudget);
        tvActualSpent = findViewById(R.id.tvActualSpent);
        tvBudgetRemaining = findViewById(R.id.tvBudgetRemaining);
        tvBudgetUtilPercent = findViewById(R.id.tvBudgetUtilPercent);
        progressBudgetUtil = findViewById(R.id.progressBudgetUtil);
        containerOverviewCategories = findViewById(R.id.containerOverviewCategories);
        containerOverviewPurchases = findViewById(R.id.containerOverviewPurchases);
        tvOverviewAiInsights = findViewById(R.id.tvOverviewAiInsights);

        // Budget Sub-sections
        btnSubMonthly = findViewById(R.id.btnSubMonthly);
        btnSubYearly = findViewById(R.id.btnSubYearly);
        btnSubCategory = findViewById(R.id.btnSubCategory);

        containerSubMonthly = findViewById(R.id.containerSubMonthly);
        containerSubYearly = findViewById(R.id.containerSubYearly);
        containerSubCategory = findViewById(R.id.containerSubCategory);

        btnEditMonthlyLimit = findViewById(R.id.btnEditMonthlyLimit);
        containerMonthlyCategoryList = findViewById(R.id.containerMonthlyCategoryList);

        // Yearly Sub-section
        tvAnnualBudget = findViewById(R.id.tvAnnualBudget);
        tvAnnualSpent = findViewById(R.id.tvAnnualSpent);
        tvAnnualSavingsTarget = findViewById(R.id.tvAnnualSavingsTarget);
        yearlyBarChart = findViewById(R.id.yearlyBarChart);
        btnSetAnnualBudget = findViewById(R.id.btnSetAnnualBudget);

        // Category Sub-section
        tvCategoryBudgetWarning = findViewById(R.id.tvCategoryBudgetWarning);
        containerCategoryBudgetItems = findViewById(R.id.containerCategoryBudgetItems);
        btnSaveCategoryBudgets = findViewById(R.id.btnSaveCategoryBudgets);

        // Goals
        btnAddSavingsGoal = findViewById(R.id.btnAddSavingsGoal);
        containerSectionGoals = findViewById(R.id.containerSectionGoals);

        // Purchase
        btnAddPurchasePlan = findViewById(R.id.btnAddPurchasePlan);
        btnOpenEmiCalc = findViewById(R.id.btnOpenEmiCalc);
        containerSectionPurchases = findViewById(R.id.containerSectionPurchases);

        // AI
        btnAnalyseSpendingAI = findViewById(R.id.btnAnalyseSpendingAI);
        tvAIMonthlyHealth = findViewById(R.id.tvAIMonthlyHealth);
        tvAIMonthEndPrediction = findViewById(R.id.tvAIMonthEndPrediction);
        spinnerAIPurchasePlans = findViewById(R.id.spinnerAIPurchasePlans);
        tvAIPurchaseAdvice = findViewById(R.id.tvAIPurchaseAdvice);
        tvAISmartSuggestions = findViewById(R.id.tvAISmartSuggestions);

        btnBack.setOnClickListener(v -> finish());

        Calendar calendar = Calendar.getInstance();
        selectedMonth = calendar.get(Calendar.MONTH);
        selectedYear = calendar.get(Calendar.YEAR);

        setupSpinners();
        setupNavigationTabs();
        setupBudgetSubTabs();

        btnEditMonthlyLimit.setOnClickListener(v -> showEditBudgetDialog());
        btnSetAnnualBudget.setOnClickListener(v -> showSetAnnualBudgetDialog());
        btnSaveCategoryBudgets.setOnClickListener(v -> saveCategoryBudgetsToFirestore());
        btnAddSavingsGoal.setOnClickListener(v -> showAddOrEditGoalDialog(null));
        btnAddPurchasePlan.setOnClickListener(v -> showAddOrEditPurchaseDialog(null));
        btnOpenEmiCalc.setOnClickListener(v -> showEmiCalculatorDialog());
        btnAnalyseSpendingAI.setOnClickListener(v -> runCompleteAIAnalysis());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAllPlannerData(false);
    }

    private void setupSpinners() {
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, monthNames);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBudgetMonth.setAdapter(monthAdapter);
        spinnerBudgetMonth.setSelection(selectedMonth);

        List<String> years = new ArrayList<>();
        int currentYr = Calendar.getInstance().get(Calendar.YEAR);
        for (int yr = currentYr - 3; yr <= currentYr + 5; yr++) {
            years.add(String.valueOf(yr));
        }

        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, years);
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
                loadAllPlannerData(false);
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
                    loadAllPlannerData(false);
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupNavigationTabs() {
        tabOverview.setOnClickListener(v -> selectMainTab("overview"));
        tabBudget.setOnClickListener(v -> selectMainTab("budget"));
        tabGoals.setOnClickListener(v -> selectMainTab("goals"));
        tabPurchase.setOnClickListener(v -> selectMainTab("purchase"));
        tabAIAdvisor.setOnClickListener(v -> selectMainTab("ai"));

        selectMainTab("overview");
    }

    private void selectMainTab(String tab) {
        layoutSectionOverview.setVisibility(View.GONE);
        layoutSectionBudget.setVisibility(View.GONE);
        layoutSectionGoals.setVisibility(View.GONE);
        layoutSectionPurchase.setVisibility(View.GONE);
        layoutSectionAI.setVisibility(View.GONE);

        tabOverview.setBackgroundResource(R.drawable.bg_report_tab_unselected);
        tabBudget.setBackgroundResource(R.drawable.bg_report_tab_unselected);
        tabGoals.setBackgroundResource(R.drawable.bg_report_tab_unselected);
        tabPurchase.setBackgroundResource(R.drawable.bg_report_tab_unselected);
        tabAIAdvisor.setBackgroundResource(R.drawable.bg_report_tab_unselected);

        int textSec = ThemeManager.getTextSecondaryColor(this);
        tabOverview.setTextColor(textSec);
        tabBudget.setTextColor(textSec);
        tabGoals.setTextColor(textSec);
        tabPurchase.setTextColor(textSec);
        tabAIAdvisor.setTextColor(textSec);

        TextView selectedTab;
        switch (tab) {
            case "budget":
                selectedTab = tabBudget;
                layoutSectionBudget.setVisibility(View.VISIBLE);
                break;
            case "goals":
                selectedTab = tabGoals;
                layoutSectionGoals.setVisibility(View.VISIBLE);
                break;
            case "purchase":
                selectedTab = tabPurchase;
                layoutSectionPurchase.setVisibility(View.VISIBLE);
                break;
            case "ai":
                selectedTab = tabAIAdvisor;
                layoutSectionAI.setVisibility(View.VISIBLE);
                break;
            case "overview":
            default:
                selectedTab = tabOverview;
                layoutSectionOverview.setVisibility(View.VISIBLE);
                break;
        }

        selectedTab.setBackgroundResource(R.drawable.bg_report_tab_selected);
        selectedTab.setTextColor(ThemeManager.getButtonTextColor(this));
    }

    private void setupBudgetSubTabs() {
        btnSubMonthly.setOnClickListener(v -> selectBudgetSubTab("monthly"));
        btnSubYearly.setOnClickListener(v -> selectBudgetSubTab("yearly"));
        btnSubCategory.setOnClickListener(v -> selectBudgetSubTab("category"));

        selectBudgetSubTab("monthly");
    }

    private void selectBudgetSubTab(String sub) {
        containerSubMonthly.setVisibility(View.GONE);
        containerSubYearly.setVisibility(View.GONE);
        containerSubCategory.setVisibility(View.GONE);

        btnSubMonthly.setBackgroundResource(R.drawable.bg_transaction_unselected);
        btnSubYearly.setBackgroundResource(R.drawable.bg_transaction_unselected);
        btnSubCategory.setBackgroundResource(R.drawable.bg_transaction_unselected);

        int textSec = ThemeManager.getTextSecondaryColor(this);
        btnSubMonthly.setTextColor(textSec);
        btnSubYearly.setTextColor(textSec);
        btnSubCategory.setTextColor(textSec);

        TextView selectedSub;
        switch (sub) {
            case "yearly":
                selectedSub = btnSubYearly;
                containerSubYearly.setVisibility(View.VISIBLE);
                break;
            case "category":
                selectedSub = btnSubCategory;
                containerSubCategory.setVisibility(View.VISIBLE);
                break;
            case "monthly":
            default:
                selectedSub = btnSubMonthly;
                containerSubMonthly.setVisibility(View.VISIBLE);
                break;
        }

        selectedSub.setBackgroundResource(R.drawable.bg_transaction_selected);
        selectedSub.setTextColor(ThemeManager.getPrimaryColor(this));
    }

    private void loadAllPlannerData(boolean forceRefresh) {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        // Fast Cache-First Loads
        repository.getMonthlyBudget(userId, selectedYear, selectedMonth, forceRefresh, (doc, isFromCache) -> {
            updateSyncStatus(isFromCache);
            categoryBudgetsMap.clear();
            if (doc != null && doc.exists()) {
                Double b = doc.getDouble("totalBudget");
                Double s = doc.getDouble("annualSavingsTarget");
                plannedMonthlyBudget = b != null ? b : 0;
                annualSavingsTarget = s != null ? s : 0;

                Object catObj = doc.get("categoryBudgets");
                if (catObj instanceof Map) {
                    Map<?, ?> rawMap = (Map<?, ?>) catObj;
                    for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                        if (entry.getKey() != null && entry.getValue() != null) {
                            try {
                                categoryBudgetsMap.put(entry.getKey().toString(), Double.parseDouble(entry.getValue().toString()));
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }
            } else {
                plannedMonthlyBudget = 0;
                annualSavingsTarget = 0;
            }

            loadTransactionsData(userId, forceRefresh);
        });

        repository.getPurchasePlans(userId, forceRefresh, (list, isFromCache) -> {
            purchasePlanDocs.clear();
            if (list != null) purchasePlanDocs.addAll(list);
            renderPurchasePlansUI();
        });

        repository.getSavingsGoals(userId, forceRefresh, (list, isFromCache) -> {
            savingsGoalDocs.clear();
            if (list != null) savingsGoalDocs.addAll(list);
            renderSavingsGoalsUI();
        });
    }

    private void loadTransactionsData(String userId, boolean forceRefresh) {
        repository.getTransactions(userId, forceRefresh, (list, isFromCache) -> {
            updateSyncStatus(isFromCache);
            java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
                actualSpent = 0;
                totalIncome = 0;

                for (int i = 0; i < 12; i++) yearlyActualExpenses[i] = 0;
                categoryActualSpentMap.clear();
                for (String cat : categories) categoryActualSpentMap.put(cat, 0.0);

                if (list != null) {
                    for (QueryDocumentSnapshot doc : list) {
                        String type = doc.getString("type");
                        Object amtObj = doc.get("amount");
                        if (amtObj == null || type == null) continue;

                        double amt = 0;
                        try {
                            amt = Double.parseDouble(amtObj.toString());
                        } catch (Exception ignored) {
                        }

                        if (isTransactionInMonthYear(doc, selectedMonth, selectedYear)) {
                            if ("income".equalsIgnoreCase(type)) {
                                totalIncome += amt;
                            } else if ("expense".equalsIgnoreCase(type)) {
                                actualSpent += amt;
                                String cat = doc.getString("category");
                                if (cat == null || cat.trim().isEmpty()) cat = "Other";
                                double oldVal = categoryActualSpentMap.getOrDefault(cat, 0.0);
                                categoryActualSpentMap.put(cat, oldVal + amt);
                            }
                        }

                        int txMonth = getTransactionMonthForYear(doc, selectedYear);
                        if ("expense".equalsIgnoreCase(type) && txMonth >= 0 && txMonth < 12) {
                            yearlyActualExpenses[txMonth] += amt;
                        }
                    }
                }

                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    renderOverviewSummary();
                    renderCategoryBudgetsUI();
                    renderYearlyBudgetUI();
                    setupAIPurchaseSpinner();
                });
            });
        });
    }

    private void updateSyncStatus(boolean isFromCache) {
        if (tvSyncStatus != null) {
            tvSyncStatus.setText(isFromCache ? "⚡ Cached Data" : "✓ Synced");
        }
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

    private int getTransactionMonthForYear(QueryDocumentSnapshot doc, int targetYear) {
        String dateStr = doc.getString("date");
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                String[] parts = dateStr.trim().split("/");
                if (parts.length == 3) {
                    int month = Integer.parseInt(parts[1].trim()) - 1;
                    int year = Integer.parseInt(parts[2].trim());
                    if (year == targetYear && month >= 0 && month < 12) return month;
                }
            } catch (Exception ignored) {
            }
        }

        Long createdAt = doc.getLong("createdAt");
        if (createdAt != null && createdAt > 0) {
            Calendar txCalendar = Calendar.getInstance();
            txCalendar.setTimeInMillis(createdAt);
            if (txCalendar.get(Calendar.YEAR) == targetYear) return txCalendar.get(Calendar.MONTH);
        }

        return -1;
    }

    private void renderOverviewSummary() {
        tvPlannedBudget.setText(formatMoney(plannedMonthlyBudget));
        tvActualSpent.setText(formatMoney(actualSpent));

        double remaining = plannedMonthlyBudget - actualSpent;
        tvBudgetRemaining.setText(formatMoney(remaining));

        double utilPercent = plannedMonthlyBudget > 0 ? (actualSpent / plannedMonthlyBudget) * 100 : 0;
        int progress = (int) Math.round(utilPercent);
        if (progress > 100) progress = 100;

        progressBudgetUtil.setProgress(progress);
        tvBudgetUtilPercent.setText(String.format(Locale.getDefault(), "%.1f%% Budget Used", utilPercent));

        // Render Category Breakdown for Overview
        containerOverviewCategories.removeAllViews();
        for (String cat : categories) {
            double spent = categoryActualSpentMap.getOrDefault(cat, 0.0);
            double limit = categoryBudgetsMap.getOrDefault(cat, 0.0);

            if (spent > 0 || limit > 0) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, 8, 0, 8);

                TextView tvCat = new TextView(this);
                tvCat.setText(cat);
                tvCat.setTextSize(14);
                tvCat.setTextColor(ThemeManager.getTextPrimaryColor(this));

                LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
                row.addView(tvCat, p1);

                TextView tvAmt = new TextView(this);
                tvAmt.setText(formatMoney(spent) + (limit > 0 ? " / " + formatMoney(limit) : ""));
                tvAmt.setTextSize(13);
                tvAmt.setTextColor(spent > limit && limit > 0 ? ThemeManager.getExpenseColor(this) : ThemeManager.getTextSecondaryColor(this));
                row.addView(tvAmt);

                containerOverviewCategories.addView(row);
            }
        }

        if (containerOverviewCategories.getChildCount() == 0) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("No category expenses logged for " + monthNames[selectedMonth]);
            emptyTv.setTextSize(13);
            emptyTv.setTextColor(ThemeManager.getTextSecondaryColor(this));
            containerOverviewCategories.addView(emptyTv);
        }

        // Overview Quick AI
        StringBuilder aiSb = new StringBuilder();
        if (plannedMonthlyBudget > 0 && utilPercent >= 100) {
            aiSb.append("🚨 Monthly budget limit exceeded by ").append(formatMoney(actualSpent - plannedMonthlyBudget)).append("!");
        } else if (plannedMonthlyBudget > 0 && utilPercent >= 80) {
            aiSb.append("⚠️ You have used ").append((int) Math.round(utilPercent)).append("% of your monthly budget. Watch spending!");
        } else {
            aiSb.append("✅ Healthy spending level. Remaining budget: ").append(formatMoney(remaining)).append(".");
        }
        tvOverviewAiInsights.setText(aiSb.toString());
    }

    private void renderCategoryBudgetsUI() {
        containerMonthlyCategoryList.removeAllViews();
        containerCategoryBudgetItems.removeAllViews();
        categoryEditTextMap.clear();

        for (String cat : categories) {
            double budget = categoryBudgetsMap.getOrDefault(cat, 0.0);
            double spent = categoryActualSpentMap.getOrDefault(cat, 0.0);

            // Monthly Category Item
            LinearLayout row1 = new LinearLayout(this);
            row1.setOrientation(LinearLayout.HORIZONTAL);
            row1.setPadding(0, 8, 0, 8);

            TextView t1 = new TextView(this);
            t1.setText(cat);
            t1.setTextSize(14);
            t1.setTextColor(ThemeManager.getTextPrimaryColor(this));
            row1.addView(t1, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            TextView t2 = new TextView(this);
            t2.setText(formatMoney(spent) + (budget > 0 ? " / " + formatMoney(budget) : ""));
            t2.setTextSize(13);
            t2.setTextColor(ThemeManager.getTextSecondaryColor(this));
            row1.addView(t2);

            containerMonthlyCategoryList.addView(row1);

            // Category Edit Item for Category Tab
            LinearLayout itemCard = new LinearLayout(this);
            itemCard.setOrientation(LinearLayout.VERTICAL);
            itemCard.setBackgroundResource(R.drawable.bg_white_card);
            itemCard.setPadding(14, 14, 14, 14);

            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, 0, 0, 10);
            itemCard.setLayoutParams(p);

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvCatName = new TextView(this);
            tvCatName.setText(cat);
            tvCatName.setTextSize(15);
            tvCatName.setTypeface(null, Typeface.BOLD);
            tvCatName.setTextColor(ThemeManager.getTextPrimaryColor(this));
            topRow.addView(tvCatName, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            EditText etCatBudget = new EditText(this);
            etCatBudget.setBackgroundResource(R.drawable.bg_input);
            etCatBudget.setPadding(10, 6, 10, 6);
            etCatBudget.setTextSize(14);
            etCatBudget.setTextColor(ThemeManager.getTextPrimaryColor(this));
            etCatBudget.setHint("0");
            if (budget > 0) etCatBudget.setText(String.valueOf((long) budget));

            topRow.addView(etCatBudget, new LinearLayout.LayoutParams(110, LinearLayout.LayoutParams.WRAP_CONTENT));
            categoryEditTextMap.put(cat, etCatBudget);
            itemCard.addView(topRow);

            containerCategoryBudgetItems.addView(itemCard);
        }
    }

    private void renderYearlyBudgetUI() {
        double totalActualSpent = 0;
        for (double v : yearlyActualExpenses) totalActualSpent += v;

        tvAnnualBudget.setText("Annual Budget: " + formatMoney(annualBudget));
        tvAnnualSpent.setText("Annual Spent: " + formatMoney(totalActualSpent));
        tvAnnualSavingsTarget.setText("Savings Target: " + formatMoney(annualSavingsTarget));

        ArrayList<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            entries.add(new BarEntry(i, (float) yearlyActualExpenses[i]));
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

    private void renderSavingsGoalsUI() {
        containerSectionGoals.removeAllViews();
        if (savingsGoalDocs.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("No savings goals created yet.\nTap '+ Add New Savings Goal' to set goals.");
            emptyTv.setTextSize(13);
            emptyTv.setTextColor(ThemeManager.getTextSecondaryColor(this));
            emptyTv.setPadding(10, 20, 10, 20);
            containerSectionGoals.addView(emptyTv);
            return;
        }

        for (QueryDocumentSnapshot doc : savingsGoalDocs) {
            String title = doc.getString("title");
            double target = doc.getDouble("targetAmount") != null ? doc.getDouble("targetAmount") : 0;
            double saved = doc.getDouble("savedAmount") != null ? doc.getDouble("savedAmount") : 0;
            double pct = target > 0 ? (saved / target) * 100 : 0;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_white_card);
            card.setPadding(14, 14, 14, 14);

            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, 0, 0, 10);
            card.setLayoutParams(p);

            TextView tv = new TextView(this);
            tv.setText(title + " - " + formatMoney(saved) + " / " + formatMoney(target));
            tv.setTextSize(15);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(ThemeManager.getTextPrimaryColor(this));
            card.addView(tv);

            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(100);
            pb.setProgress((int) Math.round(pct > 100 ? 100 : pct));
            pb.setProgressTintList(android.content.res.ColorStateList.valueOf(ThemeManager.getPrimaryColor(this)));
            card.addView(pb);

            containerSectionGoals.addView(card);
        }
    }

    private void renderPurchasePlansUI() {
        containerSectionPurchases.removeAllViews();
        containerOverviewPurchases.removeAllViews();

        if (purchasePlanDocs.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("No purchase plans created yet.");
            emptyTv.setTextSize(13);
            emptyTv.setTextColor(ThemeManager.getTextSecondaryColor(this));
            containerSectionPurchases.addView(emptyTv);

            TextView emptyOverview = new TextView(this);
            emptyOverview.setText("No planned purchases.");
            emptyOverview.setTextSize(13);
            emptyOverview.setTextColor(ThemeManager.getTextSecondaryColor(this));
            containerOverviewPurchases.addView(emptyOverview);
            return;
        }

        for (QueryDocumentSnapshot doc : purchasePlanDocs) {
            String name = doc.getString("purchaseName");
            double price = doc.getDouble("estimatedPrice") != null ? doc.getDouble("estimatedPrice") : 0;
            double saved = doc.getDouble("currentSavedAmount") != null ? doc.getDouble("currentSavedAmount") : 0;
            double pct = price > 0 ? (saved / price) * 100 : 0;

            // Purchase Section Card
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_white_card);
            card.setPadding(14, 14, 14, 14);

            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, 0, 0, 10);
            card.setLayoutParams(p);

            TextView tv = new TextView(this);
            tv.setText(name + " - " + formatMoney(price) + " (Saved: " + formatMoney(saved) + ")");
            tv.setTextSize(15);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(ThemeManager.getTextPrimaryColor(this));
            card.addView(tv);

            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(100);
            pb.setProgress((int) Math.round(pct > 100 ? 100 : pct));
            pb.setProgressTintList(android.content.res.ColorStateList.valueOf(ThemeManager.getPrimaryColor(this)));
            card.addView(pb);

            containerSectionPurchases.addView(card);

            // Overview Summary
            TextView ovTv = new TextView(this);
            ovTv.setText("• " + name + ": " + formatMoney(saved) + " / " + formatMoney(price) + " (" + (int) Math.round(pct) + "%)");
            ovTv.setTextSize(13);
            ovTv.setTextColor(ThemeManager.getTextPrimaryColor(this));
            containerOverviewPurchases.addView(ovTv);
        }
    }

    private void setupAIPurchaseSpinner() {
        List<String> names = new ArrayList<>();
        names.add("-- Select Purchase Plan --");

        for (QueryDocumentSnapshot doc : purchasePlanDocs) {
            String name = doc.getString("purchaseName");
            Double price = doc.getDouble("estimatedPrice");
            names.add((name != null ? name : "Purchase") + " (" + formatMoney(price != null ? price : 0) + ")");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAIPurchasePlans.setAdapter(adapter);

        spinnerAIPurchasePlans.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0 && position - 1 < purchasePlanDocs.size()) {
                    evaluatePurchaseAffordability(purchasePlanDocs.get(position - 1));
                } else {
                    tvAIPurchaseAdvice.setText("Select a planned purchase above to receive AI affordability advice.");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void runCompleteAIAnalysis() {
        analyzeMonthlyHealth();
        analyzeMonthEndPrediction();
        analyzeSmartSuggestions();
        Toast.makeText(this, "AI Budget Analysis updated!", Toast.LENGTH_SHORT).show();
    }

    private void analyzeMonthlyHealth() {
        StringBuilder sb = new StringBuilder();
        double savings = totalIncome - actualSpent;

        if (totalIncome == 0 && actualSpent == 0) {
            sb.append("ℹ️ No transactions recorded yet for this month.");
            tvAIMonthlyHealth.setText(sb.toString());
            return;
        }

        double utilPct = plannedMonthlyBudget > 0 ? (actualSpent / plannedMonthlyBudget) * 100 : 0;

        if (actualSpent > totalIncome && totalIncome > 0) {
            sb.append("⚠️ CRITICAL OVERSPENDING ALERT: Expenses (")
                    .append(formatMoney(actualSpent))
                    .append(") exceed monthly income (")
                    .append(formatMoney(totalIncome))
                    .append(")!");
        } else if (plannedMonthlyBudget > 0 && actualSpent > plannedMonthlyBudget) {
            sb.append("⚠️ BUDGET EXCEEDED: Spent ")
                    .append(String.format(Locale.getDefault(), "%.1f%%", utilPct))
                    .append(" of planned budget.");
        } else {
            sb.append("✅ HEALTHY STATUS: Spending is within limits. Net Savings: ").append(formatMoney(savings)).append(".");
        }

        tvAIMonthlyHealth.setText(sb.toString());
    }

    private void analyzeMonthEndPrediction() {
        Calendar cal = Calendar.getInstance();
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        if (day <= 0) day = 1;
        double avgDaily = actualSpent / day;
        double projected = avgDaily * totalDays;

        StringBuilder sb = new StringBuilder();
        sb.append("📅 Daily Avg: ").append(formatMoney(avgDaily)).append(" | Projected Month-End: ").append(formatMoney(projected));
        if (plannedMonthlyBudget > 0) {
            if (projected > plannedMonthlyBudget) {
                sb.append("\n🚨 Projected to exceed budget by ").append(formatMoney(projected - plannedMonthlyBudget));
            } else {
                sb.append("\n🎉 On track to stay within budget!");
            }
        }
        tvAIMonthEndPrediction.setText(sb.toString());
    }

    private void evaluatePurchaseAffordability(QueryDocumentSnapshot planDoc) {
        String name = planDoc.getString("purchaseName");
        Double priceObj = planDoc.getDouble("estimatedPrice");
        Double savedObj = planDoc.getDouble("currentSavedAmount");
        Double dpObj = planDoc.getDouble("downPayment");
        Double monthlySavingObj = planDoc.getDouble("monthlySavingCapacity");

        double price = priceObj != null ? priceObj : 0;
        double saved = savedObj != null ? savedObj : 0;
        double downPayment = dpObj != null ? dpObj : 0;
        double monthlySaving = monthlySavingObj != null ? monthlySavingObj : 0;

        double remainingNeeded = price - saved;
        if (remainingNeeded < 0) remainingNeeded = 0;

        StringBuilder sb = new StringBuilder();
        sb.append("🤖 Purchase Evaluation for '").append(name != null ? name : "Item").append("':\n");

        if (saved >= price) {
            sb.append("🎉 Fully affordable now with saved funds!");
        } else {
            double netSurplus = Math.max(0, totalIncome - actualSpent);
            double effectiveRate = Math.max(monthlySaving, netSurplus);

            if (effectiveRate > 0) {
                int months = (int) Math.ceil(remainingNeeded / effectiveRate);
                sb.append("⏳ Target Reachable in ~").append(months).append(" months at ").append(formatMoney(effectiveRate)).append("/month saving rate.");
            } else {
                sb.append("⚠️ Reduce monthly expenses to build a savings capacity for this goal.");
            }
        }

        tvAIPurchaseAdvice.setText(sb.toString());
    }

    private void analyzeSmartSuggestions() {
        StringBuilder sb = new StringBuilder();
        if (totalIncome <= 0) {
            sb.append("💡 Add monthly income to calculate 50/30/20 budget allocations.");
            tvAISmartSuggestions.setText(sb.toString());
            return;
        }

        double needs = totalIncome * 0.50;
        double wants = totalIncome * 0.30;
        double savings = totalIncome * 0.20;

        sb.append("📊 50/30/20 Smart Rule for Income ").append(formatMoney(totalIncome)).append(":\n")
                .append("• Needs (50%): ").append(formatMoney(needs)).append("\n")
                .append("• Wants (30%): ").append(formatMoney(wants)).append("\n")
                .append("• Savings (20%): ").append(formatMoney(savings));

        tvAISmartSuggestions.setText(sb.toString());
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
        if (plannedMonthlyBudget > 0) etDialogMonthlyBudget.setText(String.valueOf((long) plannedMonthlyBudget));
        if (annualSavingsTarget > 0) etDialogAnnualSavingsTarget.setText(String.valueOf((long) annualSavingsTarget));

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String budgetStr = etDialogMonthlyBudget.getText().toString().trim();
            String savingsStr = etDialogAnnualSavingsTarget.getText().toString().trim();

            double newBudget = !budgetStr.isEmpty() ? Double.parseDouble(budgetStr) : 0;
            double newSavings = !savingsStr.isEmpty() ? Double.parseDouble(savingsStr) : 0;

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

            db.collection("budgets").document(budgetDocId).set(budgetData, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(unused -> {
                        repository.invalidateBudgets();
                        Toast.makeText(BudgetPlannerActivity.this, "Budget updated!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadAllPlannerData(true);
                    });
        });

        dialog.show();
    }

    private void showSetAnnualBudgetDialog() {
        showEditBudgetDialog();
    }

    private void saveCategoryBudgetsToFirestore() {
        Map<String, Double> newCategoryBudgets = new HashMap<>();
        for (Map.Entry<String, EditText> entry : categoryEditTextMap.entrySet()) {
            String val = entry.getValue().getText().toString().trim();
            double b = !val.isEmpty() ? Double.parseDouble(val) : 0;
            newCategoryBudgets.put(entry.getKey(), b);
        }

        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();
        String budgetDocId = userId + "_" + selectedYear + "_" + selectedMonth;

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("categoryBudgets", newCategoryBudgets);
        updateData.put("updatedAt", System.currentTimeMillis());

        db.collection("budgets").document(budgetDocId).set(updateData, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    repository.invalidateBudgets();
                    Toast.makeText(BudgetPlannerActivity.this, "Category budgets saved!", Toast.LENGTH_SHORT).show();
                    loadAllPlannerData(true);
                });
    }

    private void showAddOrEditGoalDialog(QueryDocumentSnapshot existingDoc) {
        startActivity(new Intent(this, SavingsGoalsActivity.class));
    }

    private void showAddOrEditPurchaseDialog(QueryDocumentSnapshot existingDoc) {
        startActivity(new Intent(this, PurchasePlannerActivity.class));
    }

    private void showEmiCalculatorDialog() {
        startActivity(new Intent(this, PurchasePlannerActivity.class));
    }

    private String formatMoney(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return "₹" + formatter.format(amount);
    }
}
