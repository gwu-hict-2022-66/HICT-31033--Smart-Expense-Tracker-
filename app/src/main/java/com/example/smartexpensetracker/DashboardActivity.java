package com.example.smartexpensetracker;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DashboardActivity extends AuthenticatedActivity {
    Button btnSetBudget;
    Button btnMonthlyReport;

    TextView tvRecentTransactions;
    TextView tvTotalBalance;
    TextView tvTotalIncome;
    TextView tvTotalExpenses;
    ExpensePieChartView expensePieChart;
    View chartEmptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthentication()) return;
        setContentView(R.layout.activity_dashboard);
        String userId = AppData.getUserId();
        ExpenseRepository repository = ExpenseRepository.getInstance(this);
        repository.migrateLegacyData(userId);
        SyncScheduler.scheduleForUser(this, userId);
        BudgetCheckScheduler.schedule(this, userId);
        btnSetBudget = findViewById(R.id.btnSetBudget);

        btnSetBudget.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this,
                    BudgetActivity.class);
            startActivity(intent);
        });
        btnMonthlyReport = findViewById(R.id.btnMonthlyReport);

        btnMonthlyReport.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this,
                    MonthlyReportActivity.class);
            startActivity(intent);
        });

        tvRecentTransactions = findViewById(R.id.tvRecentTransactions);
        tvTotalBalance = findViewById(R.id.tvTotalBalance);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpenses = findViewById(R.id.tvTotalExpenses);
        expensePieChart = findViewById(R.id.expensePieChart);
        chartEmptyState = findViewById(R.id.tvChartEmptyState);

        findViewById(R.id.fabAddTransaction).setOnClickListener(v ->
                startActivity(new Intent(this, AddTransactionActivity.class)));
        findViewById(R.id.btnQuickIncome).setOnClickListener(v ->
                openAddTransaction("INCOME"));
        findViewById(R.id.btnQuickExpense).setOnClickListener(v ->
                openAddTransaction("EXPENSE"));
        findViewById(R.id.btnViewAllTransactions).setOnClickListener(v ->
                startActivity(new Intent(this, TransactionsActivity.class)));

        BottomNavigationView navigation = findViewById(R.id.dashboardNavigation);
        navigation.setSelectedItemId(R.id.nav_home);
        navigation.setOnItemSelectedListener(item -> {
            Class<?> destination;
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                return true;
            } else if (itemId == R.id.nav_transactions) {
                destination = TransactionsActivity.class;
            } else if (itemId == R.id.nav_reports) {
                destination = MonthlyReportActivity.class;
            } else if (itemId == R.id.nav_budget) {
                destination = BudgetActivity.class;
            } else if (itemId == R.id.nav_settings) {
                destination = ProfileSettingsActivity.class;
            } else {
                return false;
            }
            startActivity(new Intent(this, destination));
            return true;
        });
        observeTransactions();
    }

    private void openAddTransaction(String type) {
        Intent intent = new Intent(this, AddTransactionActivity.class);
        intent.putExtra(AddTransactionActivity.EXTRA_TYPE, type);
        startActivity(intent);
    }

    private void observeTransactions() {
        String userId = AppData.getUserId();
        if (userId == null) return;
        ExpenseRepository.getInstance(this).getTransactions(userId)
                .observe(this, transactions -> {
                    if (transactions == null) return;
            StringBuilder result = new StringBuilder();

            double income = 0;
            double expenses = 0;

            float[] categoryAmounts = new float[TransactionData.CATEGORIES.length];
            int recentCount = 0;

            for (int i = 0; i < transactions.size(); i++) {
                TransactionEntity item = transactions.get(i);
                String type = TransactionData.normalizeType(item.type);
                String category = item.category;
                double amount = item.amount;
                String note = item.note;

                if (type.equals("INCOME")) {
                    income += amount;
                } else {
                    expenses += amount;
                    categoryAmounts[TransactionData.categoryIndex(category)] += amount;
                }

                if (recentCount < 5) {
                    result.append(getString(R.string.recent_transaction_line,
                            getString(type.equals("INCOME")
                                    ? R.string.income_short : R.string.expense_short),
                            category + "  ·  " + TransactionData.formatDate(item.dateMillis),
                            type.equals("INCOME") ? "+" : "-",
                            TransactionData.formatCurrency(this, amount)));

                    if (!note.isEmpty()) result.append("  ·  ").append(note);

                    result.append("\n\n");
                    recentCount++;
                }
            }

            double balance = income - expenses;

            tvTotalIncome.setText(getString(R.string.total_income_amount,
                    TransactionData.formatCurrency(this, income)));

            tvTotalExpenses.setText(getString(R.string.total_expenses_amount,
                    TransactionData.formatCurrency(this, expenses)));

            tvTotalBalance.setText(TransactionData.formatCurrency(this, balance));

            expensePieChart.setAmounts(categoryAmounts);
            chartEmptyState.setVisibility(expenses > 0 ? View.GONE : View.VISIBLE);

            if (transactions.isEmpty()) {
                tvRecentTransactions.setText(
                        R.string.dashboard_empty_state);
            } else {
                tvRecentTransactions.setText(result.toString().trim());
            }
                });
    }
}