package com.example.smartexpensetracker;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public final class SyncScheduler {
    private SyncScheduler() {
    }

    public static void scheduleForUser(Context context, String userId) {
        if (userId == null) return;
        enqueueSync(context, userId);
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        PeriodicWorkRequest periodic = new PeriodicWorkRequest.Builder(
                SyncWorker.class, 12, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setInputData(new androidx.work.Data.Builder().putString("userId", userId).build())
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "expense-sync-periodic-" + userId,
                ExistingPeriodicWorkPolicy.KEEP, periodic);
    }

    public static void enqueueSync(Context context, String userId) {
        if (userId == null) return;
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(constraints)
                .setInputData(new androidx.work.Data.Builder().putString("userId", userId).build())
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(
                "expense-sync-" + userId, ExistingWorkPolicy.APPEND_OR_REPLACE, request);
    }
}
