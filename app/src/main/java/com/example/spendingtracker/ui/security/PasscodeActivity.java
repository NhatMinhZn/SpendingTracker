package com.example.spendingtracker.ui.security;

import android.content.Intent;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spendingtracker.R;
import com.example.spendingtracker.ui.MainActivity;

public class PasscodeActivity extends AppCompatActivity {

    public static final String MODE_VERIFY = "verify";
    public static final String MODE_SET = "set";
    public static final String EXTRA_MODE = "mode";

    private final int[] dotIds = {R.id.dot1, R.id.dot2, R.id.dot3, R.id.dot4, R.id.dot5, R.id.dot6};
    private StringBuilder inputPin = new StringBuilder();
    private String firstPin = null;
    private String mode;
    private PasscodeManager manager;
    private TextView tvTitle, tvSubtitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passcode);

        manager = new PasscodeManager(this);
        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) mode = MODE_VERIFY;

        tvTitle = findViewById(R.id.tv_passcode_title);
        tvSubtitle = findViewById(R.id.tv_passcode_subtitle);

        if (MODE_SET.equals(mode)) {
            tvTitle.setText("Tạo mã PIN mới");
            tvSubtitle.setText("Nhập mã PIN 6 chữ số của bạn");
        }

        setupButtons();

        
        if (MODE_VERIFY.equals(mode) && manager.isBiometricEnabled() &&
                BiometricHelper.isBiometricAvailable(this)) {
            triggerBiometric();
        }

        findViewById(R.id.tv_use_password).setOnClickListener(v -> {
            
            setResult(RESULT_CANCELED);
            finish();
        });
    }

    private void setupButtons() {
        int[] btnIds = {R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4, R.id.btn5,
                        R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9, R.id.btn0};
        String[] nums = {"1","2","3","4","5","6","7","8","9","0"};

        for (int i = 0; i < btnIds.length; i++) {
            final String digit = nums[i];
            Button btn = findViewById(btnIds[i]);
            if (btn != null) btn.setOnClickListener(v -> onDigit(digit));
        }

        Button btnDel = findViewById(R.id.btn_delete);
        if (btnDel != null) btnDel.setOnClickListener(v -> onDelete());

        Button btnBio = findViewById(R.id.btn_biometric);
        if (btnBio != null) {
            btnBio.setVisibility(manager.isBiometricEnabled() &&
                BiometricHelper.isBiometricAvailable(this) ? View.VISIBLE : View.INVISIBLE);
            btnBio.setOnClickListener(v -> triggerBiometric());
        }
    }

    private void onDigit(String digit) {
        if (inputPin.length() >= 6) return;
        inputPin.append(digit);
        updateDots();
        if (inputPin.length() == 6) processPin();
    }

    private void onDelete() {
        if (inputPin.length() > 0) {
            inputPin.deleteCharAt(inputPin.length() - 1);
            updateDots();
        }
    }

    private void updateDots() {
        for (int i = 0; i < dotIds.length; i++) {
            View dot = findViewById(dotIds[i]);
            if (dot != null) {
                dot.setBackground(getDrawable(
                    i < inputPin.length() ? R.drawable.bg_dot_filled : R.drawable.bg_dot_empty));
            }
        }
    }

    private void processPin() {
        String pin = inputPin.toString();

        if (MODE_VERIFY.equals(mode)) {
            if (manager.verifyPin(pin)) {
                onAuthSuccess();
            } else {
                onWrongPin();
            }
        } else { 
            if (firstPin == null) {
                firstPin = pin;
                inputPin = new StringBuilder();
                updateDots();
                tvTitle.setText("Xác nhận mã PIN");
                tvSubtitle.setText("Nhập lại mã PIN vừa tạo");
            } else {
                if (firstPin.equals(pin)) {
                    manager.setPin(pin);
                    setResult(RESULT_OK);
                    finish();
                } else {
                    firstPin = null;
                    inputPin = new StringBuilder();
                    updateDots();
                    tvTitle.setText("Tạo mã PIN mới");
                    tvSubtitle.setText("PIN không khớp. Thử lại!");
                    shakeLayout();
                }
            }
        }
    }

    private void onAuthSuccess() {
        setResult(RESULT_OK);
        finish();
    }

    private void onWrongPin() {
        inputPin = new StringBuilder();
        updateDots();
        tvSubtitle.setText("PIN không đúng. Thử lại!");
        shakeLayout();
        vibrate();
    }

    private void triggerBiometric() {
        BiometricHelper.showPrompt(this, "Xác thực sinh trắc học",
            "Dùng vân tay hoặc khuôn mặt để đăng nhập",
            new BiometricHelper.BiometricCallback() {
                @Override public void onSuccess() { onAuthSuccess(); }
                @Override public void onFailed() {}
                @Override public void onError(String message) {}
            });
    }

    private void shakeLayout() {
        View dots = findViewById(R.id.layout_dots);
        if (dots != null) dots.startAnimation(
            AnimationUtils.loadAnimation(this, android.R.anim.cycle_interpolator));
    }

    private void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createWaveform(new long[]{0, 80, 80, 80}, -1));
        } catch (Exception ignored) {}
    }
}
