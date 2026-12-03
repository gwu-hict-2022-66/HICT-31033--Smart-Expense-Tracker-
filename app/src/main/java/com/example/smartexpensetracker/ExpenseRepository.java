package com.example.smartexpensetracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ExpenseRepository {
    private static volatile ExpenseRepository instance;
    private final Context context;
    private final ExpenseDatabase database;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private ExpenseRepository(Context context) {
        this.context = context.getApplicationContext();
        database = ExpenseDatabase.getInstance(context);
    }

    public static ExpenseRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (ExpenseRepository.class) {
                if (instance == null) instance = new ExpenseRepository(context);
            }
        }
        return instance;
    }

    public void migrateLegacyData(String userId) {
        if (userId == null) return;
        executor.execute(() -> {
            SharedPreferences preferences = context.getSharedPreferences(
                    "ExpenseData_" + userId, Context.MODE_PRIVATE);
            if (preferences.getBoolean("room_migrated", false)) return;
            List<TransactionEntity> transactions = new ArrayList<>();
            try {
                JSONArray legacy = new JSONArray(preferences.getString("transactions", "[]"));
                for (int i = 0; i < legacy.length(); i++) {
                    JSONObject item = legacy.getJSONObject(i);
                    String date = item.optString("date", "");
                    long dateMillis = parseDate(date);
                    transactions.add(new TransactionEntity(
                            item.optString("transaction_id", UUID.randomUUID().toString()),
                            userId,
                            item.optDouble("amount", 0),
                            TransactionData.normalizeType(item.optString("type")),
                            TransactionData.canonicalCategory(item.optString("category", "Other")),
                            item.optString("note", item.optString("description", "")),
                            dateMillis,
                            item.optLong("updated_timestamp", System.currentTimeMillis()),
                            false, false));
                }
                database.transactionDao().insertAll(transactions);
                float legacyBudget = preferences.getFloat("monthlyBudget", 0);
                if (legacyBudget > 0) {
                    String monthKey = new SimpleDateFormat("yyyy-MM", Locale.US)
                            .format(new java.util.Date());
                    if (database.budgetDao().getByMonthSync(userId, monthKey) == null) {
                        database.budgetDao().insert(new BudgetEntity(
                                BudgetEntity.rowId(userId, monthKey),
                                userId, monthKey, legacyBudget, "{}",
                                System.currentTimeMillis(), false));
                    }
                }
                preferences.edit().putBoolean("room_migrated", true).apply();
                if (!transactions.isEmpty() || legacyBudget > 0) {
                    SyncScheduler.enqueueSync(context, userId);
                }
            } catch (Exception e) {
                android.util.Log.e("ExpenseRepository", "Legacy data migration failed", e);
            }
        });
    }

    public LiveData<List<TransactionEntity>> getTransactions(String userId) {
        migrateLegacyData(userId);
        return database.transactionDao().getAll(userId);
    }

    public LiveData<TransactionEntity> observeTransaction(String id, String userId) {
        return database.transactionDao().observeById(id, userId);
    }

    public LiveData<List<TransactionEntity>> getFilteredTransactions(
            String userId, String type, String category) {
        migrateLegacyData(userId);
        return database.transactionDao().getFiltered(userId, type, category);
    }

    public LiveData<List<TransactionEntity>> getTransactionsForMonth(
            String userId, long start, long end) {
        migrateLegacyData(userId);
        return database.transactionDao().getByMonth(userId, start, end);
    }

    public LiveData<List<CategorySpending>> getCategorySpending(
            String userId, long start, long end) {
        return database.transactionDao().spendingByCategory(userId, start, end);
    }

    public LiveData<BudgetEntity> getBudget(String userId, String monthKey) {
        migrateLegacyData(userId);
        return database.budgetDao().getByMonth(userId, monthKey);
    }

    public LiveData<Double> getIncome(String userId, long start, long end) {
        return database.transactionDao().totalIncome(userId, start, end);
    }

    public LiveData<Double> getExpenses(String userId, long start, long end) {
        return database.transactionDao().totalExpenses(userId, start, end);
    }

    public void saveTransaction(TransactionEntity transaction, Consumer<Exception> callback) {
        executor.execute(() -> {
            Exception failure = null;
            try {
                database.transactionDao().insert(transaction);
                SyncScheduler.enqueueSync(context, transaction.userId);
                BudgetCheckScheduler.enqueue(context, transaction.userId);
            } catch (RuntimeException e) {
                failure = e;
                android.util.Log.e("ExpenseRepository", "Transaction save failed", e);
            }
            deliverResult(callback, failure);
        });
    }

    public void deleteTransaction(TransactionEntity transaction, Consumer<Exception> callback) {
        executor.execute(() -> {
            Exception failure = null;
            try {
                database.transactionDao().markDeleted(transaction.id,
                        transaction.userId, System.currentTimeMillis());
                SyncScheduler.enqueueSync(context, transaction.userId);
                BudgetCheckScheduler.enqueue(context, transaction.userId);
            } catch (RuntimeException e) {
                failure = e;
                android.util.Log.e("ExpenseRepository", "Transaction delete failed", e);
            }
            deliverResult(callback, failure);
        });
    }

    public void saveBudget(BudgetEntity budget, Consumer<Exception> callback) {
        executor.execute(() -> {
            Exception failure = null;
            try {
                database.budgetDao().insert(budget);
                SyncScheduler.enqueueSync(context, budget.userId);
                BudgetCheckScheduler.enqueue(context, budget.userId);
            } catch (RuntimeException e) {
                failure = e;
                android.util.Log.e("ExpenseRepository", "Budget save failed", e);
            }
            deliverResult(callback, failure);
        });
    }

    private static void deliverResult(Consumer<Exception> callback, Exception failure) {
        if (callback != null) {
            Exception result = failure;
            new Handler(Looper.getMainLooper()).post(() -> callback.accept(result));
        }
    }

    static long parseDate(String value) {
        try {
            String[] parts = value.split("-");
            Calendar calendar = Calendar.getInstance();
            calendar.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[2]), 0, 0, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            return calendar.getTimeInMillis();
        } catch (Exception e) {
            return System.currentTimeMillis();
        }
    }
}
