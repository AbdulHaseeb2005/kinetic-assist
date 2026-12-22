package com.kineticassist.app.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.RequestAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.RoleHome;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RequestHistoryActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private final List<ServiceRequestDto> all = new ArrayList<>();
    private RequestAdapter adapter;
    private String selectedFilter = "ALL";
    private String query = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_request_history);
        setupHeader(getString(R.string.request_history), "Every roadside dispatch in one place");

        RecyclerView list = findViewById(R.id.historyList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RequestAdapter(request -> {
            Intent intent = new Intent(this, TrackRequestActivity.class);
            intent.putExtra("requestId", request.id);
            startActivity(intent);
        }, false, false, "provider");
        list.setAdapter(adapter);

        ChipGroup filters = findViewById(R.id.historyFilterGroup);
        filters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipHistoryPending) {
                selectedFilter = "PENDING";
            } else if (checkedId == R.id.chipHistoryCompleted) {
                selectedFilter = "COMPLETED";
            } else if (checkedId == R.id.chipHistoryCancelled) {
                selectedFilter = "CANCELLED";
            } else {
                selectedFilter = "ALL";
            }
            applyFilters();
        });

        EditText search = findViewById(R.id.historySearch);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s == null ? "" : s.toString().trim().toLowerCase(Locale.US);
                applyFilters();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });

        findViewById(R.id.historyNewRequest).setOnClickListener(v ->
                startActivity(new Intent(this, SelectServiceActivity.class)));
        RoleHome.setupCustomerNav(this, findViewById(R.id.bottomNav), R.id.nav_customer_history);
        loadHistory();
    }

    private void loadHistory() {
        showLoading("Loading request history…");
        repository.requests(null, new ApiCallback<>() {
            @Override
            public void onSuccess(List<ServiceRequestDto> data) {
                hideLoading();
                all.clear();
                if (data != null) {
                    all.addAll(data);
                }
                applyFilters();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
                findViewById(R.id.historyEmpty).setVisibility(View.VISIBLE);
            }
        });
    }

    private void applyFilters() {
        List<ServiceRequestDto> filtered = new ArrayList<>();
        for (ServiceRequestDto request : all) {
            boolean statusMatch = "ALL".equals(selectedFilter) || selectedFilter.equals(request.status);
            if (!statusMatch) {
                continue;
            }
            if (!query.isEmpty()) {
                String haystack = (request.serviceName() + " "
                        + (request.vehicle == null ? "" : request.vehicle.displayName() + " " + request.vehicle.plateNumber)
                        + " #" + request.id + " " + (request.address == null ? "" : request.address)).toLowerCase(Locale.US);
                if (!haystack.contains(query)) {
                    continue;
                }
            }
            filtered.add(request);
        }
        adapter.submit(filtered);
        findViewById(R.id.historyEmpty).setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tokenManager.isLoggedIn()) {
            loadHistory();
        }
    }
}
