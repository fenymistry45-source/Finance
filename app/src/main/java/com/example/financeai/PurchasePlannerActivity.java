package com.example.financeai;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.graphics.Typeface;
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
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class PurchasePlannerActivity extends BaseActivity {

    private ImageView btnBackPurchase;
    private Button btnOpenEmiCalc;
    private Button btnAddPurchasePlan;
    private LinearLayout containerPurchasePlans;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private final String[] purchaseCategories = {
            "Bike", "Car", "House", "Laptop", "Mobile", "Furniture", "Electronics", "Education", "Travel", "Custom"
    };

    private final String[] priorities = {
            "High", "Medium", "Low"
    };

    private final String[] paymentMethods = {
            "Full Payment", "Loan / EMI"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_purchase_planner);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnBackPurchase = findViewById(R.id.btnBackPurchase);
        btnOpenEmiCalc = findViewById(R.id.btnOpenEmiCalc);
        btnAddPurchasePlan = findViewById(R.id.btnAddPurchasePlan);
        containerPurchasePlans = findViewById(R.id.containerPurchasePlans);

        btnBackPurchase.setOnClickListener(v -> finish());
        btnOpenEmiCalc.setOnClickListener(v -> showEmiCalculatorDialog());
        btnAddPurchasePlan.setOnClickListener(v -> showAddOrEditPurchaseDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPurchasePlans(false);
    }

    private void loadPurchasePlans(boolean forceRefresh) {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        FinancialRepository.getInstance().getPurchasePlans(userId, forceRefresh, (queryDocumentSnapshots, isFromCache) -> {
            containerPurchasePlans.removeAllViews();

            if (queryDocumentSnapshots == null || queryDocumentSnapshots.isEmpty()) {
                TextView emptyTv = new TextView(this);
                emptyTv.setText("No big purchase plans created yet.\nTap '+ Add New Purchase Plan' to plan for a Bike, Car, House, Laptop, etc.");
                emptyTv.setTextSize(14);
                emptyTv.setTextColor(ThemeManager.getTextSecondaryColor(this));
                emptyTv.setPadding(20, 40, 20, 40);
                emptyTv.setGravity(android.view.Gravity.CENTER);
                containerPurchasePlans.addView(emptyTv);
                return;
            }

            for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                addPurchaseCard(doc);
            }
        });
    }

    private void addPurchaseCard(QueryDocumentSnapshot doc) {
        String docId = doc.getId();
        String name = doc.getString("purchaseName");
        String category = doc.getString("category");
        String priority = doc.getString("priority");
        String method = doc.getString("purchaseMethod");
        String targetDate = doc.getString("targetDate");

        double estPrice = doc.getDouble("estimatedPrice") != null ? doc.getDouble("estimatedPrice") : 0;
        double saved = doc.getDouble("currentSavedAmount") != null ? doc.getDouble("currentSavedAmount") : 0;
        double downPayment = doc.getDouble("downPayment") != null ? doc.getDouble("downPayment") : 0;
        double monthlyCap = doc.getDouble("monthlySavingCapacity") != null ? doc.getDouble("monthlySavingCapacity") : 0;

        double needed = estPrice - saved;
        if (needed < 0) needed = 0;

        double progressPct = estPrice > 0 ? (saved / estPrice) * 100 : 0;

        // Card Container
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_white_card);
        card.setPadding(18, 18, 18, 18);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 16);
        card.setLayoutParams(params);

        // Header Row
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView tvName = new TextView(this);
        tvName.setText((name != null ? name : "Purchase Plan") + " (" + (category != null ? category : "Item") + ")");
        tvName.setTextSize(16);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(ThemeManager.getTextPrimaryColor(this));

        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        headerRow.addView(tvName, nameParams);

        TextView tvPriority = new TextView(this);
        tvPriority.setText(priority != null ? priority : "Medium");
        tvPriority.setTextSize(12);
        tvPriority.setTypeface(null, Typeface.BOLD);
        tvPriority.setTextColor(ThemeManager.getPrimaryColor(this));
        headerRow.addView(tvPriority);

        card.addView(headerRow);

        // Details Row 1: Price & Saved
        TextView tvPriceDetails = new TextView(this);
        tvPriceDetails.setText("Price: " + formatMoney(estPrice) + " | Saved: " + formatMoney(saved) + " | Needed: " + formatMoney(needed));
        tvPriceDetails.setTextSize(13);
        tvPriceDetails.setTextColor(ThemeManager.getTextSecondaryColor(this));
        tvPriceDetails.setPadding(0, 6, 0, 0);
        card.addView(tvPriceDetails);

        // Details Row 2: Down Payment & Monthly Saving
        TextView tvSavingDetails = new TextView(this);
        tvSavingDetails.setText("Down Payment Needed: " + formatMoney(downPayment) + " | Saving: " + formatMoney(monthlyCap) + "/mo");
        tvSavingDetails.setTextSize(12);
        tvSavingDetails.setTextColor(ThemeManager.getTextSecondaryColor(this));
        tvSavingDetails.setPadding(0, 2, 0, 0);
        card.addView(tvSavingDetails);

        // Method & Target Date
        TextView tvMethod = new TextView(this);
        tvMethod.setText("Method: " + (method != null ? method : "Full Payment") + " | Target: " + (targetDate != null ? targetDate : "N/A"));
        tvMethod.setTextSize(12);
        tvMethod.setTextColor(ThemeManager.getTextSecondaryColor(this));
        card.addView(tvMethod);

        // Progress Bar
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        int prog = (int) Math.round(progressPct);
        if (prog > 100) prog = 100;
        pb.setMax(100);
        pb.setProgress(prog);
        pb.setPadding(0, 8, 0, 8);
        pb.setProgressTintList(android.content.res.ColorStateList.valueOf(ThemeManager.getPrimaryColor(this)));
        card.addView(pb);

        // Actions Row (Edit & Delete)
        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(android.view.Gravity.END);

        Button btnEdit = new Button(this, null, android.R.attr.buttonBarButtonStyle);
        btnEdit.setText("Edit");
        btnEdit.setTextSize(12);
        btnEdit.setTextColor(ThemeManager.getPrimaryColor(this));
        btnEdit.setOnClickListener(v -> showAddOrEditPurchaseDialog(doc));

        Button btnDelete = new Button(this, null, android.R.attr.buttonBarButtonStyle);
        btnDelete.setText("Delete");
        btnDelete.setTextSize(12);
        btnDelete.setTextColor(ThemeManager.getExpenseColor(this));
        btnDelete.setOnClickListener(v -> deletePurchasePlan(docId));

        actionsRow.addView(btnEdit);
        actionsRow.addView(btnDelete);
        card.addView(actionsRow);

        containerPurchasePlans.addView(card);
    }

    private void deletePurchasePlan(String docId) {
        db.collection("purchase_plans")
                .document(docId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    FinancialRepository.getInstance().invalidatePurchasePlans();
                    Toast.makeText(PurchasePlannerActivity.this, "Purchase plan deleted", Toast.LENGTH_SHORT).show();
                    loadPurchasePlans(true);
                });
    }

    private void showAddOrEditPurchaseDialog(QueryDocumentSnapshot existingDoc) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_add_purchase_plan);

        TextView tvTitle = dialog.findViewById(R.id.tvPurchaseDialogTitle);
        EditText etName = dialog.findViewById(R.id.etPurchaseName);
        Spinner spinnerCategory = dialog.findViewById(R.id.spinnerPurchaseCategory);
        Spinner spinnerPriority = dialog.findViewById(R.id.spinnerPurchasePriority);
        EditText etPrice = dialog.findViewById(R.id.etPurchasePrice);
        EditText etSaved = dialog.findViewById(R.id.etPurchaseSaved);
        EditText etDownPayment = dialog.findViewById(R.id.etPurchaseDownPayment);
        EditText etMonthlySaving = dialog.findViewById(R.id.etPurchaseMonthlySaving);
        EditText etTargetDate = dialog.findViewById(R.id.etPurchaseTargetDate);
        Spinner spinnerMethod = dialog.findViewById(R.id.spinnerPurchaseMethod);
        LinearLayout containerEmi = dialog.findViewById(R.id.containerEmiFields);
        EditText etInterestRate = dialog.findViewById(R.id.etPurchaseInterestRate);
        EditText etLoanTenure = dialog.findViewById(R.id.etPurchaseLoanTenure);
        EditText etNotes = dialog.findViewById(R.id.etPurchaseNotes);
        Button btnCancel = dialog.findViewById(R.id.btnCancelPurchaseDialog);
        Button btnSave = dialog.findViewById(R.id.btnSavePurchaseDialog);

        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, purchaseCategories);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(catAdapter);

        ArrayAdapter<String> prioAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, priorities);
        prioAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPriority.setAdapter(prioAdapter);

        ArrayAdapter<String> methodAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, paymentMethods);
        methodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMethod.setAdapter(methodAdapter);

        spinnerMethod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if ("Loan / EMI".equalsIgnoreCase(paymentMethods[position])) {
                    containerEmi.setVisibility(View.VISIBLE);
                } else {
                    containerEmi.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        etTargetDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, day) -> {
                String d = day + "/" + (month + 1) + "/" + year;
                etTargetDate.setText(d);
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            dpd.show();
        });

        if (existingDoc != null) {
            tvTitle.setText("Edit Purchase Plan");
            etName.setText(existingDoc.getString("purchaseName"));
            Double price = existingDoc.getDouble("estimatedPrice");
            if (price != null) etPrice.setText(String.valueOf((long) (double) price));

            Double saved = existingDoc.getDouble("currentSavedAmount");
            if (saved != null) etSaved.setText(String.valueOf((long) (double) saved));

            Double dp = existingDoc.getDouble("downPayment");
            if (dp != null) etDownPayment.setText(String.valueOf((long) (double) dp));

            Double ms = existingDoc.getDouble("monthlySavingCapacity");
            if (ms != null) etMonthlySaving.setText(String.valueOf((long) (double) ms));

            etTargetDate.setText(existingDoc.getString("targetDate"));
            etNotes.setText(existingDoc.getString("notes"));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String priceStr = etPrice.getText().toString().trim();

            if (name.isEmpty() || priceStr.isEmpty()) {
                Toast.makeText(this, "Please enter purchase name and price", Toast.LENGTH_SHORT).show();
                return;
            }

            double price = Double.parseDouble(priceStr);
            double saved = !etSaved.getText().toString().trim().isEmpty() ? Double.parseDouble(etSaved.getText().toString().trim()) : 0;
            double downPayment = !etDownPayment.getText().toString().trim().isEmpty() ? Double.parseDouble(etDownPayment.getText().toString().trim()) : 0;
            double monthlySaving = !etMonthlySaving.getText().toString().trim().isEmpty() ? Double.parseDouble(etMonthlySaving.getText().toString().trim()) : 0;

            String category = spinnerCategory.getSelectedItem().toString();
            String priority = spinnerPriority.getSelectedItem().toString();
            String method = spinnerMethod.getSelectedItem().toString();
            String targetDate = etTargetDate.getText().toString().trim();
            String notes = etNotes.getText().toString().trim();

            if (mAuth.getCurrentUser() == null) return;
            String userId = mAuth.getCurrentUser().getUid();

            Map<String, Object> plan = new HashMap<>();
            plan.put("userId", userId);
            plan.put("purchaseName", name);
            plan.put("category", category);
            plan.put("priority", priority);
            plan.put("estimatedPrice", price);
            plan.put("currentSavedAmount", saved);
            plan.put("downPayment", downPayment);
            plan.put("monthlySavingCapacity", monthlySaving);
            plan.put("targetDate", targetDate);
            plan.put("purchaseMethod", method);
            plan.put("notes", notes);
            plan.put("updatedAt", System.currentTimeMillis());

            if (existingDoc == null) {
                plan.put("createdAt", System.currentTimeMillis());
                db.collection("purchase_plans").add(plan)
                        .addOnSuccessListener(ref -> {
                            FinancialRepository.getInstance().invalidatePurchasePlans();
                            Toast.makeText(PurchasePlannerActivity.this, "Purchase plan created!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            loadPurchasePlans(true);
                        });
            } else {
                db.collection("purchase_plans").document(existingDoc.getId()).set(plan, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener(aVoid -> {
                            FinancialRepository.getInstance().invalidatePurchasePlans();
                            Toast.makeText(PurchasePlannerActivity.this, "Purchase plan updated!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            loadPurchasePlans(true);
                        });
            }
        });

        dialog.show();
    }

    private void showEmiCalculatorDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_emi_calculator);

        EditText etPrice = dialog.findViewById(R.id.etEmiPrice);
        EditText etDownPayment = dialog.findViewById(R.id.etEmiDownPayment);
        EditText etRate = dialog.findViewById(R.id.etEmiInterestRate);
        EditText etTenure = dialog.findViewById(R.id.etEmiTenure);

        Button btnCalc = dialog.findViewById(R.id.btnCalculateEmi);
        Button btnClose = dialog.findViewById(R.id.btnCloseEmiDialog);

        LinearLayout containerResults = dialog.findViewById(R.id.containerEmiResults);

        TextView tvMonthlyEmi = dialog.findViewById(R.id.tvResultMonthlyEmi);
        TextView tvLoanAmount = dialog.findViewById(R.id.tvResultLoanAmount);
        TextView tvTotalInterest = dialog.findViewById(R.id.tvResultTotalInterest);
        TextView tvTotalRepayment = dialog.findViewById(R.id.tvResultTotalRepayment);

        btnCalc.setOnClickListener(v -> {
            String pStr = etPrice.getText().toString().trim();
            String dpStr = etDownPayment.getText().toString().trim();
            String rStr = etRate.getText().toString().trim();
            String tStr = etTenure.getText().toString().trim();

            if (pStr.isEmpty() || rStr.isEmpty() || tStr.isEmpty()) {
                Toast.makeText(this, "Please fill required fields", Toast.LENGTH_SHORT).show();
                return;
            }

            double price = Double.parseDouble(pStr);
            double downPayment = !dpStr.isEmpty() ? Double.parseDouble(dpStr) : 0;
            double annualRate = Double.parseDouble(rStr);
            int months = Integer.parseInt(tStr);

            double loanAmount = price - downPayment;
            if (loanAmount <= 0) {
                Toast.makeText(this, "Down payment exceeds price!", Toast.LENGTH_SHORT).show();
                return;
            }

            double monthlyRate = (annualRate / 100.0) / 12.0;

            // EMI = [P x R x (1+R)^N]/[(1+R)^N-1]
            double emi = (loanAmount * monthlyRate * Math.pow(1 + monthlyRate, months))
                    / (Math.pow(1 + monthlyRate, months) - 1);

            double totalRepayment = emi * months;
            double totalInterest = totalRepayment - loanAmount;

            tvMonthlyEmi.setText(formatMoney(emi) + " / month");
            tvLoanAmount.setText("Loan Principal: " + formatMoney(loanAmount));
            tvTotalInterest.setText("Total Interest Cost: " + formatMoney(totalInterest));
            tvTotalRepayment.setText("Total Repayment Amount: " + formatMoney(totalRepayment + downPayment) + " (incl. down payment)");

            containerResults.setVisibility(View.VISIBLE);
        });

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private String formatMoney(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return "₹" + formatter.format(amount);
    }
}
