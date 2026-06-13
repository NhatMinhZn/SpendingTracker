package com.example.spendingtracker.ui.home;

import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.model.Budget;
import com.example.spendingtracker.utils.FormatUtils;
import java.util.*;

public class JarAdapter extends RecyclerView.Adapter<JarAdapter.ViewHolder> {

    private List<Budget> budgets = new ArrayList<>();
    private Map<String, Double> spentMap = new HashMap<>();

    public void setData(List<Budget> budgets, Map<String, Double> spentMap) {
        this.budgets = budgets != null ? budgets : new ArrayList<>();
        this.spentMap = spentMap != null ? spentMap : new HashMap<>();
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_jar, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        Budget b = budgets.get(pos);
        double spent = spentMap.getOrDefault(b.getCategory(), 0.0);
        double limit = b.getMonthlyLimit();
        int pct = limit > 0 ? (int) Math.min(spent / limit * 100, 100) : 0;

        h.tvName.setText(b.getCategory());
        h.tvEmoji.setText(FormatUtils.getCategoryEmoji(b.getCategory()));
        h.tvSpent.setText(FormatUtils.formatCurrency(spent));
        h.tvLimit.setText("/" + FormatUtils.formatCurrency(limit));
        h.pb.setProgress(pct);
    }

    @Override public int getItemCount() { return budgets.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvEmoji, tvName, tvSpent, tvLimit;
        ProgressBar pb;
        ViewHolder(View v) {
            super(v);
            tvEmoji = v.findViewById(R.id.tv_jar_emoji);
            tvName  = v.findViewById(R.id.tv_jar_name);
            tvSpent = v.findViewById(R.id.tv_jar_spent);
            tvLimit = v.findViewById(R.id.tv_jar_limit);
            pb      = v.findViewById(R.id.pb_jar);
        }
    }
}
