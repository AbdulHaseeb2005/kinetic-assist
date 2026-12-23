package com.kineticassist.app.admin;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.AdminUserAdapter;
import com.kineticassist.app.api.AdminRepository;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.models.AdminUserDto;
import com.kineticassist.app.models.CreateProviderBody;
import com.kineticassist.app.models.ProviderProfileDto;
import com.kineticassist.app.models.ProviderServiceDto;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class AdminUsersActivity extends BaseActivity {

    private final AdminRepository repository = new AdminRepository();
    private AdminUserAdapter adapter;
    private String roleFilter = "CUSTOMER";
    private Boolean activeFilter = null;
    private String query = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("ADMIN")) {
            return;
        }
        setContentView(R.layout.activity_admin_users);
        setupHeader(getString(R.string.user_provider_management), "Directories and account control");

        RecyclerView list = findViewById(R.id.adminUsersList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminUserAdapter(new AdminUserAdapter.Listener() {
            @Override
            public void onToggleStatus(AdminUserDto user) {
                confirmToggle(user);
            }

            @Override
            public void onVerify(AdminUserDto user) {
                confirmVerify(user);
            }

            @Override
            public void onManageServices(AdminUserDto user) {
                showProviderServicesDialog(user);
            }
        });
        list.setAdapter(adapter);

        ChipGroup roles = findViewById(R.id.adminUserRoleGroup);
        roles.setOnCheckedChangeListener((group, checkedId) -> {
            roleFilter = checkedId == R.id.chipAdminProviders ? "PROVIDER" : "CUSTOMER";
            loadUsers();
        });

        ChipGroup statuses = findViewById(R.id.adminUserStatusGroup);
        statuses.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipAdminStatusActive) {
                activeFilter = true;
            } else if (checkedId == R.id.chipAdminStatusSuspended) {
                activeFilter = false;
            } else {
                activeFilter = null;
            }
            loadUsers();
        });

        EditText search = findViewById(R.id.adminUserSearch);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s == null ? "" : s.toString().trim();
                loadUsers();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });

        findViewById(R.id.adminUsersAddProvider).setOnClickListener(v -> showAddProviderDialog());

        RoleHome.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_admin_users);
        loadUsers();
    }

    private void showAddProviderDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding / 2, padding, 0);

        TextInputLayout nameLayout = inputLayout("Full name");
        TextInputEditText name = input(nameLayout);
        TextInputLayout emailLayout = inputLayout("Email");
        TextInputEditText email = input(emailLayout);
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        TextInputLayout phoneLayout = inputLayout("Phone");
        TextInputEditText phone = input(phoneLayout);
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        TextInputLayout passwordLayout = inputLayout("Password (min 8 characters)");
        TextInputEditText password = input(passwordLayout);
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        TextInputLayout skillsLayout = inputLayout("Skills (optional)");
        TextInputEditText skills = input(skillsLayout);
        TextInputLayout bioLayout = inputLayout("Bio (optional)");
        TextInputEditText bio = input(bioLayout);

        container.addView(nameLayout);
        container.addView(emailLayout);
        container.addView(phoneLayout);
        container.addView(passwordLayout);
        container.addView(skillsLayout);
        container.addView(bioLayout);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Add new provider")
                .setView(container)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String fullName = text(name);
                    String emailText = text(email);
                    String phoneText = text(phone);
                    String passwordText = text(password);
                    if (fullName.isEmpty() || emailText.isEmpty() || phoneText.isEmpty() || passwordText.isEmpty()) {
                        showMessage("Name, email, phone and password are required.");
                        return;
                    }
                    if (passwordText.length() < 8) {
                        showMessage("Password must be at least 8 characters.");
                        return;
                    }
                    CreateProviderBody body = new CreateProviderBody(fullName, emailText, phoneText,
                            passwordText, text(skills), text(bio));
                    createProvider(body);
                })
                .show();
    }

    private void createProvider(CreateProviderBody body) {
        showLoading("Creating provider…");
        repository.createProvider(body, new ApiCallback<>() {
            @Override
            public void onSuccess(AdminUserDto data) {
                hideLoading();
                showMessage("Provider created: " + data.fullName);
                ChipGroup roles = findViewById(R.id.adminUserRoleGroup);
                if (roles.getCheckedChipId() != R.id.chipAdminProviders) {
                    roles.check(R.id.chipAdminProviders);
                } else {
                    loadUsers();
                }
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private TextInputLayout inputLayout(String hint) {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setHint(hint);
        layout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_FILLED);
        return layout;
    }

    private TextInputEditText input(TextInputLayout container) {
        TextInputEditText editText = new TextInputEditText(this);
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        container.addView(editText);
        return editText;
    }

    private String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private void loadUsers() {
        showLoading("Loading users…");
        repository.users(roleFilter, activeFilter, query.isEmpty() ? null : query, new ApiCallback<>() {
            @Override
            public void onSuccess(List<AdminUserDto> data) {
                hideLoading();
                adapter.submit(data);
                findViewById(R.id.adminUsersEmpty).setVisibility(
                        data == null || data.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void confirmToggle(AdminUserDto user) {
        boolean activate = !user.active;
        new MaterialAlertDialogBuilder(this)
                .setTitle(activate ? "Reactivate account?" : "Suspend account?")
                .setMessage(user.fullName + " (" + user.email + ") will be "
                        + (activate ? "able to log in again." : "blocked from logging in."))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(activate ? "Reactivate" : "Suspend", (dialog, which) -> setStatus(user, activate))
                .show();
    }

    private void confirmVerify(AdminUserDto user) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Verify & activate provider?")
                .setMessage(user.fullName + " (" + user.email + ") will be marked verified and allowed to log in.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton("Verify & Activate", (dialog, which) -> verify(user))
                .show();
    }

    private void verify(AdminUserDto user) {
        showLoading("Verifying provider…");
        repository.verifyProvider(user.id, new ApiCallback<>() {
            @Override
            public void onSuccess(AdminUserDto data) {
                hideLoading();
                showMessage("Provider verified and activated.");
                loadUsers();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void showProviderServicesDialog(AdminUserDto user) {
        showLoading("Loading provider services…");
        repository.providerProfiles(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ProviderProfileDto> data) {
                hideLoading();
                ProviderProfileDto profile = null;
                if (data != null) {
                    for (ProviderProfileDto item : data) {
                        if (item.userId == user.id) {
                            profile = item;
                        }
                    }
                }
                if (profile == null || profile.services == null || profile.services.isEmpty()) {
                    showMessage("No services found for this provider.");
                    return;
                }
                List<ProviderServiceDto> services = profile.services;
                String[] names = new String[services.size()];
                boolean[] checked = new boolean[services.size()];
                for (int i = 0; i < services.size(); i++) {
                    ProviderServiceDto service = services.get(i);
                    names[i] = service.name + (service.customPrice == null
                            ? "" : " • " + UiUtils.money(service.customPrice));
                    checked[i] = service.active;
                }
                new MaterialAlertDialogBuilder(AdminUsersActivity.this)
                        .setTitle("Services • " + user.fullName)
                        .setMultiChoiceItems(names, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.save,
                                (dialog, which) -> saveProviderServices(user, services, checked))
                        .show();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void saveProviderServices(AdminUserDto user, List<ProviderServiceDto> services, boolean[] checked) {
        List<Integer> changed = new ArrayList<>();
        for (int i = 0; i < services.size(); i++) {
            if (services.get(i).active != checked[i]) {
                changed.add(i);
            }
        }
        if (changed.isEmpty()) {
            showMessage("No changes.");
            return;
        }
        showLoading("Saving provider services…");
        final int[] remaining = {changed.size()};
        final boolean[] failed = {false};
        for (int index : changed) {
            ProviderServiceDto service = services.get(index);
            repository.updateProviderService(user.id, service.categoryId, checked[index], service.customPrice,
                    new ApiCallback<>() {
                        @Override
                        public void onSuccess(ProviderServiceDto data) {
                            finishOne(false);
                        }

                        @Override
                        public void onError(String message, int statusCode) {
                            finishOne(true);
                        }

                        private void finishOne(boolean error) {
                            if (error) {
                                failed[0] = true;
                            }
                            remaining[0]--;
                            if (remaining[0] == 0) {
                                hideLoading();
                                showMessage(failed[0]
                                        ? "Some services could not be updated."
                                        : "Provider services updated.");
                                loadUsers();
                            }
                        }
                    });
        }
    }

    private void setStatus(AdminUserDto user, boolean active) {
        showLoading("Updating account…");
        repository.setUserStatus(user.id, active, new ApiCallback<>() {
            @Override
            public void onSuccess(AdminUserDto data) {
                hideLoading();
                showMessage(active ? "Account reactivated." : "Account suspended.");
                loadUsers();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }
}
