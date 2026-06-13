package com.example.spendingtracker.ui.detail;

import android.os.Bundle;
import android.view.*;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.databinding.ActivityDetailBinding;
import com.example.spendingtracker.ui.home.ExpenseViewModel;
import com.example.spendingtracker.utils.FormatUtils;
import java.text.SimpleDateFormat;
import java.util.*;

public class DetailActivity extends AppCompatActivity {

    public static final String EXTRA_FIREBASE_ID = "firebase_id";

    private ActivityDetailBinding binding;
    private ExpenseViewModel viewModel;
    private Expense currentExpense;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Chi tiết giao dịch");
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(ExpenseViewModel.class);

        String firebaseId = getIntent().getStringExtra(EXTRA_FIREBASE_ID);
        if (firebaseId != null) {
            viewModel.getExpenseById(firebaseId).observe(this, expense -> {
                if (expense != null) { currentExpense = expense; bindExpense(expense); }
            });
        }
    }

    private void bindExpense(Expense e) {
        boolean isIncome = "income".equals(e.getType());

        binding.tvTitle.setText(e.getTitle());
        binding.tvAmount.setText((isIncome ? "+" : "-") + FormatUtils.formatCurrency(e.getAmount()));
        binding.tvAmount.setTextColor(getColor(isIncome ? R.color.income_green : R.color.expense_red));
        binding.tvCategory.setText(FormatUtils.getCategoryEmoji(e.getCategory()) + "  " + e.getCategory());
        binding.tvType.setText(isIncome ? "Thu nhập" : "Chi tiêu");
        binding.tvType.setBackgroundTintList(getColorStateList(
            isIncome ? R.color.income_green : R.color.brand_pink));
        binding.tvDate.setText(new SimpleDateFormat("dd/MM/yyyy  HH:mm", Locale.getDefault())
            .format(new Date(e.getDate())));
        binding.tvNote.setText(e.getNote() != null && !e.getNote().isEmpty()
            ? e.getNote() : "Không có ghi chú");

        
        if (e.getImageUrl() != null && !e.getImageUrl().isEmpty()) {
            binding.ivReceipt.setVisibility(View.VISIBLE);
            binding.tvNoImage.setVisibility(View.GONE);
            Glide.with(this).load(e.getImageUrl())
                .centerCrop().into(binding.ivReceipt);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.detail_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_delete) {
            new AlertDialog.Builder(this)
                .setTitle("Xoá giao dịch")
                .setMessage("Bạn có chắc muốn xoá giao dịch này?")
                .setPositiveButton("Xoá", (d, w) -> {
                    if (currentExpense != null) {
                        viewModel.delete(currentExpense);
                        Toast.makeText(this, "Đã xoá", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton("Huỷ", null).show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
