package com.example.spendingtracker.ui.security;

import android.content.Context;
import android.content.SharedPreferences;
import java.security.MessageDigest;

public class PasscodeManager {

    private static final String PREFS = "secure_prefs";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_PIN_SET = "pin_set";
    private static final String KEY_BIOMETRIC_ENABLED = "biometric_enabled";

    private final SharedPreferences prefs;

    public PasscodeManager(Context context) {
        
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isPinSet() {
        return prefs.getBoolean(KEY_PIN_SET, false);
    }

    public void setPin(String pin) {
        prefs.edit()
            .putString(KEY_PIN_HASH, hash(pin))
            .putBoolean(KEY_PIN_SET, true)
            .apply();
    }

    public boolean verifyPin(String pin) {
        String stored = prefs.getString(KEY_PIN_HASH, "");
        return stored.equals(hash(pin));
    }

    public void clearPin() {
        prefs.edit()
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_PIN_SET, false)
            .apply();
    }

    public boolean isBiometricEnabled() {
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false);
    }

    public void setBiometricEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply();
    }

    private String hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return input; 
        }
    }
}
