package com.example.spendingtracker.ui.ai;

import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GeminiService {

    private static final String TAG = "GeminiService";

    
    private static final String API_KEY = "YOUR_GEMINI_API_KEY";

    
    private static final String MODEL = "gemini-2.0-flash-lite";
    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/"
                    + MODEL + ":generateContent?key=" + API_KEY;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public interface Callback {
        void onResponse(String text);
        void onError(String error);
    }

    public void ask(String systemContext, String userMessage, Callback callback) {
        if (API_KEY.equals("YOUR_GEMINI_API_KEY")) {
            callback.onError("NO_KEY");
            return;
        }

        executor.execute(() -> {
            try {
                
                String fullPrompt = systemContext + "\n\nCâu hỏi của người dùng: " + userMessage;

                JSONObject requestBody = new JSONObject();

                JSONArray contents = new JSONArray();
                JSONObject content  = new JSONObject();
                JSONArray  parts    = new JSONArray();
                parts.put(new JSONObject().put("text", fullPrompt));
                content.put("role", "user");
                content.put("parts", parts);
                contents.put(content);
                requestBody.put("contents", contents);

                
                JSONObject config = new JSONObject();
                config.put("temperature", 0.7);
                config.put("maxOutputTokens", 800);
                requestBody.put("generationConfig", config);

                HttpURLConnection conn = (HttpURLConnection) new URL(ENDPOINT).openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(20000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(requestBody.toString().getBytes("UTF-8"));
                }

                int code = conn.getResponseCode();
                if (code != 200) {
                    BufferedReader errReader = new BufferedReader(
                            new InputStreamReader(conn.getErrorStream(), "UTF-8"));
                    StringBuilder err = new StringBuilder();
                    String line;
                    while ((line = errReader.readLine()) != null) err.append(line);
                    callback.onError("HTTP " + code + ": " + err);
                    return;
                }

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);

                JSONObject resp = new JSONObject(sb.toString());
                String text = resp
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text");

                callback.onResponse(text);

            } catch (Exception e) {
                callback.onError("Lỗi kết nối: " + e.getMessage());
            }
        });
    }
}
