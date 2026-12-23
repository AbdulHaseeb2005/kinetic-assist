package com.kineticassist.app.provider;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.ProviderRepository;
import com.kineticassist.app.models.ProviderProfileDto;
import com.kineticassist.app.models.ProviderProfileUpdateBody;
import com.kineticassist.app.util.RoleHome;

import java.util.Locale;

public class ProviderProfileActivity extends BaseActivity {

    private final ProviderRepository repository = new ProviderRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("PROVIDER")) {
            return;
        }
        setContentView(R.layout.activity_provider_profile);
        setupHeader(getString(R.string.provider_profile), "Your captain profile");

        findViewById(R.id.providerProfileSave).setOnClickListener(v -> save());
        findViewById(R.id.providerProfileManageServices).setOnClickListener(v ->
                startActivity(new Intent(this, ManageServicesActivity.class)));
        findViewById(R.id.providerProfileEarnings).setOnClickListener(v ->
                startActivity(new Intent(this, ProviderEarningsActivity.class)));
        findViewById(R.id.providerProfileLogout).setOnClickListener(v -> confirmLogout());
        RoleHome.setupProviderNav(this, findViewById(R.id.bottomNav), R.id.nav_provider_profile);
        loadProfile();
    }

    private void loadProfile() {
        showLoading("Loading profile…");
        repository.profile(new ApiCallback<>() {
            @Override
            public void onSuccess(ProviderProfileDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                ((TextView) findViewById(R.id.providerProfileName)).setText(data.fullName);
                ((TextView) findViewById(R.id.providerProfileEmail)).setText(data.email);
                ((TextView) findViewById(R.id.providerProfileStatus)).setText(
                        (data.verified ? "Verified" : "Pending verification") + " • " + (data.online ? "Online" : "Offline"));
                ((TextView) findViewById(R.id.providerProfileRating)).setText(
                        "★ " + String.format(Locale.US, "%.1f", data.rating == null ? 0.0 : data.rating));
                ((TextView) findViewById(R.id.providerProfileJobs)).setText(String.valueOf(data.completedJobs));
                ((TextView) findViewById(R.id.providerProfileServices)).setText(String.valueOf(data.services.size()));

                ((TextInputEditText) findViewById(R.id.providerProfileNameInput)).setText(data.fullName);
                ((TextInputEditText) findViewById(R.id.providerProfilePhoneInput)).setText(data.phone);
                ((TextInputEditText) findViewById(R.id.providerProfileEmailInput)).setText(data.email);
                ((TextInputEditText) findViewById(R.id.providerProfileSkillsInput)).setText(data.skills);
                ((TextInputEditText) findViewById(R.id.providerProfileBioInput)).setText(data.bio);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void save() {
        String name = value(R.id.providerProfileNameInput);
        String phone = value(R.id.providerProfilePhoneInput);
        String email = value(R.id.providerProfileEmailInput);
        String currentPassword = value(R.id.providerProfileCurrentPasswordInput);
        String password = value(R.id.providerProfilePasswordInput);
        String skills = value(R.id.providerProfileSkillsInput);
        String bio = value(R.id.providerProfileBioInput);
        if (name.isEmpty() || email.isEmpty()) {
            showMessage("Name and email are required.");
            return;
        }
        if (!password.isEmpty() && currentPassword.isEmpty()) {
            showMessage("Enter your current password to change it.");
            return;
        }
        if (!password.isEmpty() && password.length() < 8) {
            showMessage("Password must be at least 8 characters.");
            return;
        }
        showLoading("Saving profile…");
        repository.updateProfile(new ProviderProfileUpdateBody(name, phone, skills, bio, email,
                password.isEmpty() ? null : password,
                currentPassword.isEmpty() ? null : currentPassword), new ApiCallback<>() {
            @Override
            public void onSuccess(ProviderProfileDto data) {
                hideLoading();
                tokenManager.saveName(name);
                tokenManager.saveEmail(email);
                ((TextInputEditText) findViewById(R.id.providerProfileCurrentPasswordInput)).setText("");
                ((TextInputEditText) findViewById(R.id.providerProfilePasswordInput)).setText("");
                ((TextView) findViewById(R.id.providerProfileEmail)).setText(email);
                showMessage("Profile updated.");
                loadProfile();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private String value(int viewId) {
        TextInputEditText input = findViewById(viewId);
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
