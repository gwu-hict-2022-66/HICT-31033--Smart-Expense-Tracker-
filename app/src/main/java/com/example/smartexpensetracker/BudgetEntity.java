package com.example.smartexpensetracker;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "budgets", indices = {@Index("userId"), @Index("monthKey")})
public class BudgetEntity {
    @PrimaryKey
    @NonNull
    public String id;
    @NonNull
    public String userId;
    @NonNull
    public String monthKey;
    public double totalLimit;
    @NonNull
    public String categoryLimits;
    public long updatedAt;
    public boolean synced;

    public static String rowId(String userId, String monthKey) {
        return userId + "_" + monthKey;
    }

    public BudgetEntity(@NonNull String id, @NonNull String userId,
                        @NonNull String monthKey, double totalLimit,
                        @NonNull String categoryLimits, long updatedAt, boolean synced) {
        this.id = id;
        this.userId = userId;
        this.monthKey = monthKey;
        this.totalLimit = totalLimit;
        this.categoryLimits = categoryLimits;
        this.updatedAt = updatedAt;
        this.synced = synced;
    }
}
