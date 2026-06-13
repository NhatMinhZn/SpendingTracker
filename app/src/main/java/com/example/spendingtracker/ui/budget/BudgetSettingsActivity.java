package com.example.spendingtracker.ui.budget;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.spendingtracker.data.model.Budget;
import com.example.spendingtracker.databinding.ActivityBudgetSettingsBinding;
import com.example.spendingtracker.ui.home.ExpenseViewModel;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BudgetSettingsActivity extends AppCompatActivity {

    private ActivityBudgetSettingsBinding binding;
    private ExpenseViewModel viewModel;
    private BudgetAdapter adapter;
    private String currentMonthYear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBudgetSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(ExpenseViewModel.class);
        currentMonthYear = new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Calendar.getInstance().getTime());

        setupToolbar();
        setupRecyclerView();
        observeBudgets();

        binding.btnSaveAll.setOnClickListener(v -> saveAllBudgets());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        List<String> categories = Arrays.asList("Ăn uống", "Di chuyển", "Mua sắm", "Giải trí", "Sức khỏe", "Giáo dục", "Hóa đơn", "Khác");
        adapter = new BudgetAdapter(categories);
        binding.rvBudgets.setLayoutManager(new LinearLayoutManager(this));
        binding.rvBudgets.setAdapter(adapter);
    }

    private void observeBudgets() {
        viewModel.getBudgetsByMonth(currentMonthYear).observe(this, budgets -> {
            if (budgets != null) {
                adapter.setBudgets(budgets);
            }
        });
    }

    private void saveAllBudgets() {
        Map<String, Double> limits = adapter.getLimits();
        for (Map.Entry<String, Double> entry : limits.entrySet()) {
            Budget budget = new Budget(entry.getKey(), entry.getValue(), currentMonthYear);
            viewModel.insertBudget(budget);
        }
        Toast.makeText(this, "Đã lưu thiết lập hũ chi tiêu! 🏺", Toast.LENGTH_SHORT).show();
        finish();
    }
}
