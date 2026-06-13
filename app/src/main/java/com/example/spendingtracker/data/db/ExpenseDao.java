package com.example.spendingtracker.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.spendingtracker.data.model.Expense;
import java.util.List;

@Dao
public interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Expense expense);

    @Update
    void update(Expense expense);

    @Delete
    void delete(Expense expense);

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    LiveData<List<Expense>> getAllExpenses();

    @Query("SELECT * FROM expenses WHERE localId = :id")
    LiveData<Expense> getExpenseById(int id);

    @Query("SELECT SUM(amount) FROM expenses WHERE type='expense'")
    LiveData<Double> getTotalExpense();

    @Query("SELECT SUM(amount) FROM expenses WHERE type='income'")
    LiveData<Double> getTotalIncome();

    @Query("SELECT category, SUM(amount) as total FROM expenses WHERE type='expense' GROUP BY category")
    LiveData<List<CategorySum>> getExpenseByCategory();

    @Query("SELECT category, SUM(amount) as total FROM expenses WHERE type='expense' AND strftime('%m/%Y', date/1000, 'unixepoch') = :monthYear GROUP BY category")
    LiveData<List<CategorySum>> getExpenseByCategoryAndMonth(String monthYear);

    @Query("SELECT * FROM expenses ORDER BY date DESC LIMIT 10")
    LiveData<List<Expense>> getRecentExpenses();

    @Query("SELECT * FROM expenses WHERE title LIKE :query OR category LIKE :query OR note LIKE :query ORDER BY date DESC")
    LiveData<List<Expense>> searchExpenses(String query);

    @Query("SELECT SUM(amount) FROM expenses WHERE type='expense' AND category = :category AND strftime('%m/%Y', date/1000, 'unixepoch') = :monthYear")
    LiveData<Double> getSpentByCategoryAndMonth(String category, String monthYear);
}
