package com.example.smartexpensetracker;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.lifecycle.LiveData;

import com.google.android.material.button.MaterialButton;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MonthlyReportActivity extends AuthenticatedActivity {
    private TextView monthTitle;
    private TextView incomeView;
    private TextView expensesView;
    private TextView balanceView;
    private TextView categorySummary;
    private MaterialButton monthButton;
    private PieChart pieChart;
    private final Calendar selectedMonth = Calendar.getInstance();
    private LiveData<List<TransactionEntity>> monthData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireAuthentication()) return;
        setContentView(R.layout.activity_monthly_report);

        monthTitle = findViewById(R.id.tvReportMonth);
        incomeView = findViewById(R.id.tvReportIncome);
        expensesView = findViewById(R.id.tvReportExpenses);
        balanceView = findViewById(R.id.tvReportBalance);
        categorySummary = findViewById(R.id.tvReportCategories);
        monthButton = findViewById(R.id.btnSelectReportMonth);
        pieChart = findViewById(R.id.reportPieChart);
        pieChart.getDescription().setEnabled(false);
        pieChart.setUsePercentValues(true);
        pieChart.setDrawEntryLabels(false);
        pieChart.setHoleRadius(52f);
        pieChart.setTransparentCircleRadius(56f);
        pieChart.setCenterTextColor(getColor(R.color.report_chart_text));
        pieChart.setCenterTextSize(12f);
        pieChart.getLegend().setWordWrapEnabled(true);

        monthButton.setOnClickListener(v -> chooseMonth());
        observeSelectedMonth();
    }

    private void chooseMonth() {
        new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    selectedMonth.set(year, month, 1);
                    observeSelectedMonth();
                },
                selectedMonth.get(Calendar.YEAR),
                selectedMonth.get(Calendar.MONTH),
                selectedMonth.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void observeSelectedMonth() {
        String monthKey = new SimpleDateFormat("yyyy-MM", Locale.US)
                .format(selectedMonth.getTime());
        String displayMonth = new SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(selectedMonth.getTime());
        monthTitle.setText(getString(R.string.monthly_report_label, displayMonth));
        monthButton.setText(getString(R.string.select_month_label, displayMonth));
        if (monthData != null) monthData.removeObservers(this);

        long[] bounds = TransactionData.monthBounds(selectedMonth);
        monthData = ExpenseRepository.getInstance(this).getTransactionsForMonth(
                AppData.getUserId(), bounds[0], bounds[1]);
        monthData.observe(this, this::renderReport);
    }

    private void renderReport(List<TransactionEntity> transactions) {
        if (transactions == null) return;
        double income = 0;
        double expenses = 0;
        Map<String, Double> byCategory = new HashMap<>();
        for (TransactionEntity transaction : transactions) {
            if ("INCOME".equals(transaction.type)) {
                income += transaction.amount;
            } else {
                expenses += transaction.amount;
                Double prior = byCategory.get(transaction.category);
                byCategory.put(transaction.category,
                        (prior == null ? 0 : prior) + transaction.amount);
            }
        }

        incomeView.setText(getString(R.string.report_income,
                TransactionData.formatCurrency(this, income)));
        expensesView.setText(getString(R.string.report_expenses,
                TransactionData.formatCurrency(this, expenses)));
        balanceView.setText(getString(R.string.report_balance,
                TransactionData.formatCurrency(this, income - expenses)));
        pieChart.setCenterText(getString(R.string.report_chart_center,
                getString(R.string.report_expenses_label),
                TransactionData.formatCurrency(this, expenses)));

        ArrayList<PieEntry> entries = new ArrayList<>();
        ArrayList<Integer> sliceColors = new ArrayList<>();
        StringBuilder summary = new StringBuilder();
        int[] colors = {
                Color.rgb(52, 152, 219), Color.rgb(46, 204, 113),
                Color.rgb(231, 76, 60), Color.rgb(241, 196, 15),
                Color.rgb(155, 89, 182), Color.rgb(127, 140, 141)
        };
        for (int i = 0; i < TransactionData.CATEGORIES.length; i++) {
            String category = TransactionData.CATEGORIES[i];
            Double amount = byCategory.get(category);
            if (amount == null || amount <= 0) continue;
            entries.add(new PieEntry(amount.floatValue(), category));
            sliceColors.add(colors[i]);
            summary.append(getString(R.string.category_summary_line, category,
                    amount / expenses * 100, TransactionData.formatCurrency(this, amount)))
                    .append('\n');
        }

        if (entries.isEmpty()) {
            pieChart.clear();
            pieChart.setNoDataText(getString(R.string.no_month_expenses));
            categorySummary.setText(R.string.no_month_expenses);
        } else {
            PieDataSet dataSet = new PieDataSet(entries, getString(R.string.expense));
            dataSet.setColors(sliceColors);
            dataSet.setSliceSpace(3f);
            dataSet.setValueTextColor(Color.WHITE);
            dataSet.setValueTextSize(12f);
            dataSet.setValueFormatter(new PercentFormatter(pieChart));
            pieChart.setData(new PieData(dataSet));
            pieChart.invalidate();
            categorySummary.setText(summary.toString().trim());
        }
    }
}
