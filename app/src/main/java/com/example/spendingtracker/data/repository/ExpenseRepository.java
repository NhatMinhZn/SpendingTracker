package com.example.spendingtracker.data.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.spendingtracker.data.db.AppDatabase;
import com.example.spendingtracker.data.db.BudgetDao;
import com.example.spendingtracker.data.db.CategorySum;
import com.example.spendingtracker.data.db.ExpenseDao;
import com.example.spendingtracker.data.model.Budget;
import com.example.spendingtracker.data.model.Expense;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExpenseRepository {

    private final ExpenseDao expenseDao;
    private final BudgetDao budgetDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public ExpenseRepository(Application application) {
        AppDatabase db = AppDatabase.getInstance(application);
        expenseDao = db.expenseDao();
        budgetDao = db.budgetDao();
    }

    
    public void insert(Expense expense) { executor.execute(() -> expenseDao.insert(expense)); }
    public void update(Expense expense) { executor.execute(() -> expenseDao.update(expense)); }
    public void delete(Expense expense) { executor.execute(() -> expenseDao.delete(expense)); }

    public LiveData<List<Expense>> getAllExpenses() { return expenseDao.getAllExpenses(); }
    public LiveData<Expense> getExpenseById(int id) { return expenseDao.getExpenseById(id); }
    public LiveData<Double> getTotalExpense() { return expenseDao.getTotalExpense(); }
    public LiveData<Double> getTotalIncome() { return expenseDao.getTotalIncome(); }
    public LiveData<List<CategorySum>> getExpenseByCategory() { return expenseDao.getExpenseByCategory(); }
    public LiveData<List<CategorySum>> getExpenseByCategoryAndMonth(String monthYear) { 
        return expenseDao.getExpenseByCategoryAndMonth(monthYear); 
    }
    public LiveData<List<Expense>> getRecentExpenses() { return expenseDao.getRecentExpenses(); }

    public LiveData<List<Expense>> searchExpenses(String query) {
        return expenseDao.searchExpenses("%" + query + "%");
    }

    public LiveData<Double> getSpentByCategoryAndMonth(String category, String monthYear) {
        return expenseDao.getSpentByCategoryAndMonth(category, monthYear);
    }

    
    public void insertBudget(Budget budget) { executor.execute(() -> budgetDao.insert(budget)); }
    public void updateBudget(Budget budget) { executor.execute(() -> budgetDao.update(budget)); }
    public void deleteBudget(Budget budget) { executor.execute(() -> budgetDao.delete(budget)); }

    public LiveData<Budget> getBudgetByCategoryAndMonth(String category, String monthYear) {
        return budgetDao.getBudgetByCategoryAndMonth(category, monthYear);
    }

    public LiveData<List<Budget>> getBudgetsByMonth(String monthYear) {
        return budgetDao.getBudgetsByMonth(monthYear);
    }
    
    public LiveData<List<Budget>> getAllBudgets() {
        return budgetDao.getAllBudgets();
    }
}
