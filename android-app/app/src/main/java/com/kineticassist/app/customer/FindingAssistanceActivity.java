package com.kineticassist.app.customer;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.UiUtils;

public class FindingAssistanceActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long requestId;
    private boolean navigated;
    private boolean polling;

    private final Runnable poller = new Runnable() {
        @Override
        public void run() {
            if (!polling) {
                return;
            }
            loadRequest(false);
            handler.postDelayed(this, 4000);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_finding_assistance);
        setupHeader("Finding Assistance", "Live dispatch search");
        requestId = getIntent().getLongExtra("requestId", -1);
        if (requestId <= 0) {
            finish();
            return;
        }

        findViewById(R.id.findingCancel).setOnClickListener(v -> cancelRequest());
        loadRequest(true);
    }

    private void loadRequest(boolean initial) {
        if (initial) {
            showLoading("Searching for providers…");
        }
        repository.request(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                TextView service = findViewById(R.id.findingService);
                service.setText(data.serviceName());
                ((TextView) findViewById(R.id.findingVehicle)).setText(
                        data.vehicle == null ? "" : data.vehicle.displayName() + " • " + data.vehicle.plateNumber);
                ((TextView) findViewById(R.id.findingLocation)).setText(
                        data.address == null ? "Location shared" : data.address);
                ((TextView) findViewById(R.id.findingPrice)).setText("Estimated " + UiUtils.money(data.estimatedPrice));

                if (!"PENDING".equals(data.status)) {
                    openTracking(data.id);
                }
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void cancelRequest() {
        showLoading("Cancelling request…");
        repository.cancelRequest(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Request cancelled.");
                finish();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void openTracking(long id) {
        if (navigated) {
            return;
        }
        navigated = true;
        Intent intent = new Intent(this, TrackRequestActivity.class);
        intent.putExtra("requestId", id);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        polling = true;
        handler.postDelayed(poller, 4000);
    }

    @Override
    protected void onStop() {
        super.onStop();
        polling = false;
        handler.removeCallbacksAndMessages(null);
    }
}
