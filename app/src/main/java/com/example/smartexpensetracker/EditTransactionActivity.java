package com.example.smartexpensetracker;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class EditTransactionActivity extends AuthenticatedActivity {
    public static final String EXTRA_ID = "transaction_id";

    private EditText amountField;
    private Spinner categorySpinner;
    private EditText noteField;
    private RadioGroup typeGroup;
    private Button dateButton;
    private Button saveButton;
    private TextView selectedDateView;
    private final Calendar selectedDate = Calendar.getInstance();
    private TransactionEntity transaction;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthentication()) return;
        setContentView(R.layout.activity_add_transaction);

        String transactionId = getIntent().getStringExtra(EXTRA_ID);
        amountField = findViewById(R.id.etTransactionAmount);
        categorySpinner = findViewById(R.id.etTransactionCategory);
        noteField = findViewById(R.id.etTransactionNote);
        typeGroup = findViewById(R.id.rgTransactionType);
        dateButton = findViewById(R.id.btnSelectTransactionDate);
        selectedDateView = findViewById(R.id.tvSelectedTransactionDate);
        saveButton = findViewById(R.id.btnSaveTransaction);
        Button deleteButton = findViewById(R.id.btnDeleteTransaction);
        ((TextView) findViewById(R.id.tvTransactionTitle)).setText(R.string.transaction_title_edit);
        saveButton.setText(R.string.save_changes);
        deleteButton.setVisibility(android.view.View.VISIBLE);

        String[] categories = getResources().getStringArray(R.array.transaction_categories);
        String[] categoryOptions = new String[categories.length + 1];
        categoryOptions[0] = getString(R.string.category_prompt);
        System.arraycopy(categories, 0, categoryOptions, 1, categories.length);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoryOptions);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        dateButton.setOnClickListener(v -> showDatePicker());
        ExpenseRepository.getInstance(this).observeTransaction(
                        transactionId, AppData.getUserId())
                .observe(this, item -> {
                    if (item == null || item.deleted) {
                        Toast.makeText(this, R.string.transaction_not_found,
                                Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    transaction = item;
                    populateFields(item);
                });
        saveButton.setOnClickListener(v -> saveChanges());
        deleteButton.setOnClickListener(v -> {
            if (transaction != null) {
                confirmDelete(this, transaction, this::finish);
            }
        });
    }

    private void populateFields(TransactionEntity item) {
        try {
            amountField.setText(String.valueOf(item.amount));
            categorySpinner.setSelection(TransactionData.categoryIndex(
                    item.category) + 1);
            noteField.setText(item.note);
            typeGroup.check("INCOME".equalsIgnoreCase(item.type)
                    ? R.id.rbIncome : R.id.rbExpense);
            selectedDate.setTimeInMillis(item.dateMillis);
            showSelectedDate();
        } catch (Exception e) {
            Toast.makeText(this, R.string.load_transaction_error, Toast.LENGTH_LONG).show();
        }
    }

    private void showDatePicker() {
        new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    showSelectedDate();
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showSelectedDate() {
        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(selectedDate.getTime());
        selectedDateView.setText(date);
        dateButton.setText(getString(R.string.transaction_date, date));
    }

    private void saveChanges() {
        String amountText = amountField.getText().toString().trim();
        if (amountText.isEmpty()) {
            amountField.setError(getString(R.string.enter_amount));
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            amountField.setError(getString(R.string.invalid_amount));
            return;
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            amountField.setError(getString(R.string.amount_positive));
            return;
        }
        if (categorySpinner.getSelectedItemPosition() == 0) {
            Toast.makeText(this, R.string.select_valid_category, Toast.LENGTH_SHORT).show();
            return;
        }
        if (typeGroup.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, R.string.select_valid_type, Toast.LENGTH_SHORT).show();
            return;
        }

        if (transaction == null) return;
        transaction.amount = amount;
        transaction.category = categorySpinner.getSelectedItem().toString();
        transaction.note = noteField.getText().toString().trim();
        transaction.type = typeGroup.getCheckedRadioButtonId() == R.id.rbIncome
                ? "INCOME" : "EXPENSE";
        transaction.dateMillis = selectedDate.getTimeInMillis();
        transaction.updatedAt = System.currentTimeMillis();
        transaction.synced = false;
        saveButton.setEnabled(false);
        ExpenseRepository.getInstance(this).saveTransaction(transaction, failure -> {
            if (failure != null) {
                saveButton.setEnabled(true);
                Toast.makeText(this, R.string.edit_transaction_error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            setResult(RESULT_OK);
            finish();
        });
    }

    static void confirmDelete(androidx.appcompat.app.AppCompatActivity activity,
                              TransactionEntity transaction, Runnable onDeleted) {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.transaction_delete_title)
                .setMessage(R.string.transaction_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    ExpenseRepository.getInstance(activity).deleteTransaction(transaction,
                            failure -> {
                                if (failure != null) {
                                    Toast.makeText(activity, R.string.delete_error,
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }
                                onDeleted.run();
                            });
                })
                .show();
    }
}
