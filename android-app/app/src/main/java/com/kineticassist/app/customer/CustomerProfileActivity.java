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
        ((TextView) findViewById(R.id.profileName)).setText(tokenManager.getName());
        ((TextView) findViewById(R.id.profileEmail)).setText(tokenManager.getEmail());
        nameInput.setText(tokenManager.getName());
        phoneInput.setText(tokenManager.getPhone());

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
                ((TextView) findViewById(R.id.profileName)).setText(name);
                showMessage("Profile updated.");
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }
}
