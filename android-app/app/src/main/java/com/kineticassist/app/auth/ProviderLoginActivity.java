package com.kineticassist.app.auth;

import android.content.Intent;
import android.net.Uri;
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
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Provider registration")
                        .setMessage("Provider accounts are created by the dispatch administrator.\n\nEmail: admin.dispatch@roadside-assist.pk")
                        .setNegativeButton("Close", null)
                        .setPositiveButton("Email", (dialog, which) -> {
                            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:admin.dispatch@roadside-assist.pk"));
                            email.putExtra(Intent.EXTRA_SUBJECT, "Kinetic Assist provider registration");
                            startActivity(email);
                        })
                        .show());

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
}
