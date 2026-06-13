package com.example.spendingtracker.ui.stats;

import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.databinding.FragmentStatsBinding;
import com.example.spendingtracker.ui.home.ExpenseViewModel;
import com.example.spendingtracker.utils.FormatUtils;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import java.text.SimpleDateFormat;
import java.util.*;

public class StatsFragment extends Fragment {

    
    public static final int PERIOD_DAY   = 0;
    public static final int PERIOD_WEEK  = 1;
    public static final int PERIOD_MONTH = 2;
    public static final int PERIOD_YEAR  = 3;

    private FragmentStatsBinding binding;
    private ExpenseViewModel viewModel;
    private CategoryStatAdapter catAdapter;
    private List<Expense> allExpenses = new ArrayList<>();

    private int currentPeriod = PERIOD_MONTH;
    private Calendar currentCal = Calendar.getInstance();

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        binding = FragmentStatsBinding.inflate(i, c, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(ExpenseViewModel.class);
        catAdapter = new CategoryStatAdapter();
        binding.rvCategoryStats.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCategoryStats.setAdapter(catAdapter);
        binding.rvCategoryStats.setNestedScrollingEnabled(false);

        setupPeriodTabs();
        setupNavArrows();
        setupCharts();

        viewModel.getAllExpenses().observe(getViewLifecycleOwner(), list -> {
            allExpenses = list != null ? list : new ArrayList<>();
            refreshStats();
        });

        
        selectTab(PERIOD_MONTH);
    }

    
    private void setupPeriodTabs() {
        binding.tabDay.setOnClickListener(v   -> selectTab(PERIOD_DAY));
        binding.tabWeek.setOnClickListener(v  -> selectTab(PERIOD_WEEK));
        binding.tabMonth.setOnClickListener(v -> selectTab(PERIOD_MONTH));
        binding.tabYear.setOnClickListener(v  -> selectTab(PERIOD_YEAR));
    }

    private void selectTab(int period) {
        currentPeriod = period;
        currentCal = Calendar.getInstance(); 

        
        int unselectedColor = Color.parseColor("#CCffffff");
        for (TextView tv : new TextView[]{binding.tabDay, binding.tabWeek,
                                          binding.tabMonth, binding.tabYear}) {
            tv.setBackground(null);
            tv.setTextColor(unselectedColor);
            tv.setTextSize(13f);
        }

        
        TextView selected;
        switch (period) {
            case PERIOD_DAY:   selected = binding.tabDay;   break;
            case PERIOD_WEEK:  selected = binding.tabWeek;  break;
            case PERIOD_YEAR:  selected = binding.tabYear;  break;
            default:           selected = binding.tabMonth; break;
        }
        selected.setBackgroundResource(R.drawable.bg_tab_selected);
        selected.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_pink));

        refreshStats();
    }

    private void setupNavArrows() {
        binding.btnPrevPeriod.setOnClickListener(v -> { shiftPeriod(-1); refreshStats(); });
        binding.btnNextPeriod.setOnClickListener(v -> { shiftPeriod(+1); refreshStats(); });
    }

    private void shiftPeriod(int dir) {
        switch (currentPeriod) {
            case PERIOD_DAY:   currentCal.add(Calendar.DAY_OF_YEAR, dir); break;
            case PERIOD_WEEK:  currentCal.add(Calendar.WEEK_OF_YEAR, dir); break;
            case PERIOD_MONTH: currentCal.add(Calendar.MONTH, dir);        break;
            case PERIOD_YEAR:  currentCal.add(Calendar.YEAR, dir);         break;
        }
    }

    
    private List<Expense> filterExpenses() {
        List<Expense> result = new ArrayList<>();
        Calendar from = (Calendar) currentCal.clone();
        Calendar to   = (Calendar) currentCal.clone();

        switch (currentPeriod) {
            case PERIOD_DAY:
                from.set(Calendar.HOUR_OF_DAY, 0); from.set(Calendar.MINUTE, 0); from.set(Calendar.SECOND, 0);
                to.set(Calendar.HOUR_OF_DAY, 23);  to.set(Calendar.MINUTE, 59);  to.set(Calendar.SECOND, 59);
                break;
            case PERIOD_WEEK:
                from.set(Calendar.DAY_OF_WEEK, from.getFirstDayOfWeek());
                from.set(Calendar.HOUR_OF_DAY, 0); from.set(Calendar.MINUTE, 0);
                to = (Calendar) from.clone(); to.add(Calendar.DAY_OF_WEEK, 6);
                to.set(Calendar.HOUR_OF_DAY, 23); to.set(Calendar.MINUTE, 59);
                break;
            case PERIOD_MONTH:
                from.set(Calendar.DAY_OF_MONTH, 1);
                from.set(Calendar.HOUR_OF_DAY, 0); from.set(Calendar.MINUTE, 0);
                to.set(Calendar.DAY_OF_MONTH, to.getActualMaximum(Calendar.DAY_OF_MONTH));
                to.set(Calendar.HOUR_OF_DAY, 23); to.set(Calendar.MINUTE, 59);
                break;
            case PERIOD_YEAR:
                from.set(Calendar.DAY_OF_YEAR, 1);
                from.set(Calendar.HOUR_OF_DAY, 0); from.set(Calendar.MINUTE, 0);
                to.set(Calendar.DAY_OF_YEAR, to.getActualMaximum(Calendar.DAY_OF_YEAR));
                to.set(Calendar.HOUR_OF_DAY, 23); to.set(Calendar.MINUTE, 59);
                break;
        }

        long fromMs = from.getTimeInMillis(), toMs = to.getTimeInMillis();
        for (Expense e : allExpenses) {
            if (e.getDate() >= fromMs && e.getDate() <= toMs) result.add(e);
        }
        return result;
    }

    private String getPeriodLabel() {
        switch (currentPeriod) {
            case PERIOD_DAY:
                return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(currentCal.getTime());
            case PERIOD_WEEK:
                Calendar wStart = (Calendar) currentCal.clone();
                wStart.set(Calendar.DAY_OF_WEEK, wStart.getFirstDayOfWeek());
                Calendar wEnd = (Calendar) wStart.clone(); wEnd.add(Calendar.DAY_OF_WEEK, 6);
                SimpleDateFormat wSdf = new SimpleDateFormat("dd/MM", Locale.getDefault());
                return wSdf.format(wStart.getTime()) + " – " + wSdf.format(wEnd.getTime());
            case PERIOD_MONTH:
                return new SimpleDateFormat("MMMM yyyy", new Locale("vi")).format(currentCal.getTime());
            case PERIOD_YEAR:
                return new SimpleDateFormat("yyyy", Locale.getDefault()).format(currentCal.getTime());
            default: return "";
        }
    }

    
    private void refreshStats() {
        if (binding == null) return;
        List<Expense> filtered = filterExpenses();
        binding.tvPeriodLabel.setText(getPeriodLabel());

        double inc = 0, exp = 0;
        Map<String, Double> catMap = new LinkedHashMap<>();
        for (Expense e : filtered) {
            if ("income".equals(e.getType())) inc += e.getAmount();
            else { exp += e.getAmount(); catMap.merge(e.getCategory(), e.getAmount(), Double::sum); }
        }

        binding.tvStatIncome.setText(FormatUtils.formatCurrency(inc));
        binding.tvStatExpense.setText(FormatUtils.formatCurrency(exp));

        updateBarTitle();
        updatePieChart(catMap, exp);
        updateBarChart(filtered);
        updateCategoryList(catMap, exp);
    }

    private void updateBarTitle() {
        String[] labels = {"Chi tiêu theo giờ", "Chi tiêu theo ngày trong tuần",
                           "Chi tiêu theo ngày", "Chi tiêu theo tháng"};
        binding.tvBarTitle.setText(labels[currentPeriod]);
    }

    
    private void setupCharts() {
        
        binding.pieChart.setDrawHoleEnabled(true);
        binding.pieChart.setHoleRadius(52f);
        binding.pieChart.setTransparentCircleRadius(57f);
        binding.pieChart.setHoleColor(Color.WHITE);
        binding.pieChart.getDescription().setEnabled(false);
        binding.pieChart.setDrawEntryLabels(false);
        binding.pieChart.getLegend().setEnabled(true);
        binding.pieChart.getLegend().setTextSize(11f);
        binding.pieChart.setNoDataText("Chưa có dữ liệu");

        
        binding.barChart.getDescription().setEnabled(false);
        binding.barChart.setDrawGridBackground(false);
        binding.barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        binding.barChart.getXAxis().setDrawGridLines(false);
        binding.barChart.getAxisLeft().setDrawGridLines(false);
        binding.barChart.getAxisRight().setEnabled(false);
        binding.barChart.setNoDataText("Chưa có dữ liệu");
    }

    private void updatePieChart(Map<String, Double> catMap, double totalExp) {
        if (catMap.isEmpty()) { binding.pieChart.clear(); return; }

        int[] colors = {
            Color.parseColor("#D82D8B"), Color.parseColor("#7B2FF7"),
            Color.parseColor("#5D5FEF"), Color.parseColor("#00C48C"),
            Color.parseColor("#FFB800"), Color.parseColor("#FF647C"),
            Color.parseColor("#36A2EB"), Color.parseColor("#FF9F40")
        };

        List<PieEntry> entries = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Double> e : catMap.entrySet()) {
            entries.add(new PieEntry((float) e.getValue().doubleValue(), e.getKey()));
        }

        PieDataSet ds = new PieDataSet(entries, "");
        ds.setColors(colors);
        ds.setSliceSpace(2f);
        ds.setValueTextColor(Color.WHITE);
        ds.setValueTextSize(11f);

        binding.pieChart.setData(new PieData(ds));
        binding.pieChart.setCenterText(totalExp > 0 ? FormatUtils.formatCurrency(totalExp) : "");
        binding.pieChart.setCenterTextSize(11f);
        binding.pieChart.invalidate();
    }

    private void updateBarChart(List<Expense> filtered) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels   = new ArrayList<>();

        Map<String, Double> buckets = new LinkedHashMap<>();

        switch (currentPeriod) {
            case PERIOD_DAY:
                for (int h = 0; h < 24; h++) buckets.put(h + "h", 0.0);
                for (Expense e : filtered) {
                    if ("expense".equals(e.getType())) {
                        Calendar c = Calendar.getInstance(); c.setTimeInMillis(e.getDate());
                        String key = c.get(Calendar.HOUR_OF_DAY) + "h";
                        buckets.merge(key, e.getAmount(), Double::sum);
                    }
                }
                break;
            case PERIOD_WEEK:
                String[] days = {"CN","T2","T3","T4","T5","T6","T7"};
                for (String d : days) buckets.put(d, 0.0);
                for (Expense e : filtered) {
                    if ("expense".equals(e.getType())) {
                        Calendar c = Calendar.getInstance(); c.setTimeInMillis(e.getDate());
                        int dow = c.get(Calendar.DAY_OF_WEEK) - 1;
                        buckets.merge(days[dow], e.getAmount(), Double::sum);
                    }
                }
                break;
            case PERIOD_MONTH:
                int maxDay = currentCal.getActualMaximum(Calendar.DAY_OF_MONTH);
                for (int d = 1; d <= maxDay; d++) buckets.put(String.valueOf(d), 0.0);
                for (Expense e : filtered) {
                    if ("expense".equals(e.getType())) {
                        Calendar c = Calendar.getInstance(); c.setTimeInMillis(e.getDate());
                        buckets.merge(String.valueOf(c.get(Calendar.DAY_OF_MONTH)), e.getAmount(), Double::sum);
                    }
                }
                break;
            case PERIOD_YEAR:
                String[] months = {"T1","T2","T3","T4","T5","T6","T7","T8","T9","T10","T11","T12"};
                for (String m : months) buckets.put(m, 0.0);
                for (Expense e : filtered) {
                    if ("expense".equals(e.getType())) {
                        Calendar c = Calendar.getInstance(); c.setTimeInMillis(e.getDate());
                        buckets.merge(months[c.get(Calendar.MONTH)], e.getAmount(), Double::sum);
                    }
                }
                break;
        }

        int idx = 0;
        for (Map.Entry<String, Double> entry : buckets.entrySet()) {
            entries.add(new BarEntry(idx++, entry.getValue().floatValue()));
            labels.add(entry.getKey());
        }

        BarDataSet ds = new BarDataSet(entries, "Chi tiêu");
        ds.setColor(Color.parseColor("#D82D8B"));
        ds.setValueTextColor(Color.parseColor("#666666"));
        ds.setValueTextSize(9f);

        binding.barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        binding.barChart.getXAxis().setLabelCount(Math.min(labels.size(), 12));
        binding.barChart.getXAxis().setTextSize(10f);
        binding.barChart.setData(new BarData(ds));
        binding.barChart.setFitBars(true);
        binding.barChart.invalidate();
    }

    private void updateCategoryList(Map<String, Double> catMap, double totalExp) {
        List<CategoryStatAdapter.Item> items = new ArrayList<>();
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(catMap.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        for (Map.Entry<String, Double> e : sorted) {
            double pct = totalExp > 0 ? (e.getValue() / totalExp * 100) : 0;
            items.add(new CategoryStatAdapter.Item(e.getKey(), e.getValue(), pct));
        }
        catAdapter.setData(items);
    }

    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }
}
