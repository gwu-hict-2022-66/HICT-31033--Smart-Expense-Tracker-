package com.example.smartexpensetracker;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(TransactionEntity transaction);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<TransactionEntity> transactions);

    @Update
    void update(TransactionEntity transaction);

    @Delete
    void delete(TransactionEntity transaction);

    @Query("DELETE FROM transactions WHERE userId = :userId")
    void deleteForUser(String userId);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND deleted = 0 ORDER BY dateMillis DESC")
    LiveData<List<TransactionEntity>> getAll(String userId);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND deleted = 0 AND dateMillis >= :start AND dateMillis < :end ORDER BY dateMillis DESC")
    LiveData<List<TransactionEntity>> getByMonth(String userId, long start, long end);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND deleted = 0 AND category = :category ORDER BY dateMillis DESC")
    LiveData<List<TransactionEntity>> getByCategory(String userId, String category);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND deleted = 0 AND type = :type ORDER BY dateMillis DESC")
    LiveData<List<TransactionEntity>> getByType(String userId, String type);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND deleted = 0 AND (:type IS NULL OR type = :type) AND (:category IS NULL OR category = :category) ORDER BY dateMillis DESC")
    LiveData<List<TransactionEntity>> getFiltered(String userId, String type, String category);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND deleted = 0 AND dateMillis >= :start AND dateMillis < :end ORDER BY dateMillis DESC")
    List<TransactionEntity> getByMonthSync(String userId, long start, long end);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND synced = 0")
    List<TransactionEntity> getUnsynced(String userId);

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId LIMIT 1")
    TransactionEntity findById(String id, String userId);

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId LIMIT 1")
    LiveData<TransactionEntity> observeById(String id, String userId);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE userId = :userId AND deleted = 0 AND type = 'INCOME' AND dateMillis >= :start AND dateMillis < :end")
    LiveData<Double> totalIncome(String userId, long start, long end);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE userId = :userId AND deleted = 0 AND type = 'EXPENSE' AND dateMillis >= :start AND dateMillis < :end")
    LiveData<Double> totalExpenses(String userId, long start, long end);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE userId = :userId AND deleted = 0 AND type = 'EXPENSE' AND dateMillis >= :start AND dateMillis < :end")
    double totalExpensesSync(String userId, long start, long end);

    @Query("SELECT category, SUM(amount) AS total FROM transactions WHERE userId = :userId AND deleted = 0 AND type = 'EXPENSE' AND dateMillis >= :start AND dateMillis < :end GROUP BY category")
    LiveData<List<CategorySpending>> spendingByCategory(String userId, long start, long end);

    @Query("UPDATE transactions SET synced = 1 WHERE id = :id AND userId = :userId")
    void markSynced(String id, String userId);

    @Query("UPDATE transactions SET deleted = 1, synced = 0, updatedAt = :updatedAt WHERE id = :id AND userId = :userId")
    void markDeleted(String id, String userId, long updatedAt);

    @Query("DELETE FROM transactions WHERE id = :id AND userId = :userId")
    void deleteById(String id, String userId);
}
