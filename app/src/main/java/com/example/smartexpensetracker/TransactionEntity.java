package com.example.smartexpensetracker;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions", indices = {@Index("userId"), @Index("dateMillis")})
public class TransactionEntity {
    @PrimaryKey
    @NonNull
    public String id;
    @NonNull
    public String userId;
    public double amount;
    @NonNull
    public String type;
    @NonNull
    public String category;
    @NonNull
    public String note;
    public long dateMillis;
    public long updatedAt;
    public boolean synced;
    public boolean deleted;

    public TransactionEntity(@NonNull String id, @NonNull String userId, double amount,
                             @NonNull String type, @NonNull String category,
                             @NonNull String note, long dateMillis, long updatedAt,
                             boolean synced, boolean deleted) {
        this.id = id;
        this.userId = userId;
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.note = note;
        this.dateMillis = dateMillis;
        this.updatedAt = updatedAt;
        this.synced = synced;
        this.deleted = deleted;
    }
}
