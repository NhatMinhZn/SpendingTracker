package com.example.spendingtracker.ui.ai;

public class ChatMessage {
    public static final int TYPE_AI = 0;
    public static final int TYPE_USER = 1;

    public final String text;
    public final int type;
    public final long timestamp;

    public ChatMessage(String text, int type) {
        this.text = text;
        this.type = type;
        this.timestamp = System.currentTimeMillis();
    }
}
