package com.example.spendingtracker.utils;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormatUtils {

    public static String formatCurrency(double amount) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        return nf.format(amount) + " ₫";
    }

    public static String formatDate(long timestamp) {
        if (timestamp <= 0) return "--/--/----";
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    public static String getCategoryEmoji(String category) {
        if (category == null) return "💰";
        switch (category) {
            case "Ăn uống":     return "🍜";
            case "Di chuyển":   return "🚗";
            case "Mua sắm":     return "🛍️";
            case "Giải trí":    return "🎮";
            case "Sức khỏe":    return "💊";
            case "Giáo dục":    return "📚";
            case "Hóa đơn":     return "💡";
            default:             return "💰";
        }
    }
}
