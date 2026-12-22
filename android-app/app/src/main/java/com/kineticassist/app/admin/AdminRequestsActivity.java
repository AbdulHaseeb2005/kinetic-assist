package com.kineticassist.app.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.RequestAdapter;
import com.kineticassist.app.api.AdminRepository;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.RoleHome;

import java.util.List;

public class AdminRequestsActivity extends BaseActivity {

    private final AdminRepository repository = new AdminRepository();
    private RequestAdapter adapter;
    private String statusFilter = null;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("ADMIN")) {
            return;
        }
        setContentView(R.layout.activity_admin_requests);
        setupHeader(getString(R.string.service_request_management), "All roadside dispatches");

        RecyclerView list = findViewById(R.id.adminRequestsList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RequestAdapter(request -> openDetails(request.id), false, true, "admin");
        list.setAdapter(adapter);

        ChipGroup filters = findViewById(R.id.adminRequestFilterGroup);
        filters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipAdminRequestsPending) {
                statusFilter = "PENDING";
            } else if (checkedId == R.id.chipAdminRequestsAccepted) {
                statusFilter = "ACCEPTED";
            } else if (checkedId == R.id.chipAdminRequestsCompleted) {
                statusFilter = "COMPLETED";
            } else if (checkedId == R.id.chipAdminRequestsCancelled) {
                statusFilter = "CANCELLED";
            } else {
                statusFilter = null;
            }
            loadRequests();
        });

        RoleHome.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_admin_requests);
        loadRequests();
    }

    private void loadRequests() {
        showLoading("Loading requests…");
        repository.requests(statusFilter, new ApiCallback<>() {
            @Override
            public void onSuccess(List<ServiceRequestDto> data) {
                hideLoading();
                adapter.submit(data);
                findViewById(R.id.adminRequestsEmpty).setVisibility(
                        data == null || data.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void openDetails(long id) {
        Intent intent = new Intent(this, AdminRequestDetailsActivity.class);
        intent.putExtra("requestId", id);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tokenManager.isLoggedIn()) {
            loadRequests();
        }
    }
}
