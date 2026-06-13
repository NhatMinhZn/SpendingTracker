package com.example.spendingtracker.ui.ai;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.databinding.FragmentAiInsightsBinding;
import com.example.spendingtracker.ui.home.ExpenseViewModel;
import com.example.spendingtracker.utils.FormatUtils;
import java.text.SimpleDateFormat;
import java.util.*;

public class AiInsightsFragment extends Fragment {

    private FragmentAiInsightsBinding binding;
    private ChatAdapter chatAdapter;
    private GeminiService gemini;
    private ExpenseViewModel viewModel;
    private List<Expense> cachedExpenses;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAiInsightsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        gemini = new GeminiService();
        viewModel = new ViewModelProvider(requireActivity()).get(ExpenseViewModel.class);
        chatAdapter = new ChatAdapter();
        binding.rvChat.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvChat.setAdapter(chatAdapter);

        viewModel.getAllExpenses().observe(getViewLifecycleOwner(), list -> cachedExpenses = list);

        
        mainHandler.postDelayed(() -> addAiMessage(
            "Xin chào! 👋 Tôi là AI tư vấn tài chính của bạn.\n\n" +
            "Tôi có thể giúp bạn:\n" +
            "• 📊 Phân tích chi tiêu hàng tháng\n" +
            "• 💡 Gợi ý tiết kiệm thông minh\n" +
            "• ⚠️ Cảnh báo khi chi tiêu vượt mức\n" +
            "• 🔮 Dự báo tài chính cuối tháng\n\n" +
            "Hãy hỏi tôi bất cứ điều gì!"), 400);

        setupListeners();
    }

    private void setupListeners() {
        binding.btnSend.setOnClickListener(v -> sendMessage());
        binding.etChatInput.setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_SEND) { sendMessage(); return true; }
            return false;
        });
        binding.chipAnalyze.setOnClickListener(v  -> sendUserMessage("Phân tích chi tiêu tháng này của tôi"));
        binding.chipSave.setOnClickListener(v     -> sendUserMessage("Gợi ý cách tiết kiệm tiền cho tôi"));
        binding.chipOverspend.setOnClickListener(v-> sendUserMessage("Tôi có đang chi tiêu quá mức không?"));
        binding.chipForecast.setOnClickListener(v -> sendUserMessage("Dự báo tài chính cuối tháng này của tôi"));
        binding.btnAnalyzeAll.setOnClickListener(v-> sendUserMessage("Phân tích toàn diện tài chính và đưa ra lời khuyên cụ thể"));
    }

    private void sendMessage() {
        String text = binding.etChatInput.getText().toString().trim();
        if (TextUtils.isEmpty(text)) return;
        binding.etChatInput.setText("");
        sendUserMessage(text);
    }

    private void sendUserMessage(String text) {
        chatAdapter.addMessage(new ChatMessage(text, ChatMessage.TYPE_USER));
        scrollToBottom();
        askGemini(text);
    }

    private void askGemini(String msg) {
        setTyping(true);
        gemini.ask(buildContext(), msg, new GeminiService.Callback() {
            @Override public void onResponse(String r) {
                mainHandler.post(() -> { setTyping(false); addAiMessage(r); });
            }
            @Override public void onError(String e) {
                mainHandler.post(() -> {
                    setTyping(false);
                    if ("NO_KEY".equals(e)) {
                        addAiMessage("⚙️ Chưa có Gemini API Key.\n\n" +
                            "Cách lấy key miễn phí:\n" +
                            "1. Vào https://aistudio.google.com/app/apikey\n" +
                            "2. Nhấn \"Create API key\"\n" +
                            "3. Copy key\n" +
                            "4. Mở file GeminiService.java\n" +
                            "5. Thay YOUR_GEMINI_API_KEY bằng key vừa copy\n" +
                            "6. Build lại app");
                    } else {
                        addAiMessage("😕 Không kết nối được AI.\n\nLỗi: " + e);
                    }
                });
            }
        });
    }

    private String buildContext() {
        StringBuilder ctx = new StringBuilder();
        ctx.append("Dữ liệu tài chính người dùng:\n");
        if (cachedExpenses == null || cachedExpenses.isEmpty()) {
            ctx.append("Chưa có giao dịch nào.\n");
            return ctx.toString();
        }
        String thisMonth = new SimpleDateFormat("MM/yyyy", Locale.getDefault())
            .format(Calendar.getInstance().getTime());
        double inc = 0, exp = 0;
        Map<String, Double> cats = new LinkedHashMap<>();
        SimpleDateFormat sdf = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        for (Expense e : cachedExpenses) {
            if (!thisMonth.equals(sdf.format(new Date(e.getDate())))) continue;
            if ("income".equals(e.getType())) inc += e.getAmount();
            else { exp += e.getAmount(); cats.merge(e.getCategory(), e.getAmount(), Double::sum); }
        }
        ctx.append("Tháng ").append(thisMonth).append(":\n");
        ctx.append("- Thu: ").append(FormatUtils.formatCurrency(inc)).append("\n");
        ctx.append("- Chi: ").append(FormatUtils.formatCurrency(exp)).append("\n");
        ctx.append("- Số dư: ").append(FormatUtils.formatCurrency(inc - exp)).append("\n");
        cats.forEach((k,v) -> ctx.append("  + ").append(k).append(": ").append(FormatUtils.formatCurrency(v)).append("\n"));
        ctx.append("Tổng giao dịch lịch sử: ").append(cachedExpenses.size());
        return ctx.toString();
    }

    private void addAiMessage(String text) {
        chatAdapter.addMessage(new ChatMessage(text, ChatMessage.TYPE_AI));
        scrollToBottom();
    }

    private void scrollToBottom() {
        binding.rvChat.post(() -> binding.rvChat.smoothScrollToPosition(chatAdapter.getItemCount() - 1));
    }

    private void setTyping(boolean on) {
        binding.layoutTyping.setVisibility(on ? View.VISIBLE : View.GONE);
        binding.btnSend.setEnabled(!on);
    }

    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }
}
