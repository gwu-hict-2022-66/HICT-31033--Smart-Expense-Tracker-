package com.example.smartexpensetracker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class SyncWorker extends Worker {
    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        String userId = getInputData().getString("userId");
        if (userId == null) return Result.failure();
        if (FirebaseAuth.getInstance().getCurrentUser() == null
                || !userId.equals(FirebaseAuth.getInstance().getCurrentUser().getUid())) {
            return Result.success();
        }

        ExpenseDatabase database = ExpenseDatabase.getInstance(getApplicationContext());
        TransactionDao transactions = database.transactionDao();
        BudgetDao budgets = database.budgetDao();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        CollectionReference transactionCollection = firestore.collection("users")
                .document(userId).collection("transactions");
        CollectionReference budgetCollection = firestore.collection("users")
                .document(userId).collection("budgets");

        try {
            for (TransactionEntity local : transactions.getUnsynced(userId)) {
                if (local.deleted) {
                    Tasks.await(transactionCollection.document(local.id).delete(),
                            30, TimeUnit.SECONDS);
                    transactions.deleteById(local.id, userId);
                    continue;
                }
                DocumentSnapshot remote = Tasks.await(
                        transactionCollection.document(local.id).get(), 30, TimeUnit.SECONDS);
                if (remote.exists() && remote.getLong("updatedAt") != null
                        && remote.getLong("updatedAt") > local.updatedAt) {
                    transactions.insert(transactionFrom(remote, userId));
                } else {
                    Tasks.await(transactionCollection.document(local.id).set(
                            transactionMap(local)), 30, TimeUnit.SECONDS);
                    transactions.markSynced(local.id, userId);
                }
            }

            List<DocumentSnapshot> remoteTransactions = Tasks.await(
                    transactionCollection.get(), 30, TimeUnit.SECONDS).getDocuments();
            for (DocumentSnapshot remote : remoteTransactions) {
                TransactionEntity cloud = transactionFrom(remote, userId);
                TransactionEntity local = transactions.findById(cloud.id, userId);
                if (local == null || (!local.deleted && cloud.updatedAt > local.updatedAt)) {
                    transactions.insert(cloud);
                } else if (local.deleted) {
                    Tasks.await(transactionCollection.document(local.id).delete(),
                            30, TimeUnit.SECONDS);
                    transactions.deleteById(local.id, userId);
                }
            }

            for (BudgetEntity local : budgets.getUnsynced(userId)) {
                DocumentSnapshot remote = Tasks.await(
                        budgetCollection.document(local.monthKey).get(), 30, TimeUnit.SECONDS);
                if (remote.exists() && remote.getLong("updatedAt") != null
                        && remote.getLong("updatedAt") > local.updatedAt) {
                    budgets.insert(budgetFrom(remote, userId));
                } else {
                    Tasks.await(budgetCollection.document(local.monthKey).set(
                            budgetMap(local)), 30, TimeUnit.SECONDS);
                    budgets.markSynced(local.id);
                }
            }

            List<DocumentSnapshot> remoteBudgets = Tasks.await(
                    budgetCollection.get(), 30, TimeUnit.SECONDS).getDocuments();
            for (DocumentSnapshot remote : remoteBudgets) {
                BudgetEntity cloud = budgetFrom(remote, userId);
                BudgetEntity local = budgets.getByMonthSync(userId, cloud.monthKey);
                if (local == null || cloud.updatedAt > local.updatedAt) {
                    budgets.insert(cloud);
                }
            }
            return Result.success();
        } catch (Exception e) {
            android.util.Log.w("SyncWorker", "Cloud sync failed; WorkManager will retry", e);
            return Result.retry();
        }
    }

    private static Map<String, Object> transactionMap(TransactionEntity item) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("id", item.id);
        fields.put("userId", item.userId);
        fields.put("amount", item.amount);
        fields.put("type", item.type);
        fields.put("category", item.category);
        fields.put("note", item.note);
        fields.put("dateMillis", item.dateMillis);
        fields.put("updatedAt", item.updatedAt);
        return fields;
    }

    private static TransactionEntity transactionFrom(DocumentSnapshot snapshot, String userId) {
        String category = snapshot.getString("category");
        String type = snapshot.getString("type");
        return new TransactionEntity(snapshot.getId(), userId,
                value(snapshot.getDouble("amount")),
                TransactionData.normalizeType(type == null ? "EXPENSE" : type),
                category == null ? "Other" : category,
                snapshot.getString("note") == null ? "" : snapshot.getString("note"),
                valueLong(snapshot.getLong("dateMillis")),
                valueLong(snapshot.getLong("updatedAt")), true, false);
    }

    private static Map<String, Object> budgetMap(BudgetEntity budget) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("id", budget.monthKey);
        fields.put("userId", budget.userId);
        fields.put("monthKey", budget.monthKey);
        fields.put("totalLimit", budget.totalLimit);
        fields.put("categoryLimits", budget.categoryLimits);
        fields.put("updatedAt", budget.updatedAt);
        return fields;
    }

    private static BudgetEntity budgetFrom(DocumentSnapshot snapshot, String userId) {
        String monthKey = snapshot.getString("monthKey");
        if (monthKey == null) monthKey = snapshot.getId();
        String categoryLimits = snapshot.getString("categoryLimits");
        Double total = snapshot.getDouble("totalLimit");
        return new BudgetEntity(BudgetEntity.rowId(userId, monthKey),
                userId, monthKey, total == null ? 0 : total,
                categoryLimits == null ? "{}" : categoryLimits,
                valueLong(snapshot.getLong("updatedAt")), true);
    }

    private static double value(Double value) {
        return value == null ? 0 : value;
    }

    private static long valueLong(Long value) {
        return value == null ? 0 : value;
    }
}
