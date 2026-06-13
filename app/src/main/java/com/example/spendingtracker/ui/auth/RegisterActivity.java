package com.example.spendingtracker.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.spendingtracker.data.firebase.FirestoreRepository;
import com.example.spendingtracker.data.model.User;
import com.example.spendingtracker.databinding.ActivityRegisterBinding;
import com.example.spendingtracker.ui.MainActivity;
import com.google.firebase.auth.FirebaseAuth;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();

        binding.btnRegister.setOnClickListener(v -> register());
        binding.tvLogin.setOnClickListener(v -> finish());
    }

    private void register() {
        String name = binding.etName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();
        String confirmPassword = binding.etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(name)) { binding.etName.setError("Nhập họ tên"); return; }
        if (TextUtils.isEmpty(email)) { binding.etEmail.setError("Nhập email"); return; }
        if (TextUtils.isEmpty(password)) { binding.etPassword.setError("Nhập mật khẩu"); return; }
        if (password.length() < 6) { binding.etPassword.setError("Mật khẩu tối thiểu 6 ký tự"); return; }
        if (!password.equals(confirmPassword)) { binding.etConfirmPassword.setError("Mật khẩu không khớp"); return; }

        setLoading(true);
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && auth.getCurrentUser() != null) {
                        String uid = auth.getCurrentUser().getUid();
                        User user = new User(uid, name, email);

                        
                        FirestoreRepository repo = new FirestoreRepository(uid);
                        repo.saveUserProfile(user, new FirestoreRepository.OnCompleteListener<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                setLoading(false);
                                Toast.makeText(RegisterActivity.this, "Đăng ký thành công! Chào mừng " + name, Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(RegisterActivity.this, MainActivity.class));
                                finishAffinity();
                            }
                            @Override
                            public void onFailure(Exception e) {
                                setLoading(false);
                                
                                startActivity(new Intent(RegisterActivity.this, MainActivity.class));
                                finishAffinity();
                            }
                        });
                    } else {
                        setLoading(false);
                        String msg = task.getException() != null ? task.getException().getMessage() : "Đăng ký thất bại";
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!loading);
    }
}
