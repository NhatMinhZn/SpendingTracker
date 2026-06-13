package com.example.spendingtracker.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.db.CategorySum;
import com.example.spendingtracker.data.model.Budget;
import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.databinding.FragmentHomeBinding;
import com.example.spendingtracker.ui.add.AddExpenseActivity;
import com.example.spendingtracker.ui.budget.BudgetSettingsActivity;
import com.example.spendingtracker.ui.ai.AiInsightsFragment;
import com.example.spendingtracker.ui.stats.StatsFragment;
import com.example.spendingtracker.utils.FormatUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.text.SimpleDateFormat;
import java.util.*;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private ExpenseViewModel viewModel;
    private ExpenseAdapter adapter;
    private JarAdapter jarAdapter;
    private String currentMonthYear;
    private boolean balanceHidden = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(ExpenseViewModel.class);
        currentMonthYear = new SimpleDateFormat("MM/yyyy", Locale.getDefault())
            .format(Calendar.getInstance().getTime());

        setupUserGreeting();
        setupRecyclerViews();
        setupObservers();
        setupSearch();
        setupClickListeners();
    }

    private void setupUserGreeting() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String name = user.getDisplayName();
            if (name == null || name.isEmpty()) name = user.getEmail();
            if (name != null) {
                String displayName = name.contains("@") ? name.split("@")[0] : name;
                binding.tvUserName.setText(displayName);
                String initial = displayName.substring(0, 1).toUpperCase();
                binding.tvAvatarInitial.setText(initial);
            }
        }

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting;
        if (hour < 12) greeting = "Chào buổi sáng ☀️";
        else if (hour < 18) greeting = "Chào buổi chiều 🌤️";
        else greeting = "Chào buổi tối 🌙";
        binding.tvGreeting.setText(greeting);
    }

    private void setupRecyclerViews() {
        adapter = new ExpenseAdapter(requireContext());
        binding.rvExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvExpenses.setAdapter(adapter);
        binding.rvExpenses.setNestedScrollingEnabled(false);

        jarAdapter = new JarAdapter();
        binding.rvJars.setLayoutManager(new LinearLayoutManager(
            requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvJars.setAdapter(jarAdapter);
    }

    private void setupObservers() {
        observeExpenses(viewModel.getAllExpenses());

        viewModel.getTotalExpense().observe(getViewLifecycleOwner(), total -> {
            binding.tvTotalExpense.setText(FormatUtils.formatCurrency(total != null ? total : 0));
            updateBalance();
        });

        viewModel.getTotalIncome().observe(getViewLifecycleOwner(), total -> {
            binding.tvTotalIncome.setText(FormatUtils.formatCurrency(total != null ? total : 0));
            updateBalance();
        });

        viewModel.getBudgetsByMonth(currentMonthYear).observe(getViewLifecycleOwner(), budgets -> {
            viewModel.getExpenseByCategoryAndMonth(currentMonthYear)
                .observe(getViewLifecycleOwner(), sums -> updateJarsAndPiggy(budgets, sums));
        });
    }

    private void setupSearch() {
        binding.searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String q) { performSearch(q); return true; }
            @Override public boolean onQueryTextChange(String q) { performSearch(q); return true; }
        });
        binding.searchView.setOnCloseListener(() -> {
            observeExpenses(viewModel.getAllExpenses()); return false;
        });
    }

    private void setupClickListeners() {
        
        binding.fabAdd.setOnClickListener(v ->
            startActivity(new Intent(requireContext(), AddExpenseActivity.class)));
        binding.btnSettingsBudget.setOnClickListener(v ->
            startActivity(new Intent(requireContext(), BudgetSettingsActivity.class)));
        binding.btnQuickStats.setOnClickListener(v ->
            requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new StatsFragment()).commit());
        binding.btnQuickAi.setOnClickListener(v ->
            requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new AiInsightsFragment()).commit());

        
        binding.btnToggleBalance.setOnClickListener(v -> {
            balanceHidden = !balanceHidden;
            if (balanceHidden) {
                binding.tvBalance.setText("••••••");
            } else {
                updateBalance();
            }
        });
    }

    private void performSearch(String query) {
        if (query == null || query.isEmpty()) observeExpenses(viewModel.getAllExpenses());
        else observeExpenses(viewModel.searchExpenses(query));
    }

    private void observeExpenses(androidx.lifecycle.LiveData<List<Expense>> liveData) {
        liveData.observe(getViewLifecycleOwner(), expenses -> {
            if (expenses != null) {
                adapter.setExpenses(expenses);
                boolean empty = expenses.isEmpty();
                binding.layoutEmptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.tvEmptyState.setVisibility(View.GONE);
            }
        });
    }

    private void updateJarsAndPiggy(List<Budget> budgets, List<CategorySum> sums) {
        if (binding == null) return;
        Map<String, Double> spentMap = new HashMap<>();
        double totalSpent = 0;
        if (sums != null) for (CategorySum s : sums) { spentMap.put(s.category, s.total); totalSpent += s.total; }
        if (budgets != null) jarAdapter.setData(budgets, spentMap);
        double totalLimit = 0;
        if (budgets != null) for (Budget b : budgets) totalLimit += b.getMonthlyLimit();
        double savings = totalLimit - totalSpent;
        binding.tvPiggyBank.setText(FormatUtils.formatCurrency(savings));
        binding.tvPiggyBank.setTextColor(ContextCompat.getColor(requireContext(),
            savings >= 0 ? R.color.income_green : R.color.expense_red));
    }

    private void updateBalance() {
        if (binding == null || !isAdded() || balanceHidden) return;
        Double exp = viewModel.getTotalExpense().getValue();
        Double inc = viewModel.getTotalIncome().getValue();
        double bal = (inc != null ? inc : 0) - (exp != null ? exp : 0);
        binding.tvBalance.setText(FormatUtils.formatCurrency(bal));
        binding.tvBalance.setTextColor(ContextCompat.getColor(requireContext(),
            bal >= 0 ? R.color.income_green : R.color.expense_red));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
