package com.example.smartexpensetracker;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(BudgetEntity budget);

    @Update
    void update(BudgetEntity budget);

    @Query("SELECT * FROM budgets WHERE userId = :userId AND monthKey = :monthKey LIMIT 1")
    LiveData<BudgetEntity> getByMonth(String userId, String monthKey);

    @Query("SELECT * FROM budgets WHERE userId = :userId AND monthKey = :monthKey LIMIT 1")
    BudgetEntity getByMonthSync(String userId, String monthKey);

    @Query("SELECT * FROM budgets WHERE userId = :userId")
    LiveData<List<BudgetEntity>> getAll(String userId);

    @Query("SELECT * FROM budgets WHERE userId = :userId AND synced = 0")
    List<BudgetEntity> getUnsynced(String userId);

    @Query("DELETE FROM budgets WHERE id = :id")
    void delete(String id);

    @Query("UPDATE budgets SET synced = 1 WHERE id = :id")
    void markSynced(String id);
}
