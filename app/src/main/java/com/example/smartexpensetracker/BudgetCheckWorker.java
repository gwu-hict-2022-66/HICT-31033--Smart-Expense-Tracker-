package com.example.smartexpensetracker;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class BudgetCheckWorker extends Worker {
    private static final String CHANNEL_ID = "budget_warnings";

    public BudgetCheckWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        String userId = getInputData().getString("userId");
        if (userId == null || FirebaseAuth.getInstance().getCurrentUser() == null
                || !userId.equals(FirebaseAuth.getInstance().getCurrentUser().getUid())) {
            return Result.success();
        }

        Calendar now = Calendar.getInstance();
        String monthKey = new SimpleDateFormat("yyyy-MM", Locale.US)
                .format(now.getTime());
        now.set(Calendar.DAY_OF_MONTH, 1);
        now.set(Calendar.HOUR_OF_DAY, 0);
        now.set(Calendar.MINUTE, 0);
        now.set(Calendar.SECOND, 0);
        now.set(Calendar.MILLISECOND, 0);
        long start = now.getTimeInMillis();
        now.add(Calendar.MONTH, 1);
        long end = now.getTimeInMillis();

        try {
            ExpenseDatabase database = ExpenseDatabase.getInstance(getApplicationContext());
            BudgetEntity budget = database.budgetDao().getByMonthSync(userId, monthKey);
            if (budget == null || budget.totalLimit <= 0) return Result.success();
            double spent = database.transactionDao().totalExpensesSync(userId, start, end);
            double utilization = spent / budget.totalLimit;
            if (utilization > 1.0) {
                notifyOnce(userId, monthKey, "exceeded",
                        contextString(R.string.budget_exceeded_title),
                        contextString(R.string.budget_exceeded_message,
                                Math.round(utilization * 100)));
            } else if (utilization >= 0.9) {
                notifyOnce(userId, monthKey, "warning",
                        contextString(R.string.budget_warning_title),
                        contextString(R.string.budget_warning_message,
                                Math.round(utilization * 100)));
            }

            return Result.success();
        } catch (Exception e) {
            android.util.Log.e("BudgetCheckWorker", "Budget check failed", e);
            return Result.retry();
        }
    }

    private String contextString(int resourceId, Object... args) {
        return getApplicationContext().getString(resourceId, args);
    }

    private void notifyOnce(String userId, String monthKey, String threshold,
                            String title, String message) {
        Context context = getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        String key = "budget_notification_" + userId + "_" + monthKey + "_" + threshold;
        if (context.getSharedPreferences("budget_notifications", Context.MODE_PRIVATE)
                .getBoolean(key, false)) return;

        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, context.getString(R.string.budget_warning_channel),
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(key.hashCode(), notification.build());
            context.getSharedPreferences("budget_notifications", Context.MODE_PRIVATE)
                    .edit().putBoolean(key, true).apply();
        } catch (SecurityException e) {
            android.util.Log.w("BudgetCheckWorker", "Notification permission is not granted", e);
        }
    }
}
