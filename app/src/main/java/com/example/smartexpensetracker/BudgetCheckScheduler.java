package com.example.smartexpensetracker;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

final class BudgetCheckScheduler {
    private BudgetCheckScheduler() {
    }

    static void schedule(Context context, String userId) {
        if (userId == null) return;
        PeriodicWorkRequest periodic = new PeriodicWorkRequest.Builder(
                BudgetCheckWorker.class, 1, TimeUnit.DAYS)
                .setInputData(new androidx.work.Data.Builder().putString("userId", userId).build())
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "budget-check-periodic-" + userId,
                ExistingPeriodicWorkPolicy.KEEP, periodic);
        enqueue(context, userId);
    }

    static void enqueue(Context context, String userId) {
        if (userId == null) return;
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(BudgetCheckWorker.class)
                .setInputData(new androidx.work.Data.Builder().putString("userId", userId).build())
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(
                "budget-check-" + userId, ExistingWorkPolicy.APPEND_OR_REPLACE, request);
    }
}
