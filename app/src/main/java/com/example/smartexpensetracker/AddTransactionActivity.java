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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddTransactionActivity extends AuthenticatedActivity {
    public static final String EXTRA_TYPE = "transaction_type";

    private EditText amountField;
    private EditText noteField;
    private Spinner categorySpinner;
    private RadioGroup typeGroup;
    private Button saveButton;
    private Button dateButton;
    private TextView selectedDateView;
    private final Calendar selectedDate = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthentication()) return;
        setContentView(R.layout.activity_add_transaction);

        amountField = findViewById(R.id.etTransactionAmount);
        noteField = findViewById(R.id.etTransactionNote);
        categorySpinner = findViewById(R.id.etTransactionCategory);
        typeGroup = findViewById(R.id.rgTransactionType);
        dateButton = findViewById(R.id.btnSelectTransactionDate);
        selectedDateView = findViewById(R.id.tvSelectedTransactionDate);
        saveButton = findViewById(R.id.btnSaveTransaction);

        String[] categories = getResources().getStringArray(R.array.transaction_categories);
        String[] categoryOptions = new String[categories.length + 1];
        categoryOptions[0] = getString(R.string.category_prompt);
        System.arraycopy(categories, 0, categoryOptions, 1, categories.length);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoryOptions);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        String initialType = getIntent().getStringExtra(EXTRA_TYPE);
        if ("INCOME".equals(initialType)) {
            typeGroup.check(R.id.rbIncome);
        } else if ("EXPENSE".equals(initialType)) {
            typeGroup.check(R.id.rbExpense);
        }

        showSelectedDate();
        dateButton.setOnClickListener(v -> showDatePicker());
        saveButton.setOnClickListener(v -> saveTransaction());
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

    private void saveTransaction() {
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

        try {
            String userId = AppData.getUserId();
            String type = typeGroup.getCheckedRadioButtonId() == R.id.rbIncome
                    ? "INCOME" : "EXPENSE";
            TransactionEntity transaction = new TransactionEntity(
                    TransactionData.newId(), userId, amount, type,
                    categorySpinner.getSelectedItem().toString(),
                    noteField.getText().toString().trim(),
                    selectedDate.getTimeInMillis(), System.currentTimeMillis(),
                    false, false);
            saveButton.setEnabled(false);
            ExpenseRepository.getInstance(this).saveTransaction(transaction, failure -> {
                if (failure != null) {
                    saveButton.setEnabled(true);
                    Toast.makeText(this, R.string.save_transaction_error,
                            Toast.LENGTH_LONG).show();
                    return;
                }
                setResult(RESULT_OK);
                finish();
            });
        } catch (Exception e) {
            saveButton.setEnabled(true);
            Toast.makeText(this, R.string.save_transaction_error, Toast.LENGTH_LONG).show();
        }
    }
}
