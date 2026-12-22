package com.kineticassist.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ProgressBar;

import androidx.annotation.Nullable;

import com.kineticassist.app.auth.LoginActivity;
import com.kineticassist.app.util.RoleHome;

public class SplashActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ProgressBar progress = findViewById(R.id.splashProgress);
        if (progress != null) {
            progress.setProgress(35);
            new Handler(Looper.getMainLooper()).postDelayed(() -> progress.setProgress(85), 450);
        }

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (tokenManager.isLoggedIn()) {
                RoleHome.start(this);
            } else {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
        }, 1600);
    }
}
