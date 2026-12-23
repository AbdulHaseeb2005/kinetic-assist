package com.kineticassist.app.auth;

import android.content.Intent;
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

public class ProviderLoginActivity extends BaseActivity {

    private final AuthRepository repository = new AuthRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_provider_login);
        setupHeader("Captain Login", "Service provider portal");

        TextInputEditText emailInput = findViewById(R.id.providerEmailInput);
        TextInputEditText passwordInput = findViewById(R.id.providerPasswordInput);
        Button loginButton = findViewById(R.id.providerLoginButton);

        findViewById(R.id.providerContactAdmin).setOnClickListener(v ->
                startActivity(new Intent(this, ProviderRegisterActivity.class)));
        findViewById(R.id.providerResendVerification).setOnClickListener(v -> resendVerification());
        findViewById(R.id.providerForgotPassword).setOnClickListener(v ->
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
            repository.providerLogin(email, password, new ApiCallback<>() {
                @Override
                public void onSuccess(LoginResponse data) {
                    hideLoading();
                    loginButton.setEnabled(true);
                    if (data == null || data.token == null) {
                        showMessage(getString(R.string.something_went_wrong));
                        return;
                    }
                    tokenManager.saveSession(data);
                    RoleHome.start(ProviderLoginActivity.this);
                }

                @Override
                public void onError(String message, int statusCode) {
                    loginButton.setEnabled(true);
                    handleApiError(message, statusCode);
                }
            });
        });
    }

    private void resendVerification() {
        TextInputEditText emailInput = findViewById(R.id.providerEmailInput);
        String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
        if (email.isEmpty() || !UiUtils.isEmailValid(email)) {
            showMessage("Enter your provider email first, then tap Resend.");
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
}
