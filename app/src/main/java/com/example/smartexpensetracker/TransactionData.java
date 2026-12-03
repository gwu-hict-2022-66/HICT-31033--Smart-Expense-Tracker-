package com.example.smartexpensetracker;

import android.content.Context;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

final class TransactionData {
    static final String[] CATEGORIES = {
            "Food", "Transport", "Shopping", "Bills", "Fun", "Other"
    };

    private TransactionData() {
    }

    static String newId() {
        return UUID.randomUUID().toString();
    }

    static String normalizeType(String type) {
        return "INCOME".equalsIgnoreCase(type) ? "INCOME" : "EXPENSE";
    }

    static String formatCurrency(Context context, double amount) {
        NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.US);
        numberFormat.setMinimumFractionDigits(2);
        numberFormat.setMaximumFractionDigits(2);
        return context.getString(R.string.currency_format, numberFormat.format(amount));
    }

    static int categoryIndex(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(category)) {
                return i;
            }
        }
        return CATEGORIES.length - 1;
    }

    static String canonicalCategory(String category) {
        for (String value : CATEGORIES) {
            if (value.equals(category)) return value;
        }
        return "Other";
    }

    static String formatDate(long dateMillis) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date(dateMillis));
    }

    static long[] monthBounds(Calendar selectedMonth) {
        Calendar start = (Calendar) selectedMonth.clone();
        start.set(Calendar.DAY_OF_MONTH, 1);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.MONTH, 1);
        return new long[]{start.getTimeInMillis(), end.getTimeInMillis()};
    }
}
