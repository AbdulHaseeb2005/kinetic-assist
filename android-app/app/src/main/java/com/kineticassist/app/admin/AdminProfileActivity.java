package com.kineticassist.app.admin;

import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.AdminRepository;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.models.UserDto;
import com.kineticassist.app.util.RoleHome;

public class AdminProfileActivity extends BaseActivity {

    private final AdminRepository repository = new AdminRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("ADMIN")) {
            return;
        }
        setContentView(R.layout.activity_admin_profile);
        setupHeader("Admin Profile", "Administrator account");

        ((TextView) findViewById(R.id.adminProfileName)).setText(tokenManager.getName());
        ((TextView) findViewById(R.id.adminProfileEmail)).setText(tokenManager.getEmail());
        ((TextInputEditText) findViewById(R.id.adminProfileNameInput)).setText(tokenManager.getName());
        ((TextInputEditText) findViewById(R.id.adminProfilePhoneInput)).setText(tokenManager.getPhone());

        findViewById(R.id.adminProfileSave).setOnClickListener(v -> save());
        findViewById(R.id.adminProfileLogout).setOnClickListener(v -> confirmLogout());
        RoleHome.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_admin_profile);
        loadProfile();
    }

    private void loadProfile() {
        repository.profile(new ApiCallback<>() {
            @Override
            public void onSuccess(UserDto data) {
                if (data == null) {
                    return;
                }
                ((TextView) findViewById(R.id.adminProfileName)).setText(data.fullName);
                ((TextView) findViewById(R.id.adminProfileEmail)).setText(data.email);
                ((TextInputEditText) findViewById(R.id.adminProfileNameInput)).setText(data.fullName);
                ((TextInputEditText) findViewById(R.id.adminProfilePhoneInput)).setText(data.phone);
            }

            @Override
            public void onError(String message, int statusCode) {
                // Session values remain visible.
            }
        });
    }

    private void save() {
        String name = value(R.id.adminProfileNameInput);
        String phone = value(R.id.adminProfilePhoneInput);
        if (name.isEmpty()) {
            showMessage(getString(R.string.required_fields));
            return;
        }
        showLoading("Saving profile…");
        repository.updateProfile(name, phone, new ApiCallback<>() {
            @Override
            public void onSuccess(UserDto data) {
                hideLoading();
                tokenManager.saveName(name);
                ((TextView) findViewById(R.id.adminProfileName)).setText(name);
                showMessage("Profile updated.");
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private String value(int id) {
        TextInputEditText input = findViewById(id);
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
