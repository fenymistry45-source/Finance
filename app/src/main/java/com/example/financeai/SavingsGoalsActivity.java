package com.example.financeai;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.graphics.Typeface;
import android.os.Bundle;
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
import java.util.Locale;
import java.util.Map;

public class SavingsGoalsActivity extends BaseActivity {

    private ImageView btnBackSavings;
    private Button btnAddSavingsGoal;
    private LinearLayout containerSavingsGoals;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_savings_goals);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnBackSavings = findViewById(R.id.btnBackSavings);
        btnAddSavingsGoal = findViewById(R.id.btnAddSavingsGoal);
        containerSavingsGoals = findViewById(R.id.containerSavingsGoals);

        btnBackSavings.setOnClickListener(v -> finish());
        btnAddSavingsGoal.setOnClickListener(v -> showAddOrEditGoalDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSavingsGoals(false);
    }

    private void loadSavingsGoals(boolean forceRefresh) {
        if (mAuth.getCurrentUser() == null) {
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        FinancialRepository.getInstance().getSavingsGoals(userId, forceRefresh, (queryDocumentSnapshots, isFromCache) -> {
            containerSavingsGoals.removeAllViews();

            if (queryDocumentSnapshots == null || queryDocumentSnapshots.isEmpty()) {
                TextView emptyTv = new TextView(this);
                emptyTv.setText("No savings goals created yet.\nTap '+ Add New Savings Goal' to set targets for Emergency Fund, Vacation, Education, etc.");
                emptyTv.setTextSize(14);
                emptyTv.setTextColor(ThemeManager.getTextSecondaryColor(this));
                emptyTv.setPadding(20, 40, 20, 40);
                emptyTv.setGravity(android.view.Gravity.CENTER);
                containerSavingsGoals.addView(emptyTv);
                return;
            }

            for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                addGoalCard(doc);
            }
        });
    }

    private void addGoalCard(QueryDocumentSnapshot doc) {
        String docId = doc.getId();
        String title = doc.getString("title");
        String targetDate = doc.getString("targetDate");
        String description = doc.getString("description");

        double targetAmt = doc.getDouble("targetAmount") != null ? doc.getDouble("targetAmount") : 0;
        double savedAmt = doc.getDouble("savedAmount") != null ? doc.getDouble("savedAmount") : 0;

        double remaining = targetAmt - savedAmt;
        if (remaining < 0) remaining = 0;

        double progressPct = targetAmt > 0 ? (savedAmt / targetAmt) * 100 : 0;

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

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title != null ? title : "Savings Goal");
        tvTitle.setTextSize(17);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(ThemeManager.getTextPrimaryColor(this));

        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        headerRow.addView(tvTitle, titleParams);

        TextView tvPct = new TextView(this);
        tvPct.setText(String.format(Locale.getDefault(), "%.0f%%", progressPct));
        tvPct.setTextSize(15);
        tvPct.setTypeface(null, Typeface.BOLD);
        tvPct.setTextColor(ThemeManager.getPrimaryColor(this));
        headerRow.addView(tvPct);

        card.addView(headerRow);

        if (description != null && !description.trim().isEmpty()) {
            TextView tvDesc = new TextView(this);
            tvDesc.setText(description);
            tvDesc.setTextSize(13);
            tvDesc.setTextColor(ThemeManager.getTextSecondaryColor(this));
            tvDesc.setPadding(0, 2, 0, 0);
            card.addView(tvDesc);
        }

        // Amounts Info
        TextView tvAmtInfo = new TextView(this);
        tvAmtInfo.setText("Saved: " + formatMoney(savedAmt) + " of " + formatMoney(targetAmt) + " (Remaining: " + formatMoney(remaining) + ")");
        tvAmtInfo.setTextSize(13);
        tvAmtInfo.setTextColor(ThemeManager.getTextSecondaryColor(this));
        tvAmtInfo.setPadding(0, 6, 0, 0);
        card.addView(tvAmtInfo);

        if (targetDate != null && !targetDate.isEmpty()) {
            TextView tvDate = new TextView(this);
            tvDate.setText("Target Date: " + targetDate);
            tvDate.setTextSize(12);
            tvDate.setTextColor(ThemeManager.getTextSecondaryColor(this));
            card.addView(tvDate);
        }

        // Progress Bar
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        int prog = (int) Math.round(progressPct);
        if (prog > 100) prog = 100;
        pb.setMax(100);
        pb.setProgress(prog);
        pb.setPadding(0, 8, 0, 8);
        pb.setProgressTintList(android.content.res.ColorStateList.valueOf(ThemeManager.getPrimaryColor(this)));
        card.addView(pb);

        // Action Buttons Row (Add Contribution, Edit, Delete)
        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(android.view.Gravity.END);

        Button btnContribute = new Button(this, null, android.R.attr.buttonBarButtonStyle);
        btnContribute.setText("+ Deposit");
        btnContribute.setTextSize(12);
        btnContribute.setTextColor(ThemeManager.getIncomeColor(this));
        btnContribute.setOnClickListener(v -> showAddContributionDialog(docId, title, savedAmt));

        Button btnEdit = new Button(this, null, android.R.attr.buttonBarButtonStyle);
        btnEdit.setText("Edit");
        btnEdit.setTextSize(12);
        btnEdit.setTextColor(ThemeManager.getPrimaryColor(this));
        btnEdit.setOnClickListener(v -> showAddOrEditGoalDialog(doc));

        Button btnDelete = new Button(this, null, android.R.attr.buttonBarButtonStyle);
        btnDelete.setText("Delete");
        btnDelete.setTextSize(12);
        btnDelete.setTextColor(ThemeManager.getExpenseColor(this));
        btnDelete.setOnClickListener(v -> deleteSavingsGoal(docId));

        actionsRow.addView(btnContribute);
        actionsRow.addView(btnEdit);
        actionsRow.addView(btnDelete);
        card.addView(actionsRow);

        containerSavingsGoals.addView(card);
    }

    private void showAddContributionDialog(String docId, String title, double currentSaved) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_edit_monthly_budget);

        TextView tvTitle = dialog.findViewById(R.id.tvDialogMonthYear);
        EditText etDeposit = dialog.findViewById(R.id.etDialogMonthlyBudget);
        EditText etUnused = dialog.findViewById(R.id.etDialogAnnualSavingsTarget);
        Button btnCancel = dialog.findViewById(R.id.btnCancelBudgetDialog);
        Button btnSave = dialog.findViewById(R.id.btnSaveBudgetDialog);

        tvTitle.setText("Add Deposit to " + (title != null ? title : "Goal"));
        etDeposit.setHint("Deposit amount (₹)");
        etUnused.setVisibility(android.view.View.GONE);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String depStr = etDeposit.getText().toString().trim();
            if (depStr.isEmpty()) {
                Toast.makeText(this, "Enter deposit amount", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double deposit = Double.parseDouble(depStr);
                double newSavedTotal = currentSaved + deposit;

                Map<String, Object> update = new HashMap<>();
                update.put("savedAmount", newSavedTotal);
                update.put("updatedAt", System.currentTimeMillis());

                db.collection("savings_goals")
                        .document(docId)
                        .set(update, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener(aVoid -> {
                            FinancialRepository.getInstance().invalidateSavingsGoals();
                            Toast.makeText(SavingsGoalsActivity.this, "Contribution added!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            loadSavingsGoals(true);
                        });
            } catch (Exception e) {
                Toast.makeText(this, "Enter valid deposit amount", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void deleteSavingsGoal(String docId) {
        db.collection("savings_goals")
                .document(docId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    FinancialRepository.getInstance().invalidateSavingsGoals();
                    Toast.makeText(SavingsGoalsActivity.this, "Goal deleted", Toast.LENGTH_SHORT).show();
                    loadSavingsGoals(true);
                });
    }

    private void showAddOrEditGoalDialog(QueryDocumentSnapshot existingDoc) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_add_savings_goal);

        TextView tvTitle = dialog.findViewById(R.id.tvGoalDialogTitle);
        EditText etTitle = dialog.findViewById(R.id.etGoalTitle);
        EditText etTargetAmt = dialog.findViewById(R.id.etGoalTargetAmount);
        EditText etSavedAmt = dialog.findViewById(R.id.etGoalSavedAmount);
        EditText etTargetDate = dialog.findViewById(R.id.etGoalTargetDate);
        EditText etDesc = dialog.findViewById(R.id.etGoalDescription);
        Button btnCancel = dialog.findViewById(R.id.btnCancelGoalDialog);
        Button btnSave = dialog.findViewById(R.id.btnSaveGoalDialog);

        etTargetDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, day) -> {
                String d = day + "/" + (month + 1) + "/" + year;
                etTargetDate.setText(d);
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            dpd.show();
        });

        if (existingDoc != null) {
            tvTitle.setText("Edit Savings Goal");
            etTitle.setText(existingDoc.getString("title"));
            Double target = existingDoc.getDouble("targetAmount");
            if (target != null) etTargetAmt.setText(String.valueOf((long) (double) target));

            Double saved = existingDoc.getDouble("savedAmount");
            if (saved != null) etSavedAmt.setText(String.valueOf((long) (double) saved));

            etTargetDate.setText(existingDoc.getString("targetDate"));
            etDesc.setText(existingDoc.getString("description"));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String targetStr = etTargetAmt.getText().toString().trim();

            if (title.isEmpty() || targetStr.isEmpty()) {
                Toast.makeText(this, "Please enter goal title and target amount", Toast.LENGTH_SHORT).show();
                return;
            }

            double target = Double.parseDouble(targetStr);
            double saved = !etSavedAmt.getText().toString().trim().isEmpty() ? Double.parseDouble(etSavedAmt.getText().toString().trim()) : 0;
            String targetDate = etTargetDate.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();

            if (mAuth.getCurrentUser() == null) return;
            String userId = mAuth.getCurrentUser().getUid();

            Map<String, Object> goal = new HashMap<>();
            goal.put("userId", userId);
            goal.put("title", title);
            goal.put("targetAmount", target);
            goal.put("savedAmount", saved);
            goal.put("targetDate", targetDate);
            goal.put("description", desc);
            goal.put("updatedAt", System.currentTimeMillis());

            if (existingDoc == null) {
                goal.put("startDate", targetDate);
                goal.put("createdAt", System.currentTimeMillis());
                db.collection("savings_goals").add(goal)
                        .addOnSuccessListener(ref -> {
                            FinancialRepository.getInstance().invalidateSavingsGoals();
                            Toast.makeText(SavingsGoalsActivity.this, "Savings goal created!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            loadSavingsGoals(true);
                        });
            } else {
                db.collection("savings_goals").document(existingDoc.getId()).set(goal, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener(aVoid -> {
                            FinancialRepository.getInstance().invalidateSavingsGoals();
                            Toast.makeText(SavingsGoalsActivity.this, "Savings goal updated!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            loadSavingsGoals(true);
                        });
            }
        });

        dialog.show();
    }

    private String formatMoney(double amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        return "₹" + formatter.format(amount);
    }
}
