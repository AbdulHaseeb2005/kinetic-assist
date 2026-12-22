package com.kineticassist.app.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.ServiceAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.ServiceCategoryDto;
import com.kineticassist.app.models.VehicleDto;

import java.util.List;

public class SelectServiceActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private ServiceAdapter adapter;
    private ServiceCategoryDto selectedService;
    private VehicleDto selectedVehicle;
    private Button continueButton;
    private long preselectedServiceId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_select_service);
        setupHeader("Select Service", "Step 1 of 4 • Choose assistance");
        preselectedServiceId = getIntent().getLongExtra("serviceId", -1);

        RecyclerView list = findViewById(R.id.selectServiceList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ServiceAdapter(service -> {
            selectedService = service;
            adapter.setSelectedId(service.id);
            continueButton.setText("Continue with " + service.name);
            updateContinueState();
        });
        list.setAdapter(adapter);

        continueButton = findViewById(R.id.selectServiceContinue);
        continueButton.setOnClickListener(v -> continueToDetails());
        continueButton.setEnabled(false);

        findViewById(R.id.selectVehicleChange).setOnClickListener(v ->
                startActivity(new Intent(this, VehiclesActivity.class)));

        loadServices();
        loadDefaultVehicle();
    }

    private void loadServices() {
        showLoading("Loading services…");
        repository.services(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ServiceCategoryDto> data) {
                hideLoading();
                adapter.submit(data);
                if (data != null && preselectedServiceId > 0) {
                    for (ServiceCategoryDto service : data) {
                        if (service.id == preselectedServiceId) {
                            selectedService = service;
                            adapter.setSelectedId(service.id);
                            continueButton.setText("Continue with " + service.name);
                        }
                    }
                }
                updateContinueState();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void loadDefaultVehicle() {
        long vehicleId = getIntent().getLongExtra("vehicleId", -1);
        repository.vehicles(new ApiCallback<>() {
            @Override
            public void onSuccess(List<VehicleDto> data) {
                if (data == null || data.isEmpty()) {
                    selectedVehicle = null;
                    bindVehicle(null);
                    showMessage("Add a vehicle first to request assistance.");
                    return;
                }
                VehicleDto chosen = null;
                for (VehicleDto vehicle : data) {
                    if (vehicle.id == vehicleId) {
                        chosen = vehicle;
                    }
                }
                if (chosen == null) {
                    chosen = data.get(0);
                    for (VehicleDto vehicle : data) {
                        if (vehicle.isDefault) {
                            chosen = vehicle;
                        }
                    }
                }
                selectedVehicle = chosen;
                bindVehicle(chosen);
                updateContinueState();
            }

            @Override
            public void onError(String message, int statusCode) {
                // left for the continued action
            }
        });
    }

    private void bindVehicle(VehicleDto vehicle) {
        TextView name = findViewById(R.id.selectVehicleName);
        TextView plate = findViewById(R.id.selectVehiclePlate);
        if (vehicle == null) {
            name.setText("No vehicle selected");
            plate.setText("Tap Change to add a vehicle");
        } else {
            name.setText(vehicle.displayName());
            plate.setText("Reg: " + vehicle.plateNumber);
        }
    }

    private void updateContinueState() {
        continueButton.setEnabled(selectedService != null && selectedVehicle != null);
    }

    private void continueToDetails() {
        if (selectedService == null || selectedVehicle == null) {
            return;
        }
        Intent intent = new Intent(this, RequestDetailsActivity.class);
        intent.putExtra("serviceId", selectedService.id);
        intent.putExtra("serviceName", selectedService.name);
        intent.putExtra("servicePrice", selectedService.basePrice);
        intent.putExtra("vehicleId", selectedVehicle.id);
        intent.putExtra("vehicleName", selectedVehicle.displayName());
        intent.putExtra("vehiclePlate", selectedVehicle.plateNumber);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tokenManager.isLoggedIn() && selectedVehicle == null) {
            loadDefaultVehicle();
        }
    }
}
