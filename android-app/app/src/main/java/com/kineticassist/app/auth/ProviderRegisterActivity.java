package com.kineticassist.app.auth;

import android.os.Bundle;
import android.widget.Button;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.AuthRepository;
import com.kineticassist.app.models.UserDto;
import com.kineticassist.app.util.UiUtils;

public class ProviderRegisterActivity extends BaseActivity {

    private final AuthRepository repository = new AuthRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_provider_register);
        setupHeader("Provider Registration", "Create your captain account");

        TextInputEditText nameInput = findViewById(R.id.providerRegNameInput);
        TextInputEditText emailInput = findViewById(R.id.providerRegEmailInput);
        TextInputEditText phoneInput = findViewById(R.id.providerRegPhoneInput);
        TextInputEditText skillsInput = findViewById(R.id.providerRegSkillsInput);
        TextInputEditText bioInput = findViewById(R.id.providerRegBioInput);
        TextInputEditText passwordInput = findViewById(R.id.providerRegPasswordInput);
        TextInputEditText confirmInput = findViewById(R.id.providerRegConfirmInput);
        Button registerButton = findViewById(R.id.providerRegButton);

        findViewById(R.id.providerRegLoginLink).setOnClickListener(v -> finish());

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
            showLoading("Creating your provider account…");
            repository.registerProvider(name, email, phone, password, text(skillsInput), text(bioInput),
                    new ApiCallback<>() {
                        @Override
                        public void onSuccess(UserDto data) {
                            hideLoading();
                            registerButton.setEnabled(true);
                            new MaterialAlertDialogBuilder(ProviderRegisterActivity.this)
                                    .setTitle("Account created")
                                    .setMessage("We sent a verification link to " + email
                                            + ". Open Gmail and click the link to verify your email.\n\n"
                                            + "An administrator will then verify and activate your provider account.")
                                    .setPositiveButton("OK", (dialog, which) -> finish())
                                    .setCancelable(false)
                                    .show();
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
