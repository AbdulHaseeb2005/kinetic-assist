package com.kineticassist.app.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.RequestAdapter;
import com.kineticassist.app.api.AdminRepository;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.models.AdminDashboardDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

public class AdminDashboardActivity extends BaseActivity {

    private final AdminRepository repository = new AdminRepository();
    private RequestAdapter requestAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("ADMIN")) {
            return;
        }
        setContentView(R.layout.activity_admin_dashboard);
        setupHeader("Admin Dashboard", "Live roadside overview");

        RecyclerView recent = findViewById(R.id.adminRecentList);
        recent.setLayoutManager(new LinearLayoutManager(this));
        requestAdapter = new RequestAdapter(request -> {
            Intent intent = new Intent(this, AdminRequestDetailsActivity.class);
            intent.putExtra("requestId", request.id);
            startActivity(intent);
        }, false, true, "admin");
        recent.setAdapter(requestAdapter);

        findViewById(R.id.adminViewAllRequests).setOnClickListener(v ->
                startActivity(new Intent(this, AdminRequestsActivity.class)));
        RoleHome.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_admin_dashboard);
        loadDashboard();
    }

    private void loadDashboard() {
        showLoading("Loading dashboard…");
        repository.dashboard(new ApiCallback<>() {
            @Override
            public void onSuccess(AdminDashboardDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                ((TextView) findViewById(R.id.adminStatCustomers)).setText(String.valueOf(data.totalCustomers));
                ((TextView) findViewById(R.id.adminStatProviders)).setText(String.valueOf(data.totalProviders));
                ((TextView) findViewById(R.id.adminStatProvidersActive)).setText(data.activeProviders + " active");
                ((TextView) findViewById(R.id.adminStatRequests)).setText(String.valueOf(data.totalRequests));
                ((TextView) findViewById(R.id.adminStatCompleted)).setText(data.completedRequests + " completed");
                ((TextView) findViewById(R.id.adminStatPending)).setText(String.valueOf(data.pendingRequests));
                ((TextView) findViewById(R.id.adminStatInProgress)).setText(data.inProgressRequests + " in progress");
                ((TextView) findViewById(R.id.adminRevenue)).setText(UiUtils.money(data.paidRevenue) + " paid");

                ((TextView) findViewById(R.id.adminPipelinePending)).setText("Pending\n" + data.pendingRequests);
                ((TextView) findViewById(R.id.adminPipelineProgress)).setText("In progress\n" + data.inProgressRequests);
                ((TextView) findViewById(R.id.adminPipelineCompleted)).setText("Completed\n" + data.completedRequests);
                ((TextView) findViewById(R.id.adminPipelineCancelled)).setText("Cancelled\n" + data.cancelledRequests);

                requestAdapter.submit(data.recentRequests);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tokenManager.isLoggedIn()) {
            loadDashboard();
        }
    }
}
