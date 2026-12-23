package com.kineticassist.app.provider;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.RequestAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.ProviderRepository;
import com.kineticassist.app.models.ProviderServiceDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.RoleHome;

import java.util.ArrayList;
import java.util.List;

public class IncomingRequestsActivity extends BaseActivity {

    private final ProviderRepository repository = new ProviderRepository();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<ServiceRequestDto> all = new ArrayList<>();
    private RequestAdapter adapter;
    private ChipGroup filters;
    private long filterCategoryId = -1;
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

        filters = findViewById(R.id.incomingFilterGroup);

        RoleHome.setupProviderNav(this, findViewById(R.id.bottomNav), R.id.nav_provider_requests);
        loadRequests(true);
    }

    private void loadFilterChips() {
        repository.services(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ProviderServiceDto> data) {
                filters.setOnCheckedChangeListener(null);
                filters.removeAllViews();
                Chip allChip = createChip("All", -1);
                filters.addView(allChip);
                Chip selectedChip = allChip;
                boolean found = filterCategoryId == -1;
                if (data != null) {
                    for (ProviderServiceDto service : data) {
                        Chip chip = createChip(service.name, service.categoryId);
                        filters.addView(chip);
                        if (service.categoryId == filterCategoryId) {
                            selectedChip = chip;
                            found = true;
                        }
                    }
                }
                if (!found) {
                    filterCategoryId = -1;
                    selectedChip = allChip;
                }
                selectedChip.setChecked(true);
                filters.setOnCheckedChangeListener((group, checkedId) -> {
                    View checked = group.findViewById(checkedId);
                    filterCategoryId = checked == null || checked.getTag() == null
                            ? -1 : (Long) checked.getTag();
                    applyFilter();
                });
                applyFilter();
            }

            @Override
            public void onError(String message, int statusCode) {
                // Keep the existing chips if services cannot be loaded.
            }
        });
    }

    private Chip createChip(String label, long categoryId) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCheckable(true);
        chip.setClickable(true);
        chip.setTag(categoryId);
        chip.setId(View.generateViewId());
        return chip;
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
            boolean matches = filterCategoryId == -1
                    || (request.serviceCategory != null && request.serviceCategory.id == filterCategoryId);
            if (matches) {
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
    protected void onResume() {
        super.onResume();
        if (tokenManager.isLoggedIn()) {
            loadFilterChips();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        polling = true;
        handler.postDelayed(poller, 10000);
    }

    @Override
    protected void onStop() {
        super.onStop();
        polling = false;
        handler.removeCallbacksAndMessages(null);
    }
}
