package com.example.smartexpensetracker;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

public class TransactionsActivity extends AuthenticatedActivity {
    private LinearLayout transactionList;
    private TextView transactionCount;
    private List<TransactionEntity> allTransactions = new ArrayList<>();
    private String selectedType;
    private String selectedCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthentication()) return;
        setContentView(R.layout.activity_transactions);

        transactionList = findViewById(R.id.transactionList);
        transactionCount = findViewById(R.id.tvTransactionCount);
        findViewById(R.id.btnAddFromTransactions).setOnClickListener(v ->
                startActivity(new Intent(this, AddTransactionActivity.class)));
        ChipGroup typeChips = findViewById(R.id.chipGroupType);
        ChipGroup categoryChips = findViewById(R.id.chipGroupCategory);
        typeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int checked = group.getCheckedChipId();
            selectedType = checked == R.id.chipTypeIncome ? "INCOME"
                    : checked == R.id.chipTypeExpense ? "EXPENSE" : null;
            renderTransactions();
        });
        categoryChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int checked = group.getCheckedChipId();
            selectedCategory = checked == R.id.chipCategoryAll ? null
                    : checked == R.id.chipCategoryFood ? "Food"
                    : checked == R.id.chipCategoryTransport ? "Transport"
                    : checked == R.id.chipCategoryShopping ? "Shopping"
                    : checked == R.id.chipCategoryBills ? "Bills"
                    : checked == R.id.chipCategoryFun ? "Fun"
                    : checked == R.id.chipCategoryOther ? "Other" : null;
            renderTransactions();
        });
        findViewById(R.id.btnClearFilters).setOnClickListener(v -> {
            typeChips.check(R.id.chipTypeAll);
            categoryChips.check(R.id.chipCategoryAll);
        });

        String userId = AppData.getUserId();
        ExpenseRepository.getInstance(this).getTransactions(userId)
                .observe(this, transactions -> {
                    allTransactions = transactions == null ? new ArrayList<>() : transactions;
                    renderTransactions();
                });
    }

    private void renderTransactions() {
        if (transactionList == null) return;
        transactionList.removeAllViews();
        int displayed = 0;
        for (TransactionEntity transaction : allTransactions) {
            if (selectedType != null && !selectedType.equals(transaction.type)) continue;
            if (selectedCategory != null && !selectedCategory.equals(transaction.category)) continue;
            addTransactionCard(transaction);
            displayed++;
        }
        if (displayed == 0) {
            addMessage(allTransactions.isEmpty()
                    ? R.string.no_transactions_yet : R.string.no_matching_transactions);
        }
        transactionCount.setText(getString(R.string.transaction_count, displayed));
    }

    private void addTransactionCard(TransactionEntity transaction) {
        boolean income = "INCOME".equals(transaction.type);
        View row = LayoutInflater.from(this).inflate(
                R.layout.item_transaction, transactionList, false);
        ImageView typeIcon = row.findViewById(R.id.ivTransactionTypeIcon);
        TextView categoryView = row.findViewById(R.id.tvTransactionCategory);
        TextView metaView = row.findViewById(R.id.tvTransactionMeta);
        TextView amountView = row.findViewById(R.id.tvTransactionAmount);
        TextView noteView = row.findViewById(R.id.tvTransactionNote);
        MaterialButton editButton = row.findViewById(R.id.btnEditTransaction);
        MaterialButton deleteButton = row.findViewById(R.id.btnDeleteTransaction);

        int typeColor = getColor(income ? R.color.income_green : R.color.expense_red);
        typeIcon.setImageResource(income ? R.drawable.ic_add_income : R.drawable.ic_add_expense);
        typeIcon.setColorFilter(typeColor);
        typeIcon.setBackgroundResource(income
                ? R.drawable.bg_income_card : R.drawable.bg_expense_card);
        categoryView.setText(transaction.category);
        metaView.setText(getString(R.string.transaction_date,
                TransactionData.formatDate(transaction.dateMillis)));
        amountView.setText(getString(R.string.signed_amount,
                income ? "+" : "-", TransactionData.formatCurrency(this, transaction.amount)));
        amountView.setTextColor(typeColor);
        if (!transaction.note.isEmpty()) {
            noteView.setText(transaction.note);
            noteView.setVisibility(View.VISIBLE);
        }
        transactionList.addView(row);
        editButton.setOnClickListener(v -> {
            Intent edit = new Intent(this, EditTransactionActivity.class);
            edit.putExtra(EditTransactionActivity.EXTRA_ID, transaction.id);
            startActivity(edit);
        });
        deleteButton.setOnClickListener(v -> EditTransactionActivity.confirmDelete(
                this, transaction, () -> { }));
    }

    private void addMessage(int message) {
        TextView empty = new TextView(this);
        empty.setText(message);
        empty.setTextSize(15);
        empty.setGravity(android.view.Gravity.CENTER);
        empty.setBackgroundResource(R.drawable.bg_card);
        empty.setPadding(20, 24, 20, 24);
        transactionList.addView(empty);
    }
}
