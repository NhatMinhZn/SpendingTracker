package com.example.spendingtracker.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.example.spendingtracker.R;
import com.example.spendingtracker.data.firebase.FirestoreRepository;
import com.example.spendingtracker.data.model.User;
import com.example.spendingtracker.databinding.FragmentProfileBinding;
import com.example.spendingtracker.ui.auth.LoginActivity;
import com.example.spendingtracker.ui.security.BiometricHelper;
import com.example.spendingtracker.ui.security.PasscodeActivity;
import com.example.spendingtracker.ui.security.PasscodeManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.text.SimpleDateFormat;
import java.util.*;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private FirebaseAuth auth;
    private FirestoreRepository repo;
    private User currentUser;
    private PasscodeManager passcodeManager;

    private final ActivityResultLauncher<String> pickImageLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) uploadAvatar(uri);
        });

    private final ActivityResultLauncher<Intent> passcodeLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == -1) { 
                Toast.makeText(requireContext(), "✅ Mã PIN đã được thiết lập!", Toast.LENGTH_SHORT).show();
                updatePinCardLabel();
            }
        });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        auth = FirebaseAuth.getInstance();
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) { goToLogin(); return; }

        repo = new FirestoreRepository(firebaseUser.getUid());
        passcodeManager = new PasscodeManager(requireContext());

        setupClickListeners();
        loadUserProfile();
        updatePinCardLabel();
    }

    private void loadUserProfile() {
        repo.getUserProfile().observe(getViewLifecycleOwner(), user -> {
            if (user == null) return;
            currentUser = user;
            binding.tvDisplayName.setText(user.getDisplayName());
            binding.tvEmail.setText(user.getEmail());
            String joined = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(new Date(user.getCreatedAt()));
            binding.tvJoinDate.setText("Tham gia từ " + joined);
            if (!TextUtils.isEmpty(user.getPhotoUrl())) {
                Glide.with(this).load(user.getPhotoUrl())
                    .placeholder(R.drawable.ic_avatar_placeholder)
                    .circleCrop().into(binding.ivAvatar);
            }
        });
    }

    private void setupClickListeners() {
        binding.ivAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.fabEditAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.cardEditName.setOnClickListener(v -> showEditNameDialog());
        binding.cardChangePassword.setOnClickListener(v -> changePassword());

        
        binding.cardPinSecurity.setOnClickListener(v -> showPinOptions());

        binding.cardExportData.setOnClickListener(v ->
            Toast.makeText(requireContext(), "Tính năng xuất dữ liệu đang phát triển", Toast.LENGTH_SHORT).show());
        binding.btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void updatePinCardLabel() {
        if (binding == null) return;
        boolean pinSet = passcodeManager.isPinSet();
        binding.tvPinLabel.setText(pinSet ? "🔐  Mã PIN (đã bật)" : "🔐  Thiết lập mã PIN");
        binding.tvPinStatus.setText(pinSet ? "Đang hoạt động" : "Chưa bật");
        binding.tvPinStatus.setTextColor(getResources().getColor(
            pinSet ? R.color.income_green : R.color.text_secondary, null));
    }

    private void showPinOptions() {
        boolean pinSet = passcodeManager.isPinSet();
        boolean bioAvailable = BiometricHelper.isBiometricAvailable(requireContext());

        String[] options;
        if (pinSet) {
            options = bioAvailable
                ? new String[]{"🔄 Đổi mã PIN", "🗑️ Xoá mã PIN",
                    passcodeManager.isBiometricEnabled() ? "📵 Tắt sinh trắc học" : "👆 Bật sinh trắc học"}
                : new String[]{"🔄 Đổi mã PIN", "🗑️ Xoá mã PIN"};
        } else {
            options = new String[]{"➕ Tạo mã PIN mới"};
        }

        new AlertDialog.Builder(requireContext())
            .setTitle("Bảo mật ứng dụng")
            .setItems(options, (d, which) -> {
                if (!pinSet) {
                    launchSetPin(); return;
                }
                if (which == 0) launchSetPin();
                else if (which == 1) confirmClearPin();
                else if (which == 2) toggleBiometric();
            })
            .setNegativeButton("Huỷ", null)
            .show();
    }

    private void launchSetPin() {
        Intent intent = new Intent(requireContext(), PasscodeActivity.class);
        intent.putExtra(PasscodeActivity.EXTRA_MODE, PasscodeActivity.MODE_SET);
        passcodeLauncher.launch(intent);
    }

    private void confirmClearPin() {
        new AlertDialog.Builder(requireContext())
            .setTitle("Xoá mã PIN")
            .setMessage("Bạn có chắc muốn xoá mã PIN? Ứng dụng sẽ không yêu cầu xác thực khi mở.")
            .setPositiveButton("Xoá", (d, w) -> {
                passcodeManager.clearPin();
                passcodeManager.setBiometricEnabled(false);
                updatePinCardLabel();
                Toast.makeText(requireContext(), "Đã xoá mã PIN", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Huỷ", null)
            .show();
    }

    private void toggleBiometric() {
        boolean current = passcodeManager.isBiometricEnabled();
        passcodeManager.setBiometricEnabled(!current);
        Toast.makeText(requireContext(),
            !current ? "✅ Đã bật sinh trắc học" : "📵 Đã tắt sinh trắc học",
            Toast.LENGTH_SHORT).show();
        updatePinCardLabel();
    }

    private void uploadAvatar(Uri uri) {
        binding.progressAvatar.setVisibility(View.VISIBLE);
        repo.uploadExpenseImage(uri, new FirestoreRepository.OnCompleteListener<String>() {
            @Override public void onSuccess(String url) {
                Map<String, Object> fields = new HashMap<>();
                fields.put("photoUrl", url);
                repo.updateUserProfile(fields, new FirestoreRepository.OnCompleteListener<Void>() {
                    @Override public void onSuccess(Void r) {
                        if (binding != null) {
                            binding.progressAvatar.setVisibility(View.GONE);
                            Glide.with(ProfileFragment.this).load(url)
                                .circleCrop().into(binding.ivAvatar);
                            Toast.makeText(requireContext(), "Cập nhật ảnh thành công!", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override public void onFailure(Exception e) {
                        if (binding != null) binding.progressAvatar.setVisibility(View.GONE);
                    }
                });
            }
            @Override public void onFailure(Exception e) {
                if (binding != null) binding.progressAvatar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Lỗi tải ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEditNameDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_name, null);
        android.widget.EditText etName = dialogView.findViewById(R.id.etNewName);
        if (currentUser != null) etName.setText(currentUser.getDisplayName());
        new AlertDialog.Builder(requireContext())
            .setTitle("Cập nhật tên")
            .setView(dialogView)
            .setPositiveButton("Lưu", (d, w) -> {
                String name = etName.getText().toString().trim();
                if (!TextUtils.isEmpty(name)) {
                    Map<String, Object> fields = new HashMap<>();
                    fields.put("displayName", name);
                    repo.updateUserProfile(fields, new FirestoreRepository.OnCompleteListener<Void>() {
                        @Override public void onSuccess(Void r) {
                            if (binding != null) binding.tvDisplayName.setText(name);
                            Toast.makeText(requireContext(), "Đã cập nhật!", Toast.LENGTH_SHORT).show();
                        }
                        @Override public void onFailure(Exception e) {
                            Toast.makeText(requireContext(), "Lỗi cập nhật", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            })
            .setNegativeButton("Huỷ", null).show();
    }

    private void changePassword() {
        String email = auth.getCurrentUser() != null ? auth.getCurrentUser().getEmail() : "";
        if (TextUtils.isEmpty(email)) return;
        auth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
            if (task.isSuccessful())
                Toast.makeText(requireContext(), "📧 Email đặt lại mật khẩu đã gửi tới " + email, Toast.LENGTH_LONG).show();
        });
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
            .setTitle("Đăng xuất")
            .setMessage("Bạn có chắc muốn đăng xuất?")
            .setPositiveButton("Đăng xuất", (d, w) -> { auth.signOut(); goToLogin(); })
            .setNegativeButton("Huỷ", null).show();
    }

    private void goToLogin() {
        startActivity(new Intent(requireContext(), LoginActivity.class));
        requireActivity().finishAffinity();
    }

    @Override
    public void onDestroyView() { super.onDestroyView(); binding = null; }
}
