package com.example.spendingtracker.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.spendingtracker.data.model.Budget;
import java.util.List;

@Dao
public interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Budget budget);

    @Update
    void update(Budget budget);

    @Delete
    void delete(Budget budget);

    @Query("SELECT * FROM budgets WHERE category = :category AND monthYear = :monthYear LIMIT 1")
    LiveData<Budget> getBudgetByCategoryAndMonth(String category, String monthYear);

    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear")
    LiveData<List<Budget>> getBudgetsByMonth(String monthYear);

    @Query("SELECT * FROM budgets")
    LiveData<List<Budget>> getAllBudgets();
}
