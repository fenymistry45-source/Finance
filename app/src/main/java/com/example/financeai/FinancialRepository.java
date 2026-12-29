package com.example.financeai;

import android.os.Handler;
import android.os.Looper;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FinancialRepository {

    private static FinancialRepository instance;
    private final FirebaseFirestore db;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    private final Map<String, List<QueryDocumentSnapshot>> cachedTransactionsMap = new HashMap<>();
    private final Map<String, Long> transactionsCacheTime = new HashMap<>();

    private final Map<String, DocumentSnapshot> cachedBudgetsMap = new HashMap<>();
    private final Map<String, Long> budgetsCacheTime = new HashMap<>();

    private final Map<String, List<QueryDocumentSnapshot>> cachedPurchasePlansMap = new HashMap<>();
    private final Map<String, Long> purchasePlansCacheTime = new HashMap<>();

    private final Map<String, List<QueryDocumentSnapshot>> cachedSavingsGoalsMap = new HashMap<>();
    private final Map<String, Long> savingsGoalsCacheTime = new HashMap<>();

    private final Map<String, DocumentSnapshot> cachedUserProfilesMap = new HashMap<>();
    private final Map<String, Long> userProfilesCacheTime = new HashMap<>();

    private static final long CACHE_EXPIRATION_MS = 60_000L; // 60 seconds cache TTL

    public interface OnDataLoadedListener<T> {
        void onLoaded(T data, boolean isFromCache);
    }

    public static class MonthlySummary {
        public double totalIncome = 0;
        public double totalExpense = 0;
        public double savings = 0;
        public List<QueryDocumentSnapshot> currentMonthTransactions = new ArrayList<>();
        public List<QueryDocumentSnapshot> recentTransactions = new ArrayList<>();
        public Map<String, Double> categoryExpenses = new HashMap<>();
    }

    public interface OnSummaryLoadedListener {
        void onLoaded(MonthlySummary summary, boolean isFromCache);
    }

    private FinancialRepository() {
        db = FirebaseFirestore.getInstance();
        executorService = Executors.newFixedThreadPool(4);
        mainHandler = new Handler(Looper.getMainLooper());
        try {
            FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                    .setPersistenceEnabled(true)
                    .build();
            db.setFirestoreSettings(settings);
        } catch (Exception ignored) {
            // Settings already initialized
        }
    }

    public static synchronized FinancialRepository getInstance() {
        if (instance == null) {
            instance = new FinancialRepository();
        }
        return instance;
    }

    public void clearCache() {
        cachedTransactionsMap.clear();
        transactionsCacheTime.clear();

        cachedBudgetsMap.clear();
        budgetsCacheTime.clear();

        cachedPurchasePlansMap.clear();
        purchasePlansCacheTime.clear();

        cachedSavingsGoalsMap.clear();
        savingsGoalsCacheTime.clear();

        cachedUserProfilesMap.clear();
        userProfilesCacheTime.clear();
    }

    public void invalidateTransactions() {
        cachedTransactionsMap.clear();
        transactionsCacheTime.clear();
    }

    public void invalidateBudgets() {
        cachedBudgetsMap.clear();
        budgetsCacheTime.clear();
    }

    public void invalidatePurchasePlans() {
        cachedPurchasePlansMap.clear();
        purchasePlansCacheTime.clear();
    }

    public void invalidateSavingsGoals() {
        cachedSavingsGoalsMap.clear();
        savingsGoalsCacheTime.clear();
    }

    public void invalidateUserProfile() {
        cachedUserProfilesMap.clear();
        userProfilesCacheTime.clear();
    }

    // =========================================================
    // USER PROFILE
    // =========================================================
    public void getUserProfile(String userId, boolean forceRefresh, OnDataLoadedListener<DocumentSnapshot> listener) {
        if (userId == null || userId.isEmpty()) {
            if (listener != null) listener.onLoaded(null, false);
            return;
        }

        long now = System.currentTimeMillis();
        Long lastTime = userProfilesCacheTime.get(userId);
        boolean isCacheValid = lastTime != null && (now - lastTime < CACHE_EXPIRATION_MS);

        if (!forceRefresh && isCacheValid && cachedUserProfilesMap.containsKey(userId)) {
            if (listener != null) listener.onLoaded(cachedUserProfilesMap.get(userId), true);
            return;
        }

        db.collection("users").document(userId)
                .get(Source.CACHE)
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        cachedUserProfilesMap.put(userId, doc);
                        userProfilesCacheTime.put(userId, System.currentTimeMillis());
                        if (listener != null) listener.onLoaded(doc, true);
                        fetchUserProfileFromServer(userId, listener);
                    } else {
                        fetchUserProfileFromServer(userId, listener);
                    }
                })
                .addOnFailureListener(e -> fetchUserProfileFromServer(userId, listener));
    }

    private void fetchUserProfileFromServer(String userId, OnDataLoadedListener<DocumentSnapshot> listener) {
        db.collection("users").document(userId)
                .get(Source.SERVER)
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        cachedUserProfilesMap.put(userId, doc);
                        userProfilesCacheTime.put(userId, System.currentTimeMillis());
                        if (listener != null) listener.onLoaded(doc, false);
                    } else {
                        if (listener != null) listener.onLoaded(null, false);
                    }
                })
                .addOnFailureListener(e -> {
                    if (listener != null) listener.onLoaded(cachedUserProfilesMap.get(userId), true);
                });
    }

    // =========================================================
    // TRANSACTIONS
    // =========================================================
    public void getTransactions(String userId, boolean forceRefresh, OnDataLoadedListener<List<QueryDocumentSnapshot>> listener) {
        if (userId == null || userId.isEmpty()) {
            if (listener != null) listener.onLoaded(new ArrayList<>(), false);
            return;
        }

        long now = System.currentTimeMillis();
        Long lastTime = transactionsCacheTime.get(userId);
        boolean isCacheValid = lastTime != null && (now - lastTime < CACHE_EXPIRATION_MS);

        if (!forceRefresh && isCacheValid && cachedTransactionsMap.containsKey(userId)) {
            if (listener != null) listener.onLoaded(cachedTransactionsMap.get(userId), true);
            return;
        }

        // Cache first
        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get(Source.CACHE)
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        List<QueryDocumentSnapshot> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc);
                        }
                        cachedTransactionsMap.put(userId, list);
                        transactionsCacheTime.put(userId, System.currentTimeMillis());
                        if (listener != null) listener.onLoaded(list, true);
                    }
                    fetchTransactionsFromServer(userId, listener);
                })
                .addOnFailureListener(e -> fetchTransactionsFromServer(userId, listener));
    }

    private void fetchTransactionsFromServer(String userId, OnDataLoadedListener<List<QueryDocumentSnapshot>> listener) {
        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get(Source.SERVER)
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<QueryDocumentSnapshot> list = new ArrayList<>();
                    if (queryDocumentSnapshots != null) {
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc);
                        }
                    }
                    cachedTransactionsMap.put(userId, list);
                    transactionsCacheTime.put(userId, System.currentTimeMillis());
                    if (listener != null) listener.onLoaded(list, false);
                })
                .addOnFailureListener(e -> {
                    if (listener != null && cachedTransactionsMap.containsKey(userId)) {
                        listener.onLoaded(cachedTransactionsMap.get(userId), true);
                    }
                });
    }

    // =========================================================
    // MONTHLY SUMMARY (COMPUTED OFF MAIN THREAD)
    // =========================================================
    public void getCurrentMonthSummary(String userId, boolean forceRefresh, OnSummaryLoadedListener listener) {
        getTransactions(userId, forceRefresh, (transactions, isFromCache) -> {
            executorService.execute(() -> {
                MonthlySummary summary = calculateMonthlySummary(transactions);
                mainHandler.post(() -> {
                    if (listener != null) listener.onLoaded(summary, isFromCache);
                });
            });
        });
    }

    private MonthlySummary calculateMonthlySummary(List<QueryDocumentSnapshot> allTransactions) {
        MonthlySummary summary = new MonthlySummary();
        if (allTransactions == null || allTransactions.isEmpty()) {
            return summary;
        }

        Calendar current = Calendar.getInstance();
        int currentMonth = current.get(Calendar.MONTH);
        int currentYear = current.get(Calendar.YEAR);

        for (QueryDocumentSnapshot doc : allTransactions) {
            if (!isTransactionInMonthYear(doc, currentMonth, currentYear)) {
                continue;
            }

            summary.currentMonthTransactions.add(doc);

            String type = doc.getString("type");
            Object amountObj = doc.get("amount");
            if (amountObj == null || type == null) continue;

            double amount = 0;
            try {
                amount = Double.parseDouble(amountObj.toString());
            } catch (Exception ignored) {
            }

            if ("income".equalsIgnoreCase(type)) {
                summary.totalIncome += amount;
            } else if ("expense".equalsIgnoreCase(type)) {
                summary.totalExpense += amount;
                String category = doc.getString("category");
                if (category == null || category.trim().isEmpty()) category = "Other";
                double oldVal = summary.categoryExpenses.getOrDefault(category, 0.0);
                summary.categoryExpenses.put(category, oldVal + amount);
            }
        }

        summary.savings = summary.totalIncome - summary.totalExpense;

        // Sort current month transactions by createdAt descending for recent transactions
        List<QueryDocumentSnapshot> sortedList = new ArrayList<>(summary.currentMonthTransactions);
        Collections.sort(sortedList, (d1, d2) -> {
            Long time1 = d1.getLong("createdAt");
            Long time2 = d2.getLong("createdAt");
            if (time1 == null) time1 = 0L;
            if (time2 == null) time2 = 0L;
            return time2.compareTo(time1);
        });

        int recentCount = Math.min(sortedList.size(), 5);
        for (int i = 0; i < recentCount; i++) {
            summary.recentTransactions.add(sortedList.get(i));
        }

        return summary;
    }

    public static boolean isTransactionInMonthYear(QueryDocumentSnapshot doc, int targetMonth, int targetYear) {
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

    // =========================================================
    // MONTHLY BUDGET
    // =========================================================
    public void getMonthlyBudget(String userId, int year, int month, boolean forceRefresh, OnDataLoadedListener<DocumentSnapshot> listener) {
        if (userId == null || userId.isEmpty()) {
            if (listener != null) listener.onLoaded(null, false);
            return;
        }

        String docId = userId + "_" + year + "_" + month;
        long now = System.currentTimeMillis();
        Long lastTime = budgetsCacheTime.get(docId);
        boolean isCacheValid = lastTime != null && (now - lastTime < CACHE_EXPIRATION_MS);

        if (!forceRefresh && isCacheValid && cachedBudgetsMap.containsKey(docId)) {
            if (listener != null) listener.onLoaded(cachedBudgetsMap.get(docId), true);
            return;
        }

        db.collection("budgets")
                .document(docId)
                .get(Source.CACHE)
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        cachedBudgetsMap.put(docId, doc);
                        budgetsCacheTime.put(docId, System.currentTimeMillis());
                        if (listener != null) listener.onLoaded(doc, true);
                        fetchMonthlyBudgetFromServer(userId, year, month, listener);
                    } else {
                        fetchMonthlyBudgetFromServer(userId, year, month, listener);
                    }
                })
                .addOnFailureListener(e -> fetchMonthlyBudgetFromServer(userId, year, month, listener));
    }

    private void fetchMonthlyBudgetFromServer(String userId, int year, int month, OnDataLoadedListener<DocumentSnapshot> listener) {
        String docId = userId + "_" + year + "_" + month;
        db.collection("budgets")
                .document(docId)
                .get(Source.SERVER)
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        cachedBudgetsMap.put(docId, doc);
                        budgetsCacheTime.put(docId, System.currentTimeMillis());
                        if (listener != null) listener.onLoaded(doc, false);
                    } else {
                        if (listener != null) listener.onLoaded(null, false);
                    }
                })
                .addOnFailureListener(e -> {
                    if (listener != null && cachedBudgetsMap.containsKey(docId)) {
                        listener.onLoaded(cachedBudgetsMap.get(docId), true);
                    }
                });
    }

    // =========================================================
    // PURCHASE PLANS
    // =========================================================
    public void getPurchasePlans(String userId, boolean forceRefresh, OnDataLoadedListener<List<QueryDocumentSnapshot>> listener) {
        if (userId == null || userId.isEmpty()) {
            if (listener != null) listener.onLoaded(new ArrayList<>(), false);
            return;
        }

        long now = System.currentTimeMillis();
        Long lastTime = purchasePlansCacheTime.get(userId);
        boolean isCacheValid = lastTime != null && (now - lastTime < CACHE_EXPIRATION_MS);

        if (!forceRefresh && isCacheValid && cachedPurchasePlansMap.containsKey(userId)) {
            if (listener != null) listener.onLoaded(cachedPurchasePlansMap.get(userId), true);
            return;
        }

        db.collection("purchase_plans")
                .whereEqualTo("userId", userId)
                .get(Source.CACHE)
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        List<QueryDocumentSnapshot> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc);
                        }
                        cachedPurchasePlansMap.put(userId, list);
                        purchasePlansCacheTime.put(userId, System.currentTimeMillis());
                        if (listener != null) listener.onLoaded(list, true);
                    }
                    fetchPurchasePlansFromServer(userId, listener);
                })
                .addOnFailureListener(e -> fetchPurchasePlansFromServer(userId, listener));
    }

    private void fetchPurchasePlansFromServer(String userId, OnDataLoadedListener<List<QueryDocumentSnapshot>> listener) {
        db.collection("purchase_plans")
                .whereEqualTo("userId", userId)
                .get(Source.SERVER)
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<QueryDocumentSnapshot> list = new ArrayList<>();
                    if (queryDocumentSnapshots != null) {
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc);
                        }
                    }
                    cachedPurchasePlansMap.put(userId, list);
                    purchasePlansCacheTime.put(userId, System.currentTimeMillis());
                    if (listener != null) listener.onLoaded(list, false);
                })
                .addOnFailureListener(e -> {
                    if (listener != null && cachedPurchasePlansMap.containsKey(userId)) {
                        listener.onLoaded(cachedPurchasePlansMap.get(userId), true);
                    }
                });
    }

    // =========================================================
    // SAVINGS GOALS
    // =========================================================
    public void getSavingsGoals(String userId, boolean forceRefresh, OnDataLoadedListener<List<QueryDocumentSnapshot>> listener) {
        if (userId == null || userId.isEmpty()) {
            if (listener != null) listener.onLoaded(new ArrayList<>(), false);
            return;
        }

        long now = System.currentTimeMillis();
        Long lastTime = savingsGoalsCacheTime.get(userId);
        boolean isCacheValid = lastTime != null && (now - lastTime < CACHE_EXPIRATION_MS);

        if (!forceRefresh && isCacheValid && cachedSavingsGoalsMap.containsKey(userId)) {
            if (listener != null) listener.onLoaded(cachedSavingsGoalsMap.get(userId), true);
            return;
        }

        db.collection("savings_goals")
                .whereEqualTo("userId", userId)
                .get(Source.CACHE)
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        List<QueryDocumentSnapshot> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc);
                        }
                        cachedSavingsGoalsMap.put(userId, list);
                        savingsGoalsCacheTime.put(userId, System.currentTimeMillis());
                        if (listener != null) listener.onLoaded(list, true);
                    }
                    fetchSavingsGoalsFromServer(userId, listener);
                })
                .addOnFailureListener(e -> fetchSavingsGoalsFromServer(userId, listener));
    }

    private void fetchSavingsGoalsFromServer(String userId, OnDataLoadedListener<List<QueryDocumentSnapshot>> listener) {
        db.collection("savings_goals")
                .whereEqualTo("userId", userId)
                .get(Source.SERVER)
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<QueryDocumentSnapshot> list = new ArrayList<>();
                    if (queryDocumentSnapshots != null) {
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc);
                        }
                    }
                    cachedSavingsGoalsMap.put(userId, list);
                    savingsGoalsCacheTime.put(userId, System.currentTimeMillis());
                    if (listener != null) listener.onLoaded(list, false);
                })
                .addOnFailureListener(e -> {
                    if (listener != null && cachedSavingsGoalsMap.containsKey(userId)) {
                        listener.onLoaded(cachedSavingsGoalsMap.get(userId), true);
                    }
                });
    }

    public ExecutorService getExecutorService() {
        return executorService;
    }

    public Handler getMainHandler() {
        return mainHandler;
    }
}
