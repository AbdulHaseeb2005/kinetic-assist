package com.kineticassist.app.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.VehicleAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.VehicleDto;
import com.kineticassist.app.models.VehicleRequest;
import com.kineticassist.app.util.RoleHome;

import java.util.List;

public class VehiclesActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private VehicleAdapter adapter;
    private boolean selectMode;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_vehicles);
        selectMode = getIntent().getBooleanExtra("selectMode", false);
        setupHeader(selectMode ? "Select Vehicle" : getString(R.string.my_vehicles),
                selectMode ? "Tap a vehicle to use it for this request" : "Linked to QuickAssist Coverage");

        RecyclerView list = findViewById(R.id.vehiclesList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new VehicleAdapter(new VehicleAdapter.Listener() {
            @Override
            public void onEdit(VehicleDto vehicle) {
                openForm(vehicle);
            }

            @Override
            public void onDelete(VehicleDto vehicle) {
                confirmDelete(vehicle);
            }

            @Override
            public void onMakeDefault(VehicleDto vehicle) {
                makeDefault(vehicle);
            }

            @Override
            public void onSelect(VehicleDto vehicle) {
                Intent result = new Intent();
                result.putExtra("vehicleId", vehicle.id);
                setResult(RESULT_OK, result);
                finish();
            }
        });
        adapter.setSelectMode(selectMode);
        list.setAdapter(adapter);

        findViewById(R.id.vehiclesAddButton).setOnClickListener(v -> openForm(null));
        RoleHome.setupCustomerNav(this, findViewById(R.id.bottomNav), R.id.nav_customer_vehicles);
        loadVehicles();
    }

    private void loadVehicles() {
        showLoading("Loading your vehicles…");
        repository.vehicles(new ApiCallback<>() {
            @Override
            public void onSuccess(List<VehicleDto> data) {
                hideLoading();
                adapter.submit(data);
                findViewById(R.id.vehiclesEmpty).setVisibility(data == null || data.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
                findViewById(R.id.vehiclesEmpty).setVisibility(View.VISIBLE);
            }
        });
    }

    private void openForm(@Nullable VehicleDto vehicle) {
        Intent intent = new Intent(this, VehicleFormActivity.class);
        if (vehicle != null) {
            intent.putExtra("vehicleId", vehicle.id);
            intent.putExtra("make", vehicle.make);
            intent.putExtra("model", vehicle.model);
            intent.putExtra("year", vehicle.year);
            intent.putExtra("plate", vehicle.plateNumber);
            intent.putExtra("color", vehicle.color);
            intent.putExtra("isDefault", vehicle.isDefault);
        }
        startActivity(intent);
    }

    private void confirmDelete(VehicleDto vehicle) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete vehicle?")
                .setMessage(vehicle.displayName() + " (" + vehicle.plateNumber + ") will be removed.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteVehicle(vehicle.id))
                .show();
    }

    private void deleteVehicle(long id) {
        showLoading("Deleting…");
        repository.deleteVehicle(id, new ApiCallback<>() {
            @Override
            public void onSuccess(Void data) {
                hideLoading();
                loadVehicles();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void makeDefault(VehicleDto vehicle) {
        VehicleRequest body = new VehicleRequest(vehicle.make, vehicle.model, vehicle.year,
                vehicle.plateNumber, vehicle.color, true);
        showLoading("Updating…");
        repository.updateVehicle(vehicle.id, body, new ApiCallback<>() {
            @Override
            public void onSuccess(VehicleDto data) {
                hideLoading();
                loadVehicles();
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
            loadVehicles();
        }
    }
}
