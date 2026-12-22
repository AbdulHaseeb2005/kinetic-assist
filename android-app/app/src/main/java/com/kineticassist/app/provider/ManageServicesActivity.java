package com.kineticassist.app.provider;

import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.ProviderServiceAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.ProviderRepository;
import com.kineticassist.app.models.ProviderServiceDto;
import com.kineticassist.app.util.RoleHome;

import java.util.List;
import java.util.Locale;

public class ManageServicesActivity extends BaseActivity {

    private final ProviderRepository repository = new ProviderRepository();
    private ProviderServiceAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("PROVIDER")) {
            return;
        }
        setContentView(R.layout.activity_manage_services);
        setupHeader(getString(R.string.manage_services), "Choose what you can be dispatched for");

        RecyclerView list = findViewById(R.id.manageServicesList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProviderServiceAdapter(new ProviderServiceAdapter.Listener() {
            @Override
            public void onToggle(ProviderServiceDto service, boolean active) {
                update(service, active, service.customPrice);
            }

            @Override
            public void onEditPrice(ProviderServiceDto service) {
                showPriceDialog(service);
            }
        });
        list.setAdapter(adapter);
        RoleHome.setupProviderNav(this, findViewById(R.id.bottomNav), R.id.nav_provider_profile);
        loadServices();
    }

    private void loadServices() {
        showLoading("Loading your services…");
        repository.services(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ProviderServiceDto> data) {
                hideLoading();
                adapter.submit(data);
                int active = 0;
                if (data != null) {
                    for (ProviderServiceDto service : data) {
                        if (service.active) {
                            active++;
                        }
                    }
                }
                ((TextView) findViewById(R.id.manageServicesTotal)).setText(String.valueOf(data == null ? 0 : data.size()));
                ((TextView) findViewById(R.id.manageServicesActive)).setText(String.valueOf(active));
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void update(ProviderServiceDto service, boolean active, Double price) {
        showLoading("Updating service…");
        repository.updateService(service.categoryId, active, price, new ApiCallback<>() {
            @Override
            public void onSuccess(ProviderServiceDto data) {
                hideLoading();
                showMessage(active ? "Service enabled." : "Service disabled.");
                loadServices();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
                loadServices();
            }
        });
    }

    private void showPriceDialog(ProviderServiceDto service) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("Custom price (blank = base " + service.basePrice + ")");
        if (service.customPrice != null) {
            input.setText(String.valueOf(service.customPrice));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Custom price • " + service.name)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton("Use base", (dialog, which) -> update(service, service.active, null))
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String value = input.getText() == null ? "" : input.getText().toString().trim();
                    Double price = null;
                    if (!value.isEmpty()) {
                        try {
                            price = Double.parseDouble(value);
                            if (price < 0) {
                                showMessage("Price cannot be negative.");
                                return;
                            }
                            price = Math.round(price * 100.0) / 100.0;
                        } catch (NumberFormatException ex) {
                            showMessage("Enter a valid number.");
                            return;
                        }
                    }
                    update(service, service.active, price);
                })
                .show();
    }
}
