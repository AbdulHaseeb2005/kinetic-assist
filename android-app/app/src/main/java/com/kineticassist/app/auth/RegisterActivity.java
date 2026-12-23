package com.kineticassist.app.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.AuthRepository;
import com.kineticassist.app.models.LoginResponse;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

public class RegisterActivity extends BaseActivity {

    private final AuthRepository repository = new AuthRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        setupHeader("Create Account", "Customer registration");

        TextInputEditText nameInput = findViewById(R.id.registerNameInput);
        TextInputEditText emailInput = findViewById(R.id.registerEmailInput);
        TextInputEditText phoneInput = findViewById(R.id.registerPhoneInput);
        TextInputEditText passwordInput = findViewById(R.id.registerPasswordInput);
        TextInputEditText confirmInput = findViewById(R.id.registerConfirmInput);
        Button registerButton = findViewById(R.id.registerButton);

        findViewById(R.id.registerLoginLink).setOnClickListener(v -> finish());

        registerButton.setOnClickListener(v -> {
            String name = text(nameInput);
            String email = text(emailInput);
            String phone = text(phoneInput);
            String password = text(passwordInput);
            String confirm = text(confirmInput);

            if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
                showMessage(getString(R.string.required_fields));
                return;
            }
            if (!UiUtils.isEmailValid(email)) {
                showMessage(getString(R.string.invalid_email));
                return;
            }
            if (password.length() < 8) {
                showMessage(getString(R.string.password_too_short));
                return;
            }
            if (!password.equals(confirm)) {
                showMessage(getString(R.string.passwords_do_not_match));
                return;
            }

            registerButton.setEnabled(false);
            showLoading("Creating your account…");
            repository.register(name, email, phone, password, new ApiCallback<>() {
                @Override
                public void onSuccess(LoginResponse data) {
                    hideLoading();
                    registerButton.setEnabled(true);
                    if (data == null || data.user == null) {
                        showMessage(getString(R.string.something_went_wrong));
                        return;
                    }
                    if (!data.user.emailVerified) {
                        new MaterialAlertDialogBuilder(RegisterActivity.this)
                                .setTitle("Verify your email")
                                .setMessage("We sent a verification link to " + data.user.email
                                        + ". Open Gmail, click the link, then log in.")
                                .setPositiveButton("OK", (dialog, which) -> finish())
                                .setCancelable(false)
                                .show();
                        return;
                    }
                    if (data.token == null) {
                        showMessage(getString(R.string.something_went_wrong));
                        return;
                    }
                    tokenManager.saveSession(data);
                    RoleHome.start(RegisterActivity.this);
                }

                @Override
                public void onError(String message, int statusCode) {
                    registerButton.setEnabled(true);
                    handleApiError(message, statusCode);
                }
            });
        });
    }

    private String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
