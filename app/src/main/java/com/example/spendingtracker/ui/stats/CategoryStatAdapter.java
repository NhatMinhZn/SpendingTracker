package com.example.spendingtracker.ui.stats;

import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.spendingtracker.R;
import com.example.spendingtracker.utils.FormatUtils;
import java.util.*;

public class CategoryStatAdapter extends RecyclerView.Adapter<CategoryStatAdapter.VH> {

    public static class Item {
        public String category;
        public double amount;
        public double percent;
        public Item(String c, double a, double p) { category=c; amount=a; percent=p; }
    }

    private List<Item> items = new ArrayList<>();

    public void setData(List<Item> list) { items = list; notifyDataSetChanged(); }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext())
            .inflate(R.layout.item_category_stat, p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Item item = items.get(pos);
        h.icon.setText(FormatUtils.getCategoryEmoji(item.category));
        h.name.setText(item.category);
        h.percent.setText(String.format("%.1f%%", item.percent));
        h.amount.setText(FormatUtils.formatCurrency(item.amount));
        h.progress.setProgress((int) item.percent);
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView icon, name, percent, amount; ProgressBar progress;
        VH(View v) {
            super(v);
            icon = v.findViewById(R.id.tv_cat_icon);
            name = v.findViewById(R.id.tv_cat_name);
            percent = v.findViewById(R.id.tv_cat_percent);
            amount = v.findViewById(R.id.tv_cat_amount);
            progress = v.findViewById(R.id.progress_cat);
        }
    }
}
