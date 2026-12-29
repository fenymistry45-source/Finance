package com.example.financeai;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.auth.FirebaseAuth;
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
import java.util.TreeMap;
import java.util.concurrent.Executors;

public class ReportsActivity extends BaseActivity {

    FirebaseAuth mAuth;
    FirebaseFirestore db;

    Spinner spinnerMonth;

    TextView tvTotalIncome;
    TextView tvTotalExpense;
    TextView tvSavings;

    TextView tvNoCategory;
    TextView tvNoTransactions;

    LinearLayout categoryContainer;
    LinearLayout transactionContainer;

    BarChart barChart;
    PieChart pieChart;
    LineChart lineChart;
    BarChart compareChart;
    TextView tvChartTitle;
    TextView tabCategory;
    TextView tabMonthly;
    TextView tabDaily;
    TextView tabCompare;

    private final List<QueryDocumentSnapshot> allTransactions = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final String[] monthNames = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private int selectedMonth;
    private int selectedYear;
    private String currentActiveTab = "category";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_reports);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        spinnerMonth = findViewById(R.id.spinnerMonth);

        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpense = findViewById(R.id.tvTotalExpense);
        tvSavings = findViewById(R.id.tvSavings);

        tvNoCategory = findViewById(R.id.tvNoCategory);
        tvNoTransactions = findViewById(R.id.tvNoTransactions);

        categoryContainer = findViewById(R.id.categoryContainer);
        transactionContainer = findViewById(R.id.transactionContainer);

        barChart = findViewById(R.id.barChart);
        pieChart = findViewById(R.id.pieChart);
        lineChart = findViewById(R.id.lineChart);
        compareChart = findViewById(R.id.compareChart);
        tvChartTitle = findViewById(R.id.tvChartTitle);

        tabCategory = findViewById(R.id.tabCategory);
        tabMonthly = findViewById(R.id.tabMonthly);
        tabDaily = findViewById(R.id.tabDaily);
        tabCompare = findViewById(R.id.tabCompare);

        setupReportTabs();

        Calendar calendar = Calendar.getInstance();
        selectedMonth = calendar.get(Calendar.MONTH);
        selectedYear = calendar.get(Calendar.YEAR);

        setupMonthSpinner();
        setupCharts();
        setupBottomNavigation(R.id.nav_reports);

        resetReports();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTransactions(false);
    }

    private void setupMonthSpinner() {
        List<String> months = new ArrayList<>();
        for (String month : monthNames) {
            months.add(month + " " + selectedYear);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                months
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(adapter);
        spinnerMonth.setSelection(selectedMonth);

        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = position;
                updateReport();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupCharts() {
        int textSecondary = ThemeManager.getTextSecondaryColor(this);
        int textPrimary = ThemeManager.getTextPrimaryColor(this);

        // Bar Chart
        barChart.setDrawBarShadow(false);
        barChart.setDrawValueAboveBar(true);
        barChart.setFitBars(true);
        Description barDescription = new Description();
        barDescription.setText("");
        barChart.setDescription(barDescription);
        barChart.getAxisRight().setEnabled(false);
        barChart.getAxisLeft().setAxisMinimum(0);
        barChart.getAxisLeft().setTextColor(textSecondary);
        barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChart.getXAxis().setGranularity(1f);
        barChart.getXAxis().setTextColor(textSecondary);
        barChart.getLegend().setTextColor(textSecondary);

        // Pie Chart
        Description pieDescription = new Description();
        pieDescription.setText("");
        pieChart.setDescription(pieDescription);
        pieChart.setUsePercentValues(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleRadius(55f);
        pieChart.setHoleColor(Color.TRANSPARENT);
        pieChart.setTransparentCircleRadius(60f);
        pieChart.setCenterText("Expenses");
        pieChart.setCenterTextColor(textPrimary);
        pieChart.setCenterTextSize(16f);
        pieChart.setEntryLabelColor(textPrimary);
        Legend legend = pieChart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setTextColor(textSecondary);

        // Line Chart
        lineChart.getDescription().setEnabled(false);
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getAxisLeft().setAxisMinimum(0);
        lineChart.getAxisLeft().setTextColor(textSecondary);
        lineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        lineChart.getXAxis().setTextColor(textSecondary);
        lineChart.getLegend().setTextColor(textSecondary);

        // Compare Chart
        compareChart.getDescription().setEnabled(false);
        compareChart.getAxisRight().setEnabled(false);
        compareChart.getAxisLeft().setAxisMinimum(0);
        compareChart.getAxisLeft().setTextColor(textSecondary);
        compareChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        compareChart.getXAxis().setTextColor(textSecondary);
        compareChart.getLegend().setTextColor(textSecondary);
    }

    private void setupReportTabs() {
        tabCategory.setOnClickListener(v -> selectReportTab("category"));
        tabMonthly.setOnClickListener(v -> selectReportTab("monthly"));
        tabDaily.setOnClickListener(v -> selectReportTab("daily"));
        tabCompare.setOnClickListener(v -> selectReportTab("compare"));

        selectReportTab("category");
    }

    private void selectReportTab(String tab) {
        currentActiveTab = tab;
        pieChart.setVisibility(View.GONE);
        barChart.setVisibility(View.GONE);
        lineChart.setVisibility(View.GONE);
        compareChart.setVisibility(View.GONE);

        categoryContainer.setVisibility(View.VISIBLE);
        transactionContainer.setVisibility(View.VISIBLE);

        tabCategory.setBackgroundResource(R.drawable.bg_report_tab_unselected);
        tabMonthly.setBackgroundResource(R.drawable.bg_report_tab_unselected);
        tabDaily.setBackgroundResource(R.drawable.bg_report_tab_unselected);
        tabCompare.setBackgroundResource(R.drawable.bg_report_tab_unselected);

        int textSec = ThemeManager.getTextSecondaryColor(this);
        tabCategory.setTextColor(textSec);
        tabMonthly.setTextColor(textSec);
        tabDaily.setTextColor(textSec);
        tabCompare.setTextColor(textSec);

        TextView selectedTab;

        switch (tab) {
            case "monthly":
                selectedTab = tabMonthly;
                tvChartTitle.setText("Monthly Income vs Expense");
                barChart.setVisibility(View.VISIBLE);
                updateBarChartForReport();
                break;
            case "daily":
                selectedTab = tabDaily;
                tvChartTitle.setText("Daily Expense Trend");
                lineChart.setVisibility(View.VISIBLE);
                updateDailyChart();
                break;
            case "compare":
                selectedTab = tabCompare;
                tvChartTitle.setText("Income vs Expense Comparison");
                compareChart.setVisibility(View.VISIBLE);
                updateCompareChart();
                break;
            default:
                selectedTab = tabCategory;
                tvChartTitle.setText("Expense by Category");
                pieChart.setVisibility(View.VISIBLE);
                break;
        }

        selectedTab.setBackgroundResource(R.drawable.bg_report_tab_selected);
        selectedTab.setTextColor(ThemeManager.getButtonTextColor(this));
    }

    private List<QueryDocumentSnapshot> getSelectedMonthTransactions() {
        List<QueryDocumentSnapshot> result = new ArrayList<>();
        for (QueryDocumentSnapshot document : allTransactions) {
            String date = document.getString("date");
            if (isSelectedMonth(date)) {
                result.add(document);
            }
        }
        return result;
    }

    private void updateBarChartForReport() {
        double income = 0;
        double expense = 0;
        for (QueryDocumentSnapshot document : getSelectedMonthTransactions()) {
            double amount = getAmount(document);
            String type = document.getString("type");
            if ("income".equals(type)) {
                income += amount;
            } else if ("expense".equals(type)) {
                expense += amount;
            }
        }
        updateBarChart(income, expense);
    }

    private void updateDailyChart() {
        Executors.newSingleThreadExecutor().execute(() -> {
            Map<Integer, Double> dailyExpenses = new TreeMap<>();
            Calendar calendar = Calendar.getInstance();
            int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

            for (QueryDocumentSnapshot document : getSelectedMonthTransactions()) {
                if (!"expense".equals(document.getString("type"))) {
                    continue;
                }
                String date = document.getString("date");
                try {
                    String[] parts = date.split("/");
                    int day = Integer.parseInt(parts[0]);
                    dailyExpenses.put(day, dailyExpenses.getOrDefault(day, 0.0) + getAmount(document));
                } catch (Exception ignored) {
                }
            }

            ArrayList<Entry> entries = new ArrayList<>();
            ArrayList<String> labels = new ArrayList<>();

            for (int day = 1; day <= daysInMonth; day++) {
                entries.add(new Entry(day, dailyExpenses.getOrDefault(day, 0.0).floatValue()));
                labels.add(String.valueOf(day));
            }

            mainHandler.post(() -> {
                LineDataSet dataSet = new LineDataSet(entries, "Daily Expenses");
                dataSet.setColor(ThemeManager.getPrimaryColor(ReportsActivity.this));
                dataSet.setCircleColor(ThemeManager.getAccentColor(ReportsActivity.this));
                dataSet.setLineWidth(2f);
                dataSet.setCircleRadius(3f);
                dataSet.setValueTextSize(9f);
                dataSet.setValueTextColor(ThemeManager.getTextPrimaryColor(ReportsActivity.this));
                dataSet.setDrawValues(false);

                lineChart.setData(new LineData(dataSet));
                lineChart.getDescription().setEnabled(false);
                lineChart.getAxisRight().setEnabled(false);
                lineChart.getAxisLeft().setAxisMinimum(0);
                lineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
                lineChart.getXAxis().setGranularity(1f);
                lineChart.getXAxis().setLabelCount(Math.min(daysInMonth, 10));
                lineChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
                lineChart.invalidate();
            });
        });
    }

    private void updateCompareChart() {
        double income = 0;
        double expense = 0;

        for (QueryDocumentSnapshot document : getSelectedMonthTransactions()) {
            double amount = getAmount(document);
            String type = document.getString("type");
            if ("income".equals(type)) {
                income += amount;
            } else if ("expense".equals(type)) {
                expense += amount;
            }
        }

        ArrayList<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, (float) income));
        entries.add(new BarEntry(1, (float) expense));

        BarDataSet dataSet = new BarDataSet(entries, "Comparison");
        dataSet.setColors(
                ThemeManager.getIncomeColor(this),
                ThemeManager.getExpenseColor(this)
        );
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(ThemeManager.getTextPrimaryColor(this));

        compareChart.setData(new BarData(dataSet));
        compareChart.getDescription().setEnabled(false);
        compareChart.getAxisRight().setEnabled(false);
        compareChart.getAxisLeft().setAxisMinimum(0);
        compareChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        compareChart.getXAxis().setGranularity(1f);
        compareChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expense"}));
        compareChart.invalidate();
    }

    private void loadTransactions(boolean forceRefresh) {
        if (mAuth.getCurrentUser() == null) {
            resetReports();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        FinancialRepository.getInstance().getTransactions(userId, forceRefresh, (queryDocumentSnapshots, isFromCache) -> {
            allTransactions.clear();
            if (queryDocumentSnapshots != null) {
                allTransactions.addAll(queryDocumentSnapshots);
            }
            updateReport();
        });
    }

    private void resetReports() {
        tvTotalIncome.setText("₹0");
        tvTotalExpense.setText("₹0");
        tvSavings.setText("₹0");

        if (categoryContainer != null) categoryContainer.removeAllViews();
        if (transactionContainer != null) transactionContainer.removeAllViews();

        if (tvNoCategory != null) tvNoCategory.setVisibility(View.VISIBLE);
        if (tvNoTransactions != null) tvNoTransactions.setVisibility(View.VISIBLE);

        if (pieChart != null) pieChart.clear();
        if (barChart != null) barChart.clear();
        if (lineChart != null) lineChart.clear();
        if (compareChart != null) compareChart.clear();
    }

    private void updateReport() {
        if (allTransactions.isEmpty()) {
            resetReports();
            return;
        }

        Executors.newSingleThreadExecutor().execute(() -> {
            double totalIncome = 0;
            double totalExpense = 0;

            Map<String, Double> categoryMap = new HashMap<>();
            List<QueryDocumentSnapshot> monthTransactions = new ArrayList<>();

            for (QueryDocumentSnapshot document : allTransactions) {
                String date = document.getString("date");
                if (!isSelectedMonth(date)) {
                    continue;
                }

                monthTransactions.add(document);

                String type = document.getString("type");
                double amount = getAmount(document);

                if ("income".equals(type)) {
                    totalIncome += amount;
                } else if ("expense".equals(type)) {
                    totalExpense += amount;
                    String category = document.getString("category");
                    if (category == null || category.isEmpty()) {
                        category = "Other";
                    }
                    categoryMap.put(category, categoryMap.getOrDefault(category, 0.0) + amount);
                }
            }

            final double finalIncome = totalIncome;
            final double finalExpense = totalExpense;
            final double savings = totalIncome - totalExpense;

            mainHandler.post(() -> {
                tvTotalIncome.setText(formatMoney(finalIncome));
                tvTotalExpense.setText(formatMoney(finalExpense));
                tvSavings.setText(formatMoney(savings));

                updateBarChart(finalIncome, finalExpense);
                updatePieChart(categoryMap);
                updateCategoryList(categoryMap, finalExpense);
                updateTransactions(monthTransactions);

                if ("daily".equals(currentActiveTab)) {
                    updateDailyChart();
                } else if ("compare".equals(currentActiveTab)) {
                    updateCompareChart();
                }
            });
        });
    }

    private boolean isSelectedMonth(String date) {
        if (date == null || date.isEmpty()) {
            return false;
        }

        try {
            String[] parts = date.split("/");
            if (parts.length != 3) {
                return false;
            }
            int month = Integer.parseInt(parts[1]) - 1;
            int year = Integer.parseInt(parts[2]);
            return month == selectedMonth && year == selectedYear;
        } catch (Exception e) {
            return false;
        }
    }

    private void updateBarChart(double income, double expense) {
        ArrayList<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, (float) income));
        entries.add(new BarEntry(1, (float) expense));

        BarDataSet dataSet = new BarDataSet(entries, "Amount");
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(ThemeManager.getTextPrimaryColor(this));
        dataSet.setColor(ThemeManager.getPrimaryColor(this));

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.45f);

        barChart.setData(barData);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expense"}));
        barChart.getXAxis().setLabelCount(2);
        barChart.invalidate();
    }

    private void updatePieChart(Map<String, Double> categoryMap) {
        ArrayList<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : categoryMap.entrySet()) {
            if (entry.getValue() > 0) {
                entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
            }
        }

        if (entries.isEmpty()) {
            pieChart.clear();
            pieChart.setCenterText("No Expenses");
            pieChart.setCenterTextColor(ThemeManager.getTextPrimaryColor(this));
            pieChart.invalidate();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setSliceSpace(3f);
        dataSet.setValueTextSize(11f);
        dataSet.setValueTextColor(ThemeManager.getTextPrimaryColor(this));

        ArrayList<Integer> colors = new ArrayList<>();
        colors.add(ThemeManager.getPrimaryColor(this));
        colors.add(ThemeManager.getAccentColor(this));
        colors.add(ThemeManager.getExpenseColor(this));
        colors.add(ThemeManager.getIncomeColor(this));
        colors.add(Color.rgb(156, 39, 176));
        colors.add(Color.rgb(33, 150, 243));

        dataSet.setColors(colors);

        PieData pieData = new PieData(dataSet);
        pieChart.setData(pieData);
        pieChart.setCenterText("Expenses");
        pieChart.setCenterTextColor(ThemeManager.getTextPrimaryColor(this));
        pieChart.invalidate();
    }

    private void updateCategoryList(Map<String, Double> categoryMap, double totalExpense) {
        categoryContainer.removeAllViews();

        if (categoryMap.isEmpty() || totalExpense <= 0) {
            tvNoCategory.setVisibility(View.VISIBLE);
            return;
        } else {
            tvNoCategory.setVisibility(View.GONE);
        }

        List<Map.Entry<String, Double>> list = new ArrayList<>(categoryMap.entrySet());
        Collections.sort(list, (a, b) -> Double.compare(b.getValue(), a.getValue()));

        for (Map.Entry<String, Double> entry : list) {
            String category = entry.getKey();
            double amount = entry.getValue();
            double percentage = (amount / totalExpense) * 100;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 12, 0, 12);

            TextView categoryText = new TextView(this);
            categoryText.setText(category);
            categoryText.setTextSize(15);
            categoryText.setTextColor(ThemeManager.getTextPrimaryColor(this));
            categoryText.setTypeface(null, Typeface.BOLD);

            LinearLayout.LayoutParams categoryParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            row.addView(categoryText, categoryParams);

            TextView percentText = new TextView(this);
            percentText.setText(String.format(Locale.US, "%.0f%%", percentage));
            percentText.setTextSize(13);
            percentText.setTextColor(ThemeManager.getTextSecondaryColor(this));

            TextView amountText = new TextView(this);
            amountText.setText(formatMoney(amount));
            amountText.setTextSize(14);
            amountText.setTextColor(ThemeManager.getExpenseColor(this));
            amountText.setTypeface(null, Typeface.BOLD);
            amountText.setPadding(15, 0, 0, 0);

            row.addView(percentText);
            row.addView(amountText);
            categoryContainer.addView(row);
        }
    }

    private void updateTransactions(List<QueryDocumentSnapshot> transactions) {
        transactionContainer.removeAllViews();

        if (transactions.isEmpty()) {
            tvNoTransactions.setVisibility(View.VISIBLE);
            return;
        } else {
            tvNoTransactions.setVisibility(View.GONE);
        }

        Collections.sort(transactions, (d1, d2) -> {
            Long time1 = d1.getLong("createdAt");
            Long time2 = d2.getLong("createdAt");
            if (time1 == null) time1 = 0L;
            if (time2 == null) time2 = 0L;
            return time2.compareTo(time1);
        });

        for (QueryDocumentSnapshot document : transactions) {
            addTransactionRow(document);
        }
    }

    private void addTransactionRow(QueryDocumentSnapshot document) {
        String type = document.getString("type");
        String title = document.getString("title");
        String category = document.getString("category");
        String date = document.getString("date");
        double amount = getAmount(document);

        boolean isIncome = "income".equals(type);
        int incomeColor = ThemeManager.getIncomeColor(this);
        int expenseColor = ThemeManager.getExpenseColor(this);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(12, 14, 12, 14);

        TextView icon = new TextView(this);
        icon.setText(isIncome ? "↑" : "↓");
        icon.setTextSize(20);
        icon.setGravity(Gravity.CENTER);
        icon.setTextColor(isIncome ? incomeColor : expenseColor);

        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(45, 45);
        row.addView(icon, iconParams);

        LinearLayout middle = new LinearLayout(this);
        middle.setOrientation(LinearLayout.VERTICAL);
        middle.setPadding(12, 0, 8, 0);

        TextView titleText = new TextView(this);
        if (title == null || title.isEmpty()) {
            title = "Transaction";
        }
        titleText.setText(title);
        titleText.setTextSize(15);
        titleText.setTextColor(ThemeManager.getTextPrimaryColor(this));
        titleText.setTypeface(null, Typeface.BOLD);

        TextView detailsText = new TextView(this);
        detailsText.setText((category != null ? category : "") + " • " + (date != null ? date : ""));
        detailsText.setTextSize(12);
        detailsText.setTextColor(ThemeManager.getTextSecondaryColor(this));
        detailsText.setPadding(0, 4, 0, 0);

        middle.addView(titleText);
        middle.addView(detailsText);

        LinearLayout.LayoutParams middleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        row.addView(middle, middleParams);

        TextView amountText = new TextView(this);
        amountText.setText((isIncome ? "+₹" : "-₹") + formatNumber(amount));
        amountText.setTextSize(15);
        amountText.setTypeface(null, Typeface.BOLD);
        amountText.setTextColor(isIncome ? incomeColor : expenseColor);

        row.addView(amountText);
        transactionContainer.addView(row);
    }

    private double getAmount(QueryDocumentSnapshot document) {
        Object value = document.get("amount");
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).doubleValue();
        try {
            return Double.parseDouble(value.toString());
        } catch (Exception e) {
            return 0;
        }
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
