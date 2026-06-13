package com.example.spendingtracker.ui.home;

import android.content.Context;
import android.content.Intent;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.databinding.ItemExpenseBinding;
import com.example.spendingtracker.ui.detail.DetailActivity;
import com.example.spendingtracker.utils.FormatUtils;
import java.text.SimpleDateFormat;
import java.util.*;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    private List<Expense> expenses = new ArrayList<>();
    private final Context context;

    public ExpenseAdapter(Context context) { this.context = context; }

    public void setExpenses(List<Expense> list) {
        this.expenses = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemExpenseBinding b = ItemExpenseBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(b);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        Expense e = expenses.get(pos);

        h.b.tvTitle.setText(e.getTitle());
        h.b.tvCategoryIcon.setText(FormatUtils.getCategoryEmoji(e.getCategory()));
        h.b.tvCategory.setText(e.getCategory());
        h.b.tvDate.setText(new SimpleDateFormat("dd/MM", Locale.getDefault())
            .format(new Date(e.getDate())));

        
        boolean isIncome = "income".equals(e.getType());
        h.b.tvAmount.setText((isIncome ? "+" : "-") + FormatUtils.formatCurrency(e.getAmount()));
        h.b.tvAmount.setTextColor(ContextCompat.getColor(context,
            isIncome ? R.color.income_green : R.color.expense_red));

        
        h.b.layoutIcon.setBackgroundTintList(ContextCompat.getColorStateList(context,
            getCategoryColorRes(e.getCategory())));

        h.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailActivity.class);
            intent.putExtra(DetailActivity.EXTRA_FIREBASE_ID, e.getFirebaseId());
            context.startActivity(intent);
        });
    }

    private int getCategoryColorRes(String cat) {
        if (cat == null) return R.color.icon_bg_pink;
        switch (cat) {
            case "Ăn uống":   return R.color.icon_bg_amber;
            case "Di chuyển": return R.color.icon_bg_blue;
            case "Mua sắm":   return R.color.icon_bg_pink;
            case "Giải trí":  return R.color.icon_bg_purple;
            case "Sức khỏe":  return R.color.icon_bg_green;
            case "Giáo dục":  return R.color.icon_bg_blue;
            case "Hóa đơn":   return R.color.icon_bg_amber;
            default:           return R.color.chip_bg;
        }
    }

    @Override
    public int getItemCount() { return expenses.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemExpenseBinding b;
        ViewHolder(ItemExpenseBinding b) { super(b.getRoot()); this.b = b; }
    }
}
