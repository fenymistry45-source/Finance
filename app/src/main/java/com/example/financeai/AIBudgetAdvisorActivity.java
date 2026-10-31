package com.example.financeai;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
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

public class AIBudgetAdvisorActivity extends BaseActivity {

    private ImageView btnBackAIAdvisor;
    private TextView tvAIMonthlyHealth;
    private TextView tvAIMonthEndPrediction;
    private Spinner spinnerAIPurchasePlans;
    private TextView tvAIPurchaseAdvice;
    private TextView tvAISmartSuggestions;
    private Button btnRefreshAIAdvisor;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private int selectedMonth;
    private int selectedYear;

    private double totalIncome = 0;
    private double totalExpense = 0;
    private double plannedBudget = 0;

    private final Map<String, Double> categoryExpenses = new HashMap<>();
    private final List<QueryDocumentSnapshot> purchasePlanDocs = new ArrayList<>();
    private final List<String> purchasePlanNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_budget_advisor);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnBackAIAdvisor = findViewById(R.id.btnBackAIAdvisor);
        tvAIMonthlyHealth = findViewById(R.id.tvAIMonthlyHealth);
        tvAIMonthEndPrediction = findViewById(R.id.tvAIMonthEndPrediction);
        spinnerAIPurchasePlans = findViewById(R.id.spinnerAIPurchasePlans);
        tvAIPurchaseAdvice = findViewById(R.id.tvAIPurchaseAdvice);
        tvAISmartSuggestions = findViewById(R.id.tvAISmartSuggestions);
        btnRefreshAIAdvisor = findViewById(R.id.btnRefreshAIAdvisor);

        btnBackAIAdvisor.setOnClickListener(v -> finish());

        selectedMonth = getIntent().getIntExtra("month", Calendar.getInstance().get(Calendar.MONTH));
        selectedYear = getIntent().getIntExtra("year", Calendar.getInstance().get(Calendar.YEAR));

        btnRefreshAIAdvisor.setOnClickListener(v -> runCompleteAIAnalysis());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFinancialDataForAI();
    }

    private void loadFinancialDataForAI() {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        // 1. Load Planned Budget
        String budgetDocId = userId + "_" + selectedYear + "_" + selectedMonth;
        db.collection("budgets").document(budgetDocId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Double b = documentSnapshot.getDouble("totalBudget");
                        plannedBudget = b != null ? b : 0;
                    } else {
                        plannedBudget = 0;
                    }
                    loadTransactionsForAI();
                })
                .addOnFailureListener(e -> loadTransactionsForAI());
    }

    private void loadTransactionsForAI() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    totalIncome = 0;
                    totalExpense = 0;
                    categoryExpenses.clear();

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        if (isTransactionInMonthYear(doc, selectedMonth, selectedYear)) {
                            String type = doc.getString("type");
                            Object amtObj = doc.get("amount");
                            if (amtObj == null || type == null) continue;

                            double amt = 0;
                            try {
                                amt = Double.parseDouble(amtObj.toString());
                            } catch (Exception ignored) {
                            }

                            if ("income".equalsIgnoreCase(type)) {
                                totalIncome += amt;
                            } else if ("expense".equalsIgnoreCase(type)) {
                                totalExpense += amt;
                                String cat = doc.getString("category");
                                if (cat == null || cat.isEmpty()) cat = "Other";
                                categoryExpenses.put(cat, categoryExpenses.getOrDefault(cat, 0.0) + amt);
                            }
                        }
                    }

                    loadPurchasePlansForAI();
                });
    }

    private void loadPurchasePlansForAI() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("purchase_plans")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    purchasePlanDocs.clear();
                    purchasePlanNames.clear();

                    purchasePlanNames.add("-- Select a Purchase Plan --");

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        purchasePlanDocs.add(doc);
                        String name = doc.getString("purchaseName");
                        Double price = doc.getDouble("estimatedPrice");
                        purchasePlanNames.add((name != null ? name : "Purchase") + " (" + formatMoney(price != null ? price : 0) + ")");
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_item,
                            purchasePlanNames
                    );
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

                    runCompleteAIAnalysis();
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

    private void runCompleteAIAnalysis() {
        analyzeMonthlyHealth();
        analyzeMonthEndPrediction();
        analyzeSmartSuggestions();
        Toast.makeText(this, "AI Budget Analysis updated!", Toast.LENGTH_SHORT).show();
    }

    private void analyzeMonthlyHealth() {
        StringBuilder sb = new StringBuilder();

        double savings = totalIncome - totalExpense;

        if (totalIncome == 0 && totalExpense == 0) {
            sb.append("ℹ️ No transactions recorded yet for this month.\nAdd income or expenses to generate detailed AI analysis.");
            tvAIMonthlyHealth.setText(sb.toString());
            return;
        }

        double utilPct = plannedBudget > 0 ? (totalExpense / plannedBudget) * 100 : 0;

        if (totalExpense > totalIncome && totalIncome > 0) {
            sb.append("⚠️ CRITICAL OVERSPENDING ALERT: Your expenses (")
                    .append(formatMoney(totalExpense))
                    .append(") exceed your monthly income (")
                    .append(formatMoney(totalIncome))
                    .append(") by ")
                    .append(formatMoney(totalExpense - totalIncome))
                    .append("!\n\n");
        } else if (plannedBudget > 0 && totalExpense > plannedBudget) {
            sb.append("⚠️ BUDGET EXCEEDED: You have spent ")
                    .append(String.format(Locale.getDefault(), "%.1f%%", utilPct))
                    .append(" of your planned monthly budget (")
                    .append(formatMoney(plannedBudget))
                    .append(").\n\n");
        } else if (plannedBudget > 0 && utilPct >= 80) {
            sb.append("⚡ CAUTION: You have used ")
                    .append(String.format(Locale.getDefault(), "%.1f%%", utilPct))
                    .append(" of your budget. High spending risk detected.\n\n");
        } else {
            sb.append("✅ HEALTHY STATUS: Spending is well within your budget limits. Monthly Net Savings: ")
                    .append(formatMoney(savings))
                    .append(".\n\n");
        }

        // Top Spending Category
        if (!categoryExpenses.isEmpty()) {
            String topCat = "";
            double topAmt = 0;
            for (Map.Entry<String, Double> entry : categoryExpenses.entrySet()) {
                if (entry.getValue() > topAmt) {
                    topAmt = entry.getValue();
                    topCat = entry.getKey();
                }
            }
            sb.append("📌 Highest Expense Category: ").append(topCat).append(" (").append(formatMoney(topAmt)).append(").");
        }

        tvAIMonthlyHealth.setText(sb.toString());
    }

    private void analyzeMonthEndPrediction() {
        Calendar cal = Calendar.getInstance();
        int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        if (dayOfMonth <= 0) dayOfMonth = 1;

        double avgDailySpend = totalExpense / dayOfMonth;
        double predictedMonthEndTotal = avgDailySpend * daysInMonth;

        StringBuilder sb = new StringBuilder();
        sb.append("📅 Based on your first ").append(dayOfMonth).append(" days' spending pattern:\n\n")
                .append("• Average Daily Spend: ").append(formatMoney(avgDailySpend)).append("\n")
                .append("• Projected Month-End Total: ").append(formatMoney(predictedMonthEndTotal)).append("\n\n");

        if (plannedBudget > 0) {
            if (predictedMonthEndTotal > plannedBudget) {
                sb.append("🚨 Prediction: At current pace, you will exceed your budget by ")
                        .append(formatMoney(predictedMonthEndTotal - plannedBudget))
                        .append(" at month end. Reduce daily spend by ")
                        .append(formatMoney((predictedMonthEndTotal - plannedBudget) / Math.max(1, daysInMonth - dayOfMonth)))
                        .append("/day.");
            } else {
                sb.append("🎉 Prediction: You are on track to stay within your planned budget!");
            }
        } else {
            sb.append("💡 Set a monthly budget to compare month-end predictions against target limits.");
        }

        tvAIMonthEndPrediction.setText(sb.toString());
    }

    private void evaluatePurchaseAffordability(QueryDocumentSnapshot planDoc) {
        String name = planDoc.getString("purchaseName");
        Double priceObj = planDoc.getDouble("estimatedPrice");
        Double savedObj = planDoc.getDouble("currentSavedAmount");
        Double dpObj = planDoc.getDouble("downPayment");
        Double monthlySavingObj = planDoc.getDouble("monthlySavingCapacity");
        String method = planDoc.getString("purchaseMethod");

        double price = priceObj != null ? priceObj : 0;
        double saved = savedObj != null ? savedObj : 0;
        double downPayment = dpObj != null ? dpObj : 0;
        double monthlySaving = monthlySavingObj != null ? monthlySavingObj : 0;

        double remainingNeeded = price - saved;
        if (remainingNeeded < 0) remainingNeeded = 0;

        double monthlyCapacityAvailable = (totalIncome - totalExpense);
        if (monthlyCapacityAvailable < 0) monthlyCapacityAvailable = 0;

        double effectiveMonthlySaving = Math.max(monthlySaving, monthlyCapacityAvailable);

        StringBuilder sb = new StringBuilder();
        sb.append("🤖 AI Affordability Evaluation for '").append(name != null ? name : "Purchase").append("':\n\n");

        if (saved >= price) {
            sb.append("🎉 HIGHLY AFFORDABLE: You already have saved ")
                    .append(formatMoney(saved))
                    .append(" which fully covers the estimated price of ")
                    .append(formatMoney(price))
                    .append("! You can buy this purchase immediately with full payment.");
        } else if ("Loan / EMI".equalsIgnoreCase(method)) {
            double loanAmount = price - downPayment;
            double estEmi = (loanAmount * 0.00833 * Math.pow(1.00833, 36)) / (Math.pow(1.00833, 36) - 1);

            sb.append("💳 EMI Purchase Plan (Est. 36-Month EMI: ").append(formatMoney(estEmi)).append("/mo):\n\n");

            if (saved >= downPayment) {
                sb.append("✅ DOWN PAYMENT READY: You have saved ").append(formatMoney(saved))
                        .append(" which meets required down payment of ").append(formatMoney(downPayment)).append(".\n\n");
            } else {
                sb.append("⚠️ NEED MORE DOWN PAYMENT: Still need ").append(formatMoney(downPayment - saved))
                        .append(" for down payment.\n\n");
            }

            if (effectiveMonthlySaving >= estEmi) {
                sb.append("✅ EMI AFFORDABLE: Your monthly surplus capacity (").append(formatMoney(effectiveMonthlySaving))
                        .append(") easily covers the estimated EMI of ").append(formatMoney(estEmi)).append(".");
            } else {
                sb.append("⚠️ EMI RISK: Estimated EMI (").append(formatMoney(estEmi))
                        .append(") exceeds your monthly saving capacity (").append(formatMoney(effectiveMonthlySaving))
                        .append("). Consider increasing down payment or extending loan tenure.");
            }
        } else {
            // Full Cash Payment Plan
            if (effectiveMonthlySaving > 0) {
                int monthsNeeded = (int) Math.ceil(remainingNeeded / effectiveMonthlySaving);
                sb.append("⏳ FULL CASH PLAN:\n")
                        .append("• Remaining Needed: ").append(formatMoney(remainingNeeded)).append("\n")
                        .append("• Monthly Saving Rate: ").append(formatMoney(effectiveMonthlySaving)).append("/mo\n")
                        .append("• Estimated Time Needed: ").append(monthsNeeded).append(" months.\n\n");

                if (monthsNeeded <= 12) {
                    sb.append("👍 REALISTIC PLAN: You can afford this purchase in approximately ").append(monthsNeeded).append(" months.");
                } else {
                    sb.append("💡 LONG TERM GOAL: It will take ").append(monthsNeeded)
                            .append(" months. Consider reducing non-essential expenses or choosing an EMI plan with down payment.");
                }
            } else {
                sb.append("⚠️ UNSUSTAINABLE AT CURRENT SPENDING: Your current net monthly savings is ₹0. Reduce expenses to build a monthly savings capacity for this purchase.");
            }
        }

        tvAIPurchaseAdvice.setText(sb.toString());
    }

    private void analyzeSmartSuggestions() {
        StringBuilder sb = new StringBuilder();

        if (totalIncome <= 0) {
            sb.append("💡 Add your monthly income to get 50/30/20 Smart Budget allocations.");
            tvAISmartSuggestions.setText(sb.toString());
            return;
        }

        double needs = totalIncome * 0.50;  // 50%
        double wants = totalIncome * 0.30;  // 30%
        double savings = totalIncome * 0.20; // 20%

        sb.append("📊 50/30/20 Smart Budget Rule for Income of ").append(formatMoney(totalIncome)).append(":\n\n")
                .append("• 🏠 Essential Needs (50%): ").append(formatMoney(needs)).append(" (Rent, Grocery, Bills)\n")
                .append("• 🛍️ Lifestyle Wants (30%): ").append(formatMoney(wants)).append(" (Dining, Shopping, Travel)\n")
                .append("• 💰 Savings & Investment (20%): ").append(formatMoney(savings)).append(" (Emergency & Goals)\n\n");

        if (totalExpense > (needs + wants)) {
            sb.append("🚨 Action Needed: Your total expenses (").append(formatMoney(totalExpense))
                    .append(") exceed 80% of income. Try shifting spending from Wants to Savings.");
        } else {
            sb.append("🎉 Great Job: Your spending adheres well to standard financial management guidelines!");
        }

        tvAISmartSuggestions.setText(sb.toString());
    }

    private String formatMoney(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return "₹" + formatter.format(amount);
    }
}
