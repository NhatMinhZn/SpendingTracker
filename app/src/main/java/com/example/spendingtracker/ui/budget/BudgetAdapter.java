package com.example.spendingtracker.ui.budget;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.model.Budget;
import com.example.spendingtracker.utils.FormatUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.ViewHolder> {

    private List<String> categories;
    private Map<String, Double> limits = new HashMap<>();

    public BudgetAdapter(List<String> categories) {
        this.categories = categories;
    }

    public void setBudgets(List<Budget> budgets) {
        for (Budget b : budgets) {
            limits.put(b.getCategory(), b.getMonthlyLimit());
        }
        notifyDataSetChanged();
    }

    public Map<String, Double> getLimits() {
        return limits;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_budget_setting, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String cat = categories.get(position);
        holder.tvCategoryIcon.setText(FormatUtils.getCategoryEmoji(cat));
        holder.tvCategoryName.setText(cat);
        
        Double limit = limits.get(cat);
        holder.etLimit.setText(limit != null ? String.valueOf(limit.intValue()) : "");

        holder.etLimit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                try {
                    double val = s.toString().isEmpty() ? 0 : Double.parseDouble(s.toString());
                    limits.put(cat, val);
                } catch (NumberFormatException ignored) {}
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategoryIcon, tvCategoryName;
        EditText etLimit;

        ViewHolder(View itemView) {
            super(itemView);
            tvCategoryIcon = itemView.findViewById(R.id.tv_category_icon);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            etLimit = itemView.findViewById(R.id.et_limit);
        }
    }
}
