package com.kineticassist.app.customer;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.UserDto;
import com.kineticassist.app.util.RoleHome;

public class CustomerProfileActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private TextInputEditText nameInput;
    private TextInputEditText phoneInput;
    private TextInputEditText emailInput;
    private TextInputEditText currentPasswordInput;
    private TextInputEditText passwordInput;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_customer_profile);
        setupHeader(getString(R.string.my_profile), "Manage your customer account");

        nameInput = findViewById(R.id.profileNameInput);
        phoneInput = findViewById(R.id.profilePhoneInput);
        emailInput = findViewById(R.id.profileEmailInput);
        currentPasswordInput = findViewById(R.id.profileCurrentPasswordInput);
        passwordInput = findViewById(R.id.profilePasswordInput);
        ((TextView) findViewById(R.id.profileName)).setText(tokenManager.getName());
        ((TextView) findViewById(R.id.profileEmail)).setText(tokenManager.getEmail());
        nameInput.setText(tokenManager.getName());
        phoneInput.setText(tokenManager.getPhone());
        emailInput.setText(tokenManager.getEmail());

        Button save = findViewById(R.id.profileSave);
        save.setOnClickListener(v -> saveProfile());

        findViewById(R.id.profileLogout).setOnClickListener(v -> confirmLogout());
        RoleHome.setupCustomerNav(this, findViewById(R.id.bottomNav), R.id.nav_customer_profile);
        loadProfile();
    }

    private void loadProfile() {
        repository.profile(new ApiCallback<>() {
            @Override
            public void onSuccess(UserDto data) {
                if (data == null) {
                    return;
                }
                ((TextView) findViewById(R.id.profileName)).setText(data.fullName);
                ((TextView) findViewById(R.id.profileEmail)).setText(data.email);
                nameInput.setText(data.fullName);
                phoneInput.setText(data.phone);
                emailInput.setText(data.email);
            }

            @Override
            public void onError(String message, int statusCode) {
                // The cached session values are enough to show this screen.
            }
        });
    }

    private void saveProfile() {
        String name = nameInput.getText() == null ? "" : nameInput.getText().toString().trim();
        String phone = phoneInput.getText() == null ? "" : phoneInput.getText().toString().trim();
        String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
        String currentPassword = currentPasswordInput.getText() == null
                ? "" : currentPasswordInput.getText().toString().trim();
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString().trim();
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
        repository.updateProfile(name, phone, email, password.isEmpty() ? null : password,
                currentPassword.isEmpty() ? null : currentPassword, new ApiCallback<>() {
            @Override
            public void onSuccess(UserDto data) {
                hideLoading();
                tokenManager.saveName(name);
                tokenManager.saveEmail(email);
                currentPasswordInput.setText("");
                passwordInput.setText("");
                ((TextView) findViewById(R.id.profileName)).setText(name);
                ((TextView) findViewById(R.id.profileEmail)).setText(email);
                showMessage("Profile updated.");
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }
}
