package com.kineticassist.app.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.AuthRepository;
import com.kineticassist.app.models.LoginResponse;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

public class LoginActivity extends BaseActivity {

    private final AuthRepository repository = new AuthRepository();
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private Button loginButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        emailInput = findViewById(R.id.loginEmailInput);
        passwordInput = findViewById(R.id.loginPasswordInput);
        loginButton = findViewById(R.id.loginButton);

        loginButton.setOnClickListener(v -> attemptLogin());

        findViewById(R.id.loginRegisterLink).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.loginResendLink).setOnClickListener(v -> resendVerification());
        findViewById(R.id.loginForgotPassword).setOnClickListener(v ->
                promptForgotPassword(emailInput.getText() == null ? null : emailInput.getText().toString().trim()));
        findViewById(R.id.loginProviderButton).setOnClickListener(v ->
                startActivity(new Intent(this, ProviderLoginActivity.class)));
        findViewById(R.id.loginAdminButton).setOnClickListener(v ->
                startActivity(new Intent(this, AdminLoginActivity.class)));
    }

    private void resendVerification() {
        String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
        if (email.isEmpty() || !UiUtils.isEmailValid(email)) {
            showMessage("Enter your account email first, then tap Resend.");
            return;
        }
        showLoading("Sending verification email…");
        repository.resendVerification(email, new ApiCallback<>() {
            @Override
            public void onSuccess(Void data) {
                hideLoading();
                showMessage("If this account is unverified, a new link has been sent. Check your inbox and spam.");
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void attemptLogin() {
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
        if (password.length() < 8) {
            showMessage(getString(R.string.password_too_short));
            return;
        }

        loginButton.setEnabled(false);
        showLoading("Signing in…");
        repository.login(email, password, new ApiCallback<>() {
            @Override
            public void onSuccess(LoginResponse data) {
                hideLoading();
                loginButton.setEnabled(true);
                if (data == null || data.token == null || data.token.isEmpty()) {
                    showMessage(getString(R.string.something_went_wrong));
                    return;
                }
                tokenManager.saveSession(data);
                RoleHome.start(LoginActivity.this);
            }

            @Override
            public void onError(String message, int statusCode) {
                loginButton.setEnabled(true);
                handleApiError(message, statusCode);
            }
        });
    }
}
