package com.example.smartexpensetracker;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {TransactionEntity.class, BudgetEntity.class}, version = 1,
        exportSchema = false)
public abstract class ExpenseDatabase extends RoomDatabase {
    private static volatile ExpenseDatabase instance;

    public abstract TransactionDao transactionDao();
    public abstract BudgetDao budgetDao();

    public static ExpenseDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (ExpenseDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            ExpenseDatabase.class, "smart_expense_tracker.db").build();
                }
            }
        }
        return instance;
    }
}
