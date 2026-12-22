package com.kineticassist.app.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.AdminUserAdapter;
import com.kineticassist.app.api.AdminRepository;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.models.AdminUserDto;
import com.kineticassist.app.util.RoleHome;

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
        adapter = new AdminUserAdapter(user -> confirmToggle(user));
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

        RoleHome.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_admin_users);
        loadUsers();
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
