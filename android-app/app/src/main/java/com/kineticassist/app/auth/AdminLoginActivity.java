package com.kineticassist.app.auth;

import android.os.Bundle;
import android.widget.Button;

import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.AuthRepository;
import com.kineticassist.app.models.LoginResponse;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

public class AdminLoginActivity extends BaseActivity {

    private final AuthRepository repository = new AuthRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);
        setupHeader("Admin Login", "Administration portal");

        TextInputEditText emailInput = findViewById(R.id.adminEmailInput);
        TextInputEditText passwordInput = findViewById(R.id.adminPasswordInput);
        Button loginButton = findViewById(R.id.adminLoginButton);
        findViewById(R.id.adminForgotPassword).setOnClickListener(v ->
                promptForgotPassword(emailInput.getText() == null ? null : emailInput.getText().toString().trim()));

        loginButton.setOnClickListener(v -> {
            String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
            String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();
            if (email.isEmpty() || password.isEmpty()) {
                showMessage(getString(R.string.required_fields));
                return;
            }
            if (!UiUtils.isEmailValid(email)) {
                showMessage(getString(R.string.invalid_email));
                return;
            }

            loginButton.setEnabled(false);
            showLoading("Signing in…");
            repository.adminLogin(email, password, new ApiCallback<>() {
                @Override
                public void onSuccess(LoginResponse data) {
                    hideLoading();
                    loginButton.setEnabled(true);
                    if (data == null || data.token == null) {
                        showMessage(getString(R.string.something_went_wrong));
                        return;
                    }
                    tokenManager.saveSession(data);
                    RoleHome.start(AdminLoginActivity.this);
                }

                @Override
                public void onError(String message, int statusCode) {
                    loginButton.setEnabled(true);
                    handleApiError(message, statusCode);
                }
            });
        });
    }
}
