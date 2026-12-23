package com.kineticassist.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ProgressBar;

import androidx.annotation.Nullable;

import com.kineticassist.app.auth.LoginActivity;
import com.kineticassist.app.util.RoleHome;

public class SplashActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View logo = findViewById(R.id.splashLogo);
        if (logo != null) {
            logo.setAlpha(0f);
            logo.setScaleX(0.72f);
            logo.setScaleY(0.72f);
            logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(750)
                    .setInterpolator(new OvershootInterpolator(1.1f)).start();
        }
        View title = findViewById(R.id.splashTitle);
        if (title != null) {
            float offset = 20f * getResources().getDisplayMetrics().density;
            title.setAlpha(0f);
            title.setTranslationY(offset);
            title.animate().alpha(1f).translationY(0f).setStartDelay(220).setDuration(520)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }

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
