package com.kineticassist.app.provider;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.RequestAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.ProviderRepository;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.RoleHome;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IncomingRequestsActivity extends BaseActivity {

    private final ProviderRepository repository = new ProviderRepository();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<ServiceRequestDto> all = new ArrayList<>();
    private RequestAdapter adapter;
    private String filter = "";
    private boolean polling;

    private final Runnable poller = new Runnable() {
        @Override
        public void run() {
            if (!polling) {
                return;
            }
            loadRequests(false);
            handler.postDelayed(this, 10000);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("PROVIDER")) {
            return;
        }
        setContentView(R.layout.activity_incoming_requests);
        setupHeader(getString(R.string.incoming_requests), "Live request queue");

        RecyclerView list = findViewById(R.id.incomingList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RequestAdapter(new RequestAdapter.Listener() {
            @Override
            public void onClick(ServiceRequestDto request) {
                openDetails(request.id);
            }

            @Override
            public void onAccept(ServiceRequestDto request) {
                accept(request.id);
            }

            @Override
            public void onReject(ServiceRequestDto request) {
                reject(request.id);
            }
        }, true, false, "provider");
        list.setAdapter(adapter);

        ChipGroup filters = findViewById(R.id.incomingFilterGroup);
        filters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipIncomingMechanic) {
                filter = "mechanic";
            } else if (checkedId == R.id.chipIncomingBattery) {
                filter = "battery";
            } else if (checkedId == R.id.chipIncomingTowing) {
                filter = "towing";
            } else {
                filter = "";
            }
            applyFilter();
        });

        RoleHome.setupProviderNav(this, findViewById(R.id.bottomNav), R.id.nav_provider_requests);
        loadRequests(true);
    }

    private void loadRequests(boolean initial) {
        if (initial) {
            showLoading("Loading incoming requests…");
        }
        repository.availableRequests(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ServiceRequestDto> data) {
                hideLoading();
                all.clear();
                if (data != null) {
                    all.addAll(data);
                }
                applyFilter();
            }

            @Override
            public void onError(String message, int statusCode) {
                if (initial) {
                    handleApiError(message, statusCode);
                }
            }
        });
    }

    private void applyFilter() {
        List<ServiceRequestDto> filtered = new ArrayList<>();
        for (ServiceRequestDto request : all) {
            String name = request.serviceCategory == null ? "" : request.serviceCategory.name.toLowerCase(Locale.US);
            if (filter.isEmpty() || name.contains(filter)) {
                filtered.add(request);
            }
        }
        adapter.submit(filtered);
        findViewById(R.id.incomingEmpty).setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void accept(long id) {
        showLoading("Accepting request…");
        repository.accept(id, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Request accepted. Open it to update your status.");
                loadRequests(false);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void reject(long id) {
        showLoading("Declining request…");
        repository.reject(id, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Request declined.");
                loadRequests(false);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void openDetails(long id) {
        Intent intent = new Intent(this, ProviderRequestDetailsActivity.class);
        intent.putExtra("requestId", id);
        startActivity(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        polling = true;
        handler.post(poller);
    }

    @Override
    protected void onStop() {
        super.onStop();
        polling = false;
        handler.removeCallbacksAndMessages(null);
    }
}
