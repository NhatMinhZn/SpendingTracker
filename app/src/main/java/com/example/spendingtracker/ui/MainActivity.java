package com.example.spendingtracker.ui;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.spendingtracker.R;
import com.example.spendingtracker.ui.ai.AiInsightsFragment;
import com.example.spendingtracker.ui.auth.LoginActivity;
import com.example.spendingtracker.ui.home.HomeFragment;
import com.example.spendingtracker.ui.profile.ProfileFragment;
import com.example.spendingtracker.ui.security.PasscodeActivity;
import com.example.spendingtracker.ui.security.PasscodeManager;
import com.example.spendingtracker.ui.stats.StatsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private static final int RC_PASSCODE = 1001;
    private PasscodeManager passcodeManager;
    private boolean authenticated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        passcodeManager = new PasscodeManager(this);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment f = null;
            int id = item.getItemId();
            if (id == R.id.nav_home)        f = new HomeFragment();
            else if (id == R.id.nav_stats)   f = new StatsFragment();
            else if (id == R.id.nav_ai)      f = new AiInsightsFragment();
            else if (id == R.id.nav_profile) f = new ProfileFragment();
            if (f != null) { loadFragment(f); return true; }
            return false;
        });

        
        if (passcodeManager.isPinSet() && !authenticated) {
            Intent intent = new Intent(this, PasscodeActivity.class);
            intent.putExtra(PasscodeActivity.EXTRA_MODE, PasscodeActivity.MODE_VERIFY);
            startActivityForResult(intent, RC_PASSCODE);
        } else {
            authenticated = true;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_PASSCODE) {
            if (resultCode == RESULT_OK) {
                authenticated = true;
            } else {
                
                finish();
            }
        }
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit();
    }
}
