package com.kineticassist.app.customer;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.VehicleDto;
import com.kineticassist.app.models.VehicleRequest;

public class VehicleFormActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private long vehicleId = -1;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_vehicle_form);
        vehicleId = getIntent().getLongExtra("vehicleId", -1);
        boolean editing = vehicleId > 0;
        setupHeader(editing ? getString(R.string.edit_vehicle) : getString(R.string.add_vehicle),
                editing ? "Update your vehicle details" : "Add a vehicle to your account");

        ((TextView) findViewById(R.id.vehicleFormTitle)).setText(editing ? "Edit Vehicle" : "Add Vehicle");
        TextInputEditText makeInput = findViewById(R.id.vehicleMakeInput);
        TextInputEditText modelInput = findViewById(R.id.vehicleModelInput);
        TextInputEditText yearInput = findViewById(R.id.vehicleYearInput);
        TextInputEditText plateInput = findViewById(R.id.vehiclePlateInput);
        TextInputEditText colorInput = findViewById(R.id.vehicleColorInput);
        MaterialSwitch defaultSwitch = findViewById(R.id.vehicleDefaultSwitch);
        Button saveButton = findViewById(R.id.vehicleSaveButton);

        if (editing) {
            makeInput.setText(getIntent().getStringExtra("make"));
            modelInput.setText(getIntent().getStringExtra("model"));
            int year = getIntent().getIntExtra("year", 0);
            if (year > 0) {
                yearInput.setText(String.valueOf(year));
            }
            plateInput.setText(getIntent().getStringExtra("plate"));
            colorInput.setText(getIntent().getStringExtra("color"));
            defaultSwitch.setChecked(getIntent().getBooleanExtra("isDefault", false));
        } else {
            defaultSwitch.setChecked(false);
        }
        defaultSwitch.setEnabled(!editing);

        saveButton.setOnClickListener(v -> {
            String make = text(makeInput);
            String model = text(modelInput);
            String plate = text(plateInput);
            if (make.isEmpty() || model.isEmpty() || plate.isEmpty()) {
                showMessage(getString(R.string.required_fields));
                return;
            }
            Integer year = null;
            if (!text(yearInput).isEmpty()) {
                try {
                    year = Integer.parseInt(text(yearInput));
                    if (year < 1950 || year > 2100) {
                        showMessage("Enter a valid year between 1950 and 2100.");
                        return;
                    }
                } catch (NumberFormatException ex) {
                    showMessage("Year must be a number.");
                    return;
                }
            }
            VehicleRequest body = new VehicleRequest(make, model, year, plate.toUpperCase(),
                    text(colorInput), editing ? null : defaultSwitch.isChecked());

            saveButton.setEnabled(false);
            showLoading("Saving vehicle…");
            ApiCallback<VehicleDto> callback = new ApiCallback<>() {
                @Override
                public void onSuccess(VehicleDto data) {
                    hideLoading();
                    saveButton.setEnabled(true);
                    showMessage("Vehicle saved.");
                    finish();
                }

                @Override
                public void onError(String message, int statusCode) {
                    saveButton.setEnabled(true);
                    handleApiError(message, statusCode);
                }
            };
            if (editing) {
                repository.updateVehicle(vehicleId, body, callback);
            } else {
                repository.addVehicle(body, callback);
            }
        });
    }

    private String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
