package com.kineticassist.app.customer;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.ServiceAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.CustomerDashboardDto;
import com.kineticassist.app.models.ServiceCategoryDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.models.VehicleDto;
import com.kineticassist.app.util.DateUtils;
import com.kineticassist.app.util.LocationHelper;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

import java.util.List;

public class CustomerHomeActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private ServiceAdapter serviceAdapter;
    private List<VehicleDto> vehicles;
    private ServiceRequestDto currentRequest;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_customer_home);
        setupHeader("Customer Home", "QuickAssist Dispatch");

        TextView greeting = findViewById(R.id.homeGreeting);
        greeting.setText(greetingText(tokenManager.getName()));

        RecyclerView servicesList = findViewById(R.id.homeServicesList);
        servicesList.setLayoutManager(new LinearLayoutManager(this));
        serviceAdapter = new ServiceAdapter(service -> openSelectService(service, null));
        servicesList.setAdapter(serviceAdapter);

        RoleHome.setupCustomerNav(this, findViewById(R.id.bottomNav), R.id.nav_customer_home);

        findViewById(R.id.homeVehicleChip).setOnClickListener(v -> startActivity(new Intent(this, VehiclesActivity.class)));
        findViewById(R.id.homeRequestHelp).setOnClickListener(v -> openSelectService(null, null));
        findViewById(R.id.homeViewAllServices).setOnClickListener(v -> openSelectService(null, null));

        updateLocationLabel();
        loadDashboard();
        loadVehicles();
        loadServices();
    }

    private String greetingText(String name) {
        int hour = java.time.LocalTime.now().getHour();
        String part = hour < 12 ? "Good Morning" : hour < 17 ? "Good Afternoon" : "Good Evening";
        return part + ", " + (name == null || name.isBlank() ? "Driver" : name.split(" ")[0]) + "!";
    }

    private void updateLocationLabel() {
        TextView locationView = findViewById(R.id.homeLocation);
        withLocationPermission(() -> LocationHelper.getLocation(this, new LocationHelper.LocationCallback() {
            @Override
            public void onLocation(Location location) {
                LocationHelper.reverseGeocode(location.getLatitude(), location.getLongitude(), address ->
                        locationView.setText(address + " • Live GPS"));
            }

            @Override
            public void onUnavailable(String message) {
                locationView.setText("Location not shared • tap to allow");
            }
        }));
    }

    private void loadDashboard() {
        showLoading("Loading your dashboard…");
        repository.dashboard(new ApiCallback<>() {
            @Override
            public void onSuccess(CustomerDashboardDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                ((TextView) findViewById(R.id.homeStatRequests)).setText(String.valueOf(data.totalRequests));
                ((TextView) findViewById(R.id.homeStatCompleted)).setText(String.valueOf(data.completedRequests));
                currentRequest = data.activeRequest;
                if (currentRequest == null && data.recentRequests != null && !data.recentRequests.isEmpty()) {
                    currentRequest = data.recentRequests.get(0);
                }
                bindRecentRequest(currentRequest);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void bindRecentRequest(ServiceRequestDto request) {
        View card = findViewById(R.id.homeRecentCard);
        if (request == null) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.homeRecentService)).setText(request.serviceName());
        DateUtils.applyStatusStyle(findViewById(R.id.homeRecentStatus), request.status);
        TextView provider = findViewById(R.id.homeRecentProvider);
        provider.setText(request.provider == null
                ? "Searching for a provider • " + DateUtils.timeAgo(request.createdAt)
                : request.provider.fullName + " • " + UiUtils.problemLabel(request.problemType));
        ((Button) findViewById(R.id.homeRecentButton)).setOnClickListener(v -> openTrack(request.id));
    }

    private void loadVehicles() {
        repository.vehicles(new ApiCallback<>() {
            @Override
            public void onSuccess(List<VehicleDto> data) {
                vehicles = data;
                Button chip = findViewById(R.id.homeVehicleChip);
                if (data == null || data.isEmpty()) {
                    chip.setText("Add vehicle");
                    return;
                }
                VehicleDto selected = data.get(0);
                for (VehicleDto vehicle : data) {
                    if (vehicle.isDefault) {
                        selected = vehicle;
                    }
                }
                chip.setText(selected.displayName() + " • " + selected.plateNumber);
                chip.setOnClickListener(v -> startActivity(new Intent(CustomerHomeActivity.this, VehiclesActivity.class)));
            }

            @Override
            public void onError(String message, int statusCode) {
                // Vehicle loading is secondary; keep the dashboard usable.
            }
        });
    }

    private void loadServices() {
        repository.services(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ServiceCategoryDto> data) {
                serviceAdapter.submit(data);
                findViewById(R.id.homeEmpty).setVisibility(data == null || data.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                findViewById(R.id.homeEmpty).setVisibility(View.VISIBLE);
            }
        });
    }

    private void openSelectService(ServiceCategoryDto service, VehicleDto vehicle) {
        Intent intent = new Intent(this, SelectServiceActivity.class);
        if (service != null) {
            intent.putExtra("serviceId", service.id);
        }
        if (vehicle != null) {
            intent.putExtra("vehicleId", vehicle.id);
        }
        startActivity(intent);
    }

    private void openTrack(long requestId) {
        Intent intent = new Intent(this, TrackRequestActivity.class);
        intent.putExtra("requestId", requestId);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tokenManager.isLoggedIn()) {
            loadDashboard();
        }
    }
}
