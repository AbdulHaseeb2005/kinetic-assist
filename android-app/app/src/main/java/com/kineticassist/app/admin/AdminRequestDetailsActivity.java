package com.kineticassist.app.admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.AdminRepository;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.models.ProviderProfileDto;
import com.kineticassist.app.models.ProviderServiceDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.DateUtils;
import com.kineticassist.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class AdminRequestDetailsActivity extends BaseActivity {

    private final AdminRepository repository = new AdminRepository();
    private long requestId;
    private ServiceRequestDto request;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("ADMIN")) {
            return;
        }
        setContentView(R.layout.activity_admin_request_details);
        setupHeader("Request Details", "Administrative controls");
        requestId = getIntent().getLongExtra("requestId", -1);
        if (requestId <= 0) {
            finish();
            return;
        }
        findViewById(R.id.adminAssignProvider).setOnClickListener(v -> chooseProvider());
        findViewById(R.id.adminCompleteRequest).setOnClickListener(v -> updateStatus("COMPLETED"));
        findViewById(R.id.adminCancelRequest).setOnClickListener(v -> updateStatus("CANCELLED"));
        findViewById(R.id.adminMarkPaid).setOnClickListener(v -> markPaid());
        findViewById(R.id.adminRequestOpenMap).setOnClickListener(v -> openMap());
        loadRequest();
    }

    private void loadRequest() {
        showLoading("Loading request…");
        repository.request(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                request = data;
                bind(data);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void bind(ServiceRequestDto data) {
        DateUtils.applyStatusStyle(findViewById(R.id.adminRequestStatus), data.status);
        ((TextView) findViewById(R.id.adminRequestId)).setText("REQ-#" + data.id);
        ((TextView) findViewById(R.id.adminRequestCustomer)).setText(
                data.customer == null ? "Unknown" : data.customer.fullName);
        ((TextView) findViewById(R.id.adminRequestCustomerPhone)).setText(
                data.customer == null || data.customer.phone == null ? "" : data.customer.phone);
        ((TextView) findViewById(R.id.adminRequestProvider)).setText(
                data.provider == null ? "Unassigned provider" : data.provider.fullName);

        ((TextView) findViewById(R.id.adminRequestService)).setText(data.serviceName());
        ((TextView) findViewById(R.id.adminRequestVehicle)).setText(
                data.vehicle == null ? "" : data.vehicle.displayName() + " • " + data.vehicle.plateNumber);
        ((TextView) findViewById(R.id.adminRequestProblem)).setText(UiUtils.problemLabel(data.problemType));
        ((TextView) findViewById(R.id.adminRequestDescription)).setText(data.description);
        ((TextView) findViewById(R.id.adminRequestAddress)).setText(
                data.address == null ? "No address shared" : data.address);
        ((TextView) findViewById(R.id.adminRequestCoords)).setText(
                data.latitude == null || data.longitude == null ? "GPS not shared"
                        : String.format(java.util.Locale.US, "%.5f, %.5f", data.latitude, data.longitude));

        if (data.payment != null) {
            ((TextView) findViewById(R.id.adminPaymentAmount)).setText(UiUtils.money(data.payment.amount));
            ((TextView) findViewById(R.id.adminPaymentMethod)).setText(
                    UiUtils.paymentLabel(data.payment.method) + " • " + data.payment.demoNotice);
            DateUtils.applyStatusStyle(findViewById(R.id.adminPaymentStatus), data.payment.status);
            boolean canMarkPaid = "PENDING".equals(data.payment.status) && "COMPLETED".equals(data.status);
            findViewById(R.id.adminMarkPaid).setVisibility(canMarkPaid ? View.VISIBLE : View.GONE);
        } else {
            ((TextView) findViewById(R.id.adminPaymentAmount)).setText("No payment yet");
            ((TextView) findViewById(R.id.adminPaymentMethod)).setText("");
            DateUtils.applyStatusStyle(findViewById(R.id.adminPaymentStatus), null);
            findViewById(R.id.adminMarkPaid).setVisibility(View.GONE);
        }

        findViewById(R.id.adminAssignProvider).setVisibility(
                "PENDING".equals(data.status) && data.provider == null ? View.VISIBLE : View.GONE);
        findViewById(R.id.adminCancelRequest).setVisibility(
                data.canCancel() ? View.VISIBLE : View.GONE);
        findViewById(R.id.adminCompleteRequest).setVisibility(
                "ON_THE_WAY".equals(data.status) || "ARRIVED".equals(data.status) ? View.VISIBLE : View.GONE);
    }

    private void chooseProvider() {
        showLoading("Loading providers…");
        repository.providerProfiles(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ProviderProfileDto> data) {
                hideLoading();
                if (request == null || request.serviceCategory == null) {
                    return;
                }
                List<ProviderProfileDto> eligible = new ArrayList<>();
                for (ProviderProfileDto profile : data) {
                    for (ProviderServiceDto service : profile.services) {
                        if (service.categoryId == request.serviceCategory.id && service.active) {
                            eligible.add(profile);
                            break;
                        }
                    }
                }
                if (eligible.isEmpty()) {
                    showMessage("No active provider offers this service category.");
                    return;
                }
                String[] names = new String[eligible.size()];
                for (int i = 0; i < eligible.size(); i++) {
                    ProviderProfileDto profile = eligible.get(i);
                    names[i] = profile.fullName + (profile.online ? " • Online" : " • Offline");
                }
                new MaterialAlertDialogBuilder(AdminRequestDetailsActivity.this)
                        .setTitle("Assign provider")
                        .setItems(names, (dialog, which) -> assign(eligible.get(which).userId))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void assign(long providerId) {
        showLoading("Assigning provider…");
        repository.assign(requestId, providerId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Provider assigned.");
                loadRequest();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void updateStatus(String status) {
        showLoading("Updating status…");
        repository.updateRequestStatus(requestId, status, "Changed by admin", new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Status updated.");
                loadRequest();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void markPaid() {
        if (request == null || request.payment == null) {
            return;
        }
        showLoading("Updating payment…");
        repository.updatePaymentStatus(request.payment.id, "PAID", new ApiCallback<>() {
            @Override
            public void onSuccess(PaymentDto data) {
                hideLoading();
                showMessage("Payment marked PAID.");
                loadRequest();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void openMap() {
        if (request == null || request.latitude == null || request.longitude == null) {
            showMessage("No GPS location was shared.");
            return;
        }
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                "geo:" + request.latitude + "," + request.longitude
                        + "?q=" + request.latitude + "," + request.longitude + "(Request)")));
    }
}
