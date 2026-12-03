package com.example.smartexpensetracker;

import android.Manifest;
import android.content.res.ColorStateList;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BudgetActivity extends AuthenticatedActivity {
    private static final String[] CATEGORY_NAMES = {
            "Food", "Transport", "Shopping", "Bills", "Fun", "Other"
    };
    private static final int[] CATEGORY_FIELD_IDS = {
            R.id.etBudgetFood, R.id.etBudgetTransport, R.id.etBudgetShopping,
            R.id.etBudgetBills, R.id.etBudgetFun, R.id.etBudgetOther
    };

    private EditText totalLimitField;
    private EditText[] categoryLimitFields;
    private TextView statusView;
    private TextView spentView;
    private TextView remainingView;
    private TextView utilizationView;
    private ProgressBar progressBar;
    private BudgetEntity budget;
    private List<TransactionEntity> transactions;
    private double spent;
    private String userId;
    private String monthKey;
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthentication()) return;
        setContentView(R.layout.activity_budget);

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> { });
        requestNotificationPermission();

        userId = AppData.getUserId();
        monthKey = new SimpleDateFormat("yyyy-MM", Locale.US)
                .format(Calendar.getInstance().getTime());
        totalLimitField = findViewById(R.id.etBudgetAmount);
        categoryLimitFields = new EditText[CATEGORY_FIELD_IDS.length];
        for (int i = 0; i < CATEGORY_FIELD_IDS.length; i++) {
            categoryLimitFields[i] = findViewById(CATEGORY_FIELD_IDS[i]);
        }
        statusView = findViewById(R.id.tvBudgetStatus);
        spentView = findViewById(R.id.tvTotalSpent);
        remainingView = findViewById(R.id.tvRemainingBudget);
        utilizationView = findViewById(R.id.tvBudgetUtilization);
        progressBar = findViewById(R.id.progressBudget);
        String displayMonth = new SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(Calendar.getInstance().getTime());
        ((TextView) findViewById(R.id.tvBudgetMonth)).setText(
                getString(R.string.budget_period_message, displayMonth));

        ExpenseRepository repository = ExpenseRepository.getInstance(this);
        repository.getBudget(userId, monthKey).observe(this, this::showBudget);
        long[] bounds = TransactionData.monthBounds(Calendar.getInstance());
        repository.getTransactionsForMonth(userId, bounds[0], bounds[1])
                .observe(this, values -> {
                    transactions = values;
                    updateSpending();
                });
        ((Button) findViewById(R.id.btnSaveBudget)).setOnClickListener(v -> saveBudget());
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void showBudget(BudgetEntity value) {
        budget = value;
        if (value != null) {
            totalLimitField.setText(String.valueOf(value.totalLimit));
            try {
                JSONObject limits = new JSONObject(value.categoryLimits);
                for (int i = 0; i < CATEGORY_NAMES.length; i++) {
                    if (limits.has(CATEGORY_NAMES[i])) {
                        categoryLimitFields[i].setText(
                                String.valueOf(limits.optDouble(CATEGORY_NAMES[i])));
                    }
                }
            } catch (Exception e) {
                statusView.setText(R.string.category_limit_load_error);
            }
        }
        updateSpending();
    }

    private void saveBudget() {
        String value = totalLimitField.getText().toString().trim();
        if (value.isEmpty()) {
            totalLimitField.setError(getString(R.string.enter_monthly_budget));
            return;
        }
        double totalLimit;
        try {
            totalLimit = Double.parseDouble(value);
        } catch (NumberFormatException e) {
            totalLimitField.setError(getString(R.string.budget_invalid_amount));
            return;
        }
        if (!Double.isFinite(totalLimit) || totalLimit <= 0) {
            totalLimitField.setError(getString(R.string.budget_positive));
            return;
        }

        try {
            JSONObject limits = new JSONObject();
            for (int i = 0; i < CATEGORY_NAMES.length; i++) {
                String categoryValue = categoryLimitFields[i].getText().toString().trim();
                if (categoryValue.isEmpty()) continue;
                double limit = Double.parseDouble(categoryValue);
                if (!Double.isFinite(limit) || limit <= 0) {
                    categoryLimitFields[i].setError(getString(R.string.category_limit_invalid));
                    return;
                }
                limits.put(CATEGORY_NAMES[i], limit);
            }
            findViewById(R.id.btnSaveBudget).setEnabled(false);
            ExpenseRepository.getInstance(this).saveBudget(new BudgetEntity(
                    BudgetEntity.rowId(userId, monthKey),
                    userId, monthKey, totalLimit, limits.toString(),
                    System.currentTimeMillis(), false), failure -> {
                findViewById(R.id.btnSaveBudget).setEnabled(true);
                if (failure != null) {
                    Toast.makeText(this, R.string.save_budget_error, Toast.LENGTH_LONG).show();
                    return;
                }
                statusView.setText(R.string.budget_saved);
            });
        } catch (Exception e) {
            Toast.makeText(this, R.string.save_budget_error, Toast.LENGTH_LONG).show();
        }
    }

    private void updateSpending() {
        if (spentView == null) return;
        spent = 0;
        if (transactions != null) {
            for (TransactionEntity transaction : transactions) {
                if ("EXPENSE".equals(transaction.type)) spent += transaction.amount;
            }
        }
        double limit = budget == null ? 0 : budget.totalLimit;
        double remaining = limit - spent;
        double utilization = limit > 0 ? spent / limit * 100 : 0;
        spentView.setText(getString(R.string.total_spent,
                TransactionData.formatCurrency(this, spent)));
        remainingView.setText(getString(R.string.remaining_budget,
                TransactionData.formatCurrency(this, remaining)));
        remainingView.setTextColor(getColor(
                remaining < 0 ? R.color.expense_red : R.color.income_green));
        utilizationView.setText(getString(R.string.budget_used, utilization));
        progressBar.setProgress((int) Math.min(100, Math.max(0, Math.round(utilization))));
        progressBar.setProgressTintList(ColorStateList.valueOf(getColor(
                utilization >= 90 ? R.color.warning_orange : R.color.primary_blue)));
    }
}
