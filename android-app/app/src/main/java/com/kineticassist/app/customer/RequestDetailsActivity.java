package com.kineticassist.app.customer;

import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.util.ImageUtils;
import com.kineticassist.app.util.RequestDraft;
import com.kineticassist.app.util.UiUtils;

public class RequestDetailsActivity extends BaseActivity {

    private final ActivityResultLauncher<String> photoPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPhotoPicked);

    private TextInputEditText descriptionInput;
    private ChipGroup problemGroup;
    private ChipGroup paymentGroup;
    private ImageView photoPreview;
    private String problemType = "ENGINE_PROBLEM";
    private String imageBase64;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_request_details);
        setupHeader("Request Details", "Step 2 of 4 • Incident briefing");

        long serviceId = getIntent().getLongExtra("serviceId", -1);
        String serviceName = getIntent().getStringExtra("serviceName");
        double servicePrice = getIntent().getDoubleExtra("servicePrice", 0);
        long vehicleId = getIntent().getLongExtra("vehicleId", -1);
        String vehicleName = getIntent().getStringExtra("vehicleName");
        String vehiclePlate = getIntent().getStringExtra("vehiclePlate");

        ((TextView) findViewById(R.id.detailsServiceName)).setText(serviceName == null ? "Service" : serviceName);
        ((TextView) findViewById(R.id.detailsVehicleName)).setText(vehicleName + " • " + vehiclePlate);
        ((TextView) findViewById(R.id.detailsCategoryValue)).setText(serviceName);
        ((TextView) findViewById(R.id.detailsPriceValue)).setText(UiUtils.money(servicePrice));

        descriptionInput = findViewById(R.id.detailsDescription);
        problemGroup = findViewById(R.id.detailsProblemGroup);
        paymentGroup = findViewById(R.id.detailsPaymentGroup);
        photoPreview = findViewById(R.id.detailsPhotoPreview);

        problemGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipTyre) {
                problemType = "FLAT_TIRE";
            } else if (checkedId == R.id.chipBattery) {
                problemType = "BATTERY_DEAD";
            } else if (checkedId == R.id.chipOverheat) {
                problemType = "OVERHEATING";
            } else if (checkedId == R.id.chipAccident) {
                problemType = "ACCIDENT";
            } else if (checkedId == R.id.chipOther) {
                problemType = "OTHER";
            } else {
                problemType = "ENGINE_PROBLEM";
            }
        });

        findViewById(R.id.detailsAddPhoto).setOnClickListener(v -> photoPicker.launch("image/*"));
        findViewById(R.id.detailsChangeService).setOnClickListener(v -> {
            startActivity(new Intent(this, SelectServiceActivity.class));
            finish();
        });

        Button continueButton = findViewById(R.id.detailsContinue);
        continueButton.setOnClickListener(v -> {
            String description = descriptionInput.getText() == null
                    ? "" : descriptionInput.getText().toString().trim();
            if (description.isEmpty()) {
                showMessage("Please describe the problem.");
                return;
            }
            if (description.length() > 1000) {
                showMessage("Description must be 1000 characters or less.");
                return;
            }
            RequestDraft draft = RequestDraft.get();
            draft.serviceId = serviceId;
            draft.serviceName = serviceName;
            draft.servicePrice = servicePrice;
            draft.vehicleId = vehicleId;
            draft.vehicleName = vehicleName;
            draft.vehiclePlate = vehiclePlate;
            draft.problemType = problemType;
            draft.description = description;
            draft.paymentMethod = paymentGroup.getCheckedChipId() == R.id.chipOnline ? "ONLINE_DEMO" : "CASH";
            draft.imageBase64 = imageBase64;
            startActivity(new Intent(this, ConfirmLocationActivity.class));
        });
    }

    private void onPhotoPicked(Uri uri) {
        if (uri == null) {
            return;
        }
        showLoading("Preparing photo…");
        new Thread(() -> {
            try {
                String base64 = ImageUtils.uriToBase64(this, uri);
                runOnUiThread(() -> {
                    hideLoading();
                    imageBase64 = base64;
                    byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                    photoPreview.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                    photoPreview.setVisibility(android.view.View.VISIBLE);
                });
            } catch (Exception ex) {
                runOnUiThread(() -> {
                    hideLoading();
                    showMessage("Could not attach that photo: " + ex.getMessage());
                });
            }
        }).start();
    }
}
