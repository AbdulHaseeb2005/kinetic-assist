package com.kineticassist.app;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kineticassist.app.auth.LoginActivity;
import com.kineticassist.app.auth.TokenManager;
import com.kineticassist.app.util.RoleHome;

/**
 * Shared behaviour for every screen: role protection, header wiring,
 * loading overlay, error messages, location permission and logout.
 */
public abstract class BaseActivity extends AppCompatActivity {

    protected TokenManager tokenManager;
    private Runnable pendingLocationAction;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                Runnable action = pendingLocationAction;
                pendingLocationAction = null;
                if (granted && action != null) {
                    action.run();
                } else if (action != null) {
                    showMessage("Location permission denied. You can type the address manually.");
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tokenManager = TokenManager.get(this);
    }

    protected TokenManager tokens() {
        return tokenManager;
    }

    /** Returns false and redirects when the session is missing or has the wrong role. */
    protected boolean requireRole(String expectedRole) {
        if (!tokenManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return false;
        }
        if (!expectedRole.equals(tokenManager.getRole())) {
            RoleHome.start(this);
            return false;
        }
        return true;
    }

    protected void setupHeader(String title, @Nullable String subtitle) {
        View back = findViewById(R.id.headerBack);
        TextView titleView = findViewById(R.id.headerTitle);
        TextView subtitleView = findViewById(R.id.headerSubtitle);
        View notifications = findViewById(R.id.headerNotifications);
        View avatar = findViewById(R.id.headerAvatar);

        if (back != null) {
            back.setOnClickListener(v -> finish());
            back.setVisibility(View.VISIBLE);
        }
        if (titleView != null) {
            titleView.setText(title);
        }
        if (subtitleView != null) {
            if (subtitle == null || subtitle.isBlank()) {
                subtitleView.setVisibility(View.GONE);
            } else {
                subtitleView.setText(subtitle);
                subtitleView.setVisibility(View.VISIBLE);
            }
        }
        // This build has no push notifications; hide the icon instead of leaving a dead button.
        if (notifications != null) {
            notifications.setVisibility(View.GONE);
        }
        if (avatar != null) {
            avatar.setOnClickListener(v -> RoleHome.openProfile(this));
        }
    }

    protected void showLoading(String message) {
        View overlay = findViewById(R.id.loadingOverlay);
        if (overlay != null) {
            TextView text = findViewById(R.id.loadingText);
            if (text != null && message != null) {
                text.setText(message);
            }
            overlay.setVisibility(View.VISIBLE);
        }
    }

    protected void hideLoading() {
        View overlay = findViewById(R.id.loadingOverlay);
        if (overlay != null) {
            overlay.setVisibility(View.GONE);
        }
    }

    protected void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    protected void handleApiError(String message, int statusCode) {
        hideLoading();
        if (statusCode == 401) {
            tokenManager.clear();
            showMessage("Session expired. Please log in again.");
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        showMessage(message);
    }

    protected void withLocationPermission(Runnable action) {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            action.run();
        } else {
            pendingLocationAction = action;
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    protected void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout)
                .setMessage(R.string.logout_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    tokenManager.clear();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .show();
    }
}
