package com.example.spendingtracker.ui.home;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.spendingtracker.data.db.CategorySum;
import com.example.spendingtracker.data.firebase.FirebaseManager;
import com.example.spendingtracker.data.firebase.FirestoreRepository;
import com.example.spendingtracker.data.model.Budget;
import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.data.repository.ExpenseRepository;

import java.util.ArrayList;
import java.util.List;

public class ExpenseViewModel extends AndroidViewModel {

    
    private final ExpenseRepository localRepo;

    
    private FirestoreRepository firebaseRepo;
    private LiveData<List<Expense>> allExpenses;

    public ExpenseViewModel(@NonNull Application application) {
        super(application);
        localRepo = new ExpenseRepository(application);

        String uid = FirebaseManager.getInstance().getCurrentUserId();
        if (uid != null) {
            firebaseRepo = new FirestoreRepository(uid);
            allExpenses = firebaseRepo.getAllExpenses();
        } else {
            allExpenses = new MutableLiveData<>(new ArrayList<>());
        }
    }

    
    public LiveData<List<Expense>> getAllExpenses() {
        return allExpenses;
    }

    public void insert(Expense expense) {
        String uid = FirebaseManager.getInstance().getCurrentUserId();
        if (uid != null && firebaseRepo != null) {
            expense.setUserId(uid);
            firebaseRepo.addExpense(expense, new FirestoreRepository.OnCompleteListener<String>() {
                @Override public void onSuccess(String id) {}
                @Override public void onFailure(Exception e) {}
            });
        }
    }

    public void insertWithImage(Expense expense, Uri imageUri) {
        if (firebaseRepo == null) return;
        firebaseRepo.uploadExpenseImage(imageUri, new FirestoreRepository.OnCompleteListener<String>() {
            @Override
            public void onSuccess(String url) {
                expense.setImageUrl(url);
                insert(expense);
            }
            @Override
            public void onFailure(Exception e) {
                insert(expense); 
            }
        });
    }

    public void update(Expense expense) {
        if (firebaseRepo != null && expense.getFirebaseId() != null) {
            firebaseRepo.updateExpense(expense.getFirebaseId(), expense, new FirestoreRepository.OnCompleteListener<Void>() {
                @Override public void onSuccess(Void r) {}
                @Override public void onFailure(Exception e) {}
            });
        }
    }

    public void delete(Expense expense) {
        if (firebaseRepo != null && expense.getFirebaseId() != null) {
            firebaseRepo.deleteExpense(expense.getFirebaseId(), new FirestoreRepository.OnCompleteListener<Void>() {
                @Override public void onSuccess(Void r) {}
                @Override public void onFailure(Exception e) {}
            });
        }
    }

    
    public LiveData<Double> getTotalExpense() {
        return Transformations.map(allExpenses, expenses -> {
            if (expenses == null) return 0.0;
            double total = 0;
            for (Expense e : expenses) {
                if ("expense".equals(e.getType())) total += e.getAmount();
            }
            return total;
        });
    }

    public LiveData<Double> getTotalIncome() {
        return Transformations.map(allExpenses, expenses -> {
            if (expenses == null) return 0.0;
            double total = 0;
            for (Expense e : expenses) {
                if ("income".equals(e.getType())) total += e.getAmount();
            }
            return total;
        });
    }

    public LiveData<List<CategorySum>> getExpenseByCategory() {
        return Transformations.map(allExpenses, expenses -> {
            java.util.Map<String, Double> map = new java.util.HashMap<>();
            if (expenses != null) {
                for (Expense e : expenses) {
                    if ("expense".equals(e.getType())) {
                        map.merge(e.getCategory(), e.getAmount(), Double::sum);
                    }
                }
            }
            List<CategorySum> result = new ArrayList<>();
            for (java.util.Map.Entry<String, Double> entry : map.entrySet()) {
                CategorySum cs = new CategorySum();
                cs.category = entry.getKey();
                cs.total = entry.getValue();
                result.add(cs);
            }
            return result;
        });
    }

    public LiveData<List<CategorySum>> getExpenseByCategoryAndMonth(String monthYear) {
        return Transformations.map(allExpenses, expenses -> {
            java.util.Map<String, Double> map = new java.util.HashMap<>();
            if (expenses != null) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MM/yyyy", java.util.Locale.getDefault());
                for (Expense e : expenses) {
                    if ("expense".equals(e.getType())) {
                        String month = sdf.format(new java.util.Date(e.getDate()));
                        if (monthYear.equals(month)) {
                            map.merge(e.getCategory(), e.getAmount(), Double::sum);
                        }
                    }
                }
            }
            List<CategorySum> result = new ArrayList<>();
            for (java.util.Map.Entry<String, Double> entry : map.entrySet()) {
                CategorySum cs = new CategorySum();
                cs.category = entry.getKey();
                cs.total = entry.getValue();
                result.add(cs);
            }
            return result;
        });
    }

    public LiveData<List<Expense>> searchExpenses(String query) {
        return Transformations.map(allExpenses, expenses -> {
            if (expenses == null) return new ArrayList<>();
            List<Expense> filtered = new ArrayList<>();
            String q = query.toLowerCase();
            for (Expense e : expenses) {
                if ((e.getTitle() != null && e.getTitle().toLowerCase().contains(q))
                        || (e.getCategory() != null && e.getCategory().toLowerCase().contains(q))
                        || (e.getNote() != null && e.getNote().toLowerCase().contains(q))) {
                    filtered.add(e);
                }
            }
            return filtered;
        });
    }

    public LiveData<Expense> getExpenseById(String firebaseId) {
        return Transformations.map(allExpenses, expenses -> {
            if (expenses == null) return null;
            for (Expense e : expenses) {
                if (firebaseId.equals(e.getFirebaseId())) return e;
            }
            return null;
        });
    }

    
    public void insertBudget(Budget budget) { localRepo.insertBudget(budget); }
    public void updateBudget(Budget budget) { localRepo.updateBudget(budget); }
    public void deleteBudget(Budget budget) { localRepo.deleteBudget(budget); }

    public LiveData<List<Budget>> getBudgetsByMonth(String monthYear) {
        return localRepo.getBudgetsByMonth(monthYear);
    }

    public LiveData<Budget> getBudgetByCategoryAndMonth(String category, String monthYear) {
        return localRepo.getBudgetByCategoryAndMonth(category, monthYear);
    }

    public LiveData<Double> getSpentByCategoryAndMonth(String category, String monthYear) {
        return Transformations.map(getExpenseByCategoryAndMonth(monthYear), list -> {
            if (list == null) return 0.0;
            for (CategorySum cs : list) {
                if (category.equals(cs.category)) return cs.total;
            }
            return 0.0;
        });
    }
}
