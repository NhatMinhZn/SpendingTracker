package com.example.spendingtracker.ui.add;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.databinding.ActivityAddExpenseBinding;
import com.example.spendingtracker.ui.home.ExpenseViewModel;
import com.example.spendingtracker.utils.FormatUtils;
import com.google.android.material.chip.Chip;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AddExpenseActivity extends AppCompatActivity {

    private ActivityAddExpenseBinding binding;
    private ExpenseViewModel viewModel;
    private Uri selectedImageUri = null;
    private Uri cameraImageUri = null;
    private String selectedCategory = "Ăn uống";
    private String selectedType = "expense";
    private Calendar selectedDate = Calendar.getInstance();

    private final ActivityResultLauncher<Intent> cameraLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && cameraImageUri != null) {
                selectedImageUri = cameraImageUri;
                showSelectedImage(selectedImageUri);
                runTextRecognition(cameraImageUri);
            }
        });

    private final ActivityResultLauncher<Intent> galleryLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                selectedImageUri = result.getData().getData();
                showSelectedImage(selectedImageUri);
                runTextRecognition(selectedImageUri);
            }
        });

    private final ActivityResultLauncher<String[]> permissionLauncher =
        registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), perms -> {
            boolean allGranted = true;
            for (Boolean v : perms.values()) { if (!v) { allGranted = false; break; } }
            if (allGranted) openCamera();
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddExpenseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(ExpenseViewModel.class);

        setupToolbar();
        setupTypeToggle();
        setupCategoryChips();
        setupDatePicker();
        setupImageButtons();
        setupSaveButton();
        setupBudgetWatcher();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thêm giao dịch");
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupTypeToggle() {
        binding.btnExpense.setOnClickListener(v -> {
            selectedType = "expense";
            binding.btnExpense.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.expense_red));
            binding.btnIncome.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.surface_card));
            checkBudgetStatus();
        });
        binding.btnIncome.setOnClickListener(v -> {
            selectedType = "income";
            binding.btnIncome.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.income_green));
            binding.btnExpense.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.surface_card));
            binding.tvBudgetWarning.setVisibility(View.GONE);
        });
    }

    private void setupCategoryChips() {
        binding.chipGroupCategory.removeAllViews();
        String[] categories = {"Ăn uống", "Di chuyển", "Mua sắm", "Giải trí", "Sức khỏe", "Giáo dục", "Hóa đơn", "Khác"};
        for (String cat : categories) {
            Chip chip = new Chip(this);
            chip.setText(FormatUtils.getCategoryEmoji(cat) + " " + cat);
            chip.setCheckable(true);
            chip.setTag(cat);
            chip.setChecked(cat.equals(selectedCategory));
            chip.setOnCheckedChangeListener((btn, checked) -> {
                if (checked) { selectedCategory = cat; checkBudgetStatus(); }
            });
            binding.chipGroupCategory.addView(chip);
        }
    }

    private void selectCategoryChip(String category) {
        for (int i = 0; i < binding.chipGroupCategory.getChildCount(); i++) {
            Chip chip = (Chip) binding.chipGroupCategory.getChildAt(i);
            if (category.equals(chip.getTag())) { chip.setChecked(true); break; }
        }
    }

    private void setupBudgetWatcher() {
        binding.etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { checkBudgetStatus(); }
        });
    }

    private void checkBudgetStatus() {
        if (!"expense".equals(selectedType)) return;
        String amountStr = binding.etAmount.getText().toString();
        if (amountStr.isEmpty()) { binding.tvBudgetWarning.setVisibility(View.GONE); return; }
        double inputAmount;
        try { inputAmount = Double.parseDouble(amountStr); } catch (NumberFormatException e) { return; }
        String monthYear = new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(selectedDate.getTime());
        viewModel.getBudgetByCategoryAndMonth(selectedCategory, monthYear).observe(this, budget -> {
            if (budget != null && budget.getMonthlyLimit() > 0) {
                viewModel.getSpentByCategoryAndMonth(selectedCategory, monthYear).observe(this, spent -> {
                    double currentSpent = spent != null ? spent : 0;
                    if (currentSpent + inputAmount > budget.getMonthlyLimit()) {
                        binding.tvBudgetWarning.setVisibility(View.VISIBLE);
                        binding.tvBudgetWarning.setText("⚠️ Vượt hạn mức hũ " + selectedCategory + " (Còn lại: " +
                            FormatUtils.formatCurrency(budget.getMonthlyLimit() - currentSpent) + ")");
                    } else { binding.tvBudgetWarning.setVisibility(View.GONE); }
                });
            } else { binding.tvBudgetWarning.setVisibility(View.GONE); }
        });
    }

    private void setupDatePicker() {
        updateDateDisplay();
        binding.btnPickDate.setOnClickListener(v ->
            new DatePickerDialog(this, (dp, y, m, d) -> {
                selectedDate.set(y, m, d); updateDateDisplay(); checkBudgetStatus();
            }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH)).show());
    }

    private void updateDateDisplay() {
        binding.tvSelectedDate.setText(new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate.getTime()));
    }

    private void setupImageButtons() {
        binding.btnCamera.setOnClickListener(v -> checkCameraPermissionAndOpen());
        binding.btnGallery.setOnClickListener(v -> openGallery());
        binding.btnRemoveImage.setOnClickListener(v -> {
            selectedImageUri = null;
            binding.ivSelectedImage.setVisibility(View.GONE);
            binding.btnRemoveImage.setVisibility(View.GONE);
            binding.layoutImageButtons.setVisibility(View.VISIBLE);
        });
    }

    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
            openCamera();
        else permissionLauncher.launch(new String[]{Manifest.permission.CAMERA});
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            File photoFile = File.createTempFile("EXPENSE_", ".jpg", getExternalFilesDir(Environment.DIRECTORY_PICTURES));
            cameraImageUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);
            cameraLauncher.launch(intent);
        } catch (IOException ignored) {}
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private void showSelectedImage(Uri uri) {
        if (uri != null) {
            binding.ivSelectedImage.setVisibility(View.VISIBLE);
            binding.btnRemoveImage.setVisibility(View.VISIBLE);
            binding.layoutImageButtons.setVisibility(View.GONE);
            Glide.with(this).load(uri).centerCrop().into(binding.ivSelectedImage);
        }
    }

    private void runTextRecognition(Uri uri) {
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            Toast.makeText(this, "Đang quét hóa đơn...", Toast.LENGTH_SHORT).show();
            recognizer.process(image)
                .addOnSuccessListener(this::processTextRecognitionResult)
                .addOnFailureListener(e -> Toast.makeText(this, "Không thể đọc hóa đơn", Toast.LENGTH_SHORT).show());
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void processTextRecognitionResult(Text texts) {
        String fullText = texts.getText();
        if (fullText.isEmpty()) return;
        if (!texts.getTextBlocks().isEmpty())
            binding.etTitle.setText(texts.getTextBlocks().get(0).getLines().get(0).getText());
        double detectedAmount = extractAdvancedAmount(texts);
        if (detectedAmount > 0) binding.etAmount.setText(String.valueOf((int)detectedAmount));
        Pattern datePattern = Pattern.compile("\\b(\\d{1,2})[/|-](\\d{1,2})[/|-](\\d{4})\\b");
        Matcher dateMatcher = datePattern.matcher(fullText);
        if (dateMatcher.find()) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                Date parsedDate = sdf.parse(dateMatcher.group().replace("-", "/"));
                if (parsedDate != null) { selectedDate.setTime(parsedDate); updateDateDisplay(); }
            } catch (ParseException ignored) {}
        }
        suggestCategory(fullText.toLowerCase());
        Toast.makeText(this, "Đã quét xong hóa đơn!", Toast.LENGTH_SHORT).show();
    }

    private double extractAdvancedAmount(Text texts) {
        String[] keywords = {"tổng tiền", "thanh toán", "tổng cộng", "total", "cộng", "t.toán"};
        for (Text.TextBlock block : texts.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                for (String key : keywords) {
                    if (line.getText().toLowerCase().contains(key)) {
                        double amount = findAmountInString(line.getText());
                        if (amount > 1000) return amount;
                    }
                }
            }
        }
        List<Double> amounts = new ArrayList<>();
        Pattern pattern = Pattern.compile("\\b(\\d{1,3}([.,]\\d{3})*|\\d+)\\b");
        List<Text.TextBlock> blocks = texts.getTextBlocks();
        for (int i = blocks.size() / 2; i < blocks.size(); i++) {
            Matcher matcher = pattern.matcher(blocks.get(i).getText());
            while (matcher.find()) {
                try {
                    double val = Double.parseDouble(matcher.group().replaceAll("[.,]", ""));
                    if (val >= 1000 && val < 100000000) amounts.add(val);
                } catch (Exception ignored) {}
            }
        }
        return amounts.isEmpty() ? 0 : Collections.max(amounts);
    }

    private double findAmountInString(String text) {
        Pattern pattern = Pattern.compile("\\b(\\d{1,3}([.,]\\d{3})*|\\d+)\\b");
        Matcher matcher = pattern.matcher(text);
        double max = 0;
        while (matcher.find()) {
            try {
                double val = Double.parseDouble(matcher.group().replaceAll("[.,]", ""));
                if (val > max && val < 100000000) max = val;
            } catch (Exception ignored) {}
        }
        return max;
    }

    private void suggestCategory(String text) {
        String category = "Khác";
        if (text.contains("cafe") || text.contains("coffee") || text.contains("food") || text.contains("phở") || text.contains("cơm") || text.contains("ăn uống") || text.contains("trà sữa")) category = "Ăn uống";
        else if (text.contains("grab") || text.contains("taxi") || text.contains("xăng")) category = "Di chuyển";
        else if (text.contains("siêu thị") || text.contains("mart") || text.contains("shopee") || text.contains("lazada")) category = "Mua sắm";
        else if (text.contains("điện") || text.contains("nước") || text.contains("internet")) category = "Hóa đơn";
        else if (text.contains("xem phim") || text.contains("cinema")) category = "Giải trí";
        else if (text.contains("thuốc") || text.contains("bệnh viện")) category = "Sức khỏe";
        selectCategoryChip(category);
    }

    private void setupSaveButton() {
        binding.btnSave.setOnClickListener(v -> saveExpense());
    }

    private void saveExpense() {
        String title = binding.etTitle.getText().toString().trim();
        String amountStr = binding.etAmount.getText().toString().trim();
        if (title.isEmpty() || amountStr.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập tiêu đề và số tiền", Toast.LENGTH_SHORT).show();
            return;
        }

        Expense expense = new Expense(title, Double.parseDouble(amountStr), selectedCategory,
            binding.etNote.getText().toString(), null, selectedDate.getTimeInMillis(), selectedType);

        if (selectedImageUri != null) {
            
            binding.btnSave.setEnabled(false);
            binding.btnSave.setText("Đang lưu...");
            viewModel.insertWithImage(expense, selectedImageUri);
        } else {
            viewModel.insert(expense);
        }
        finish();
    }
}
