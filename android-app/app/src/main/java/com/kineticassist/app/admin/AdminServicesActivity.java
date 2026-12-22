package com.kineticassist.app.admin;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.AdminServiceAdapter;
import com.kineticassist.app.api.AdminRepository;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.models.ServiceCategoryBody;
import com.kineticassist.app.models.ServiceCategoryDto;
import com.kineticassist.app.util.RoleHome;

import java.util.List;

public class AdminServicesActivity extends BaseActivity {

    private final AdminRepository repository = new AdminRepository();
    private AdminServiceAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("ADMIN")) {
            return;
        }
        setContentView(R.layout.activity_admin_services);
        setupHeader(getString(R.string.service_management), "Service categories and pricing");

        RecyclerView list = findViewById(R.id.adminServicesList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminServiceAdapter(new AdminServiceAdapter.Listener() {
            @Override
            public void onEdit(ServiceCategoryDto service) {
                showServiceDialog(service);
            }

            @Override
            public void onDelete(ServiceCategoryDto service) {
                confirmDelete(service);
            }
        });
        list.setAdapter(adapter);
        findViewById(R.id.adminServicesAdd).setOnClickListener(v -> showServiceDialog(null));
        RoleHome.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_admin_services);
        loadServices();
    }

    private void loadServices() {
        showLoading("Loading services…");
        repository.services(new ApiCallback<>() {
            @Override
            public void onSuccess(List<ServiceCategoryDto> data) {
                hideLoading();
                adapter.submit(data);
                int active = 0;
                if (data != null) {
                    for (ServiceCategoryDto service : data) {
                        if (service.active) {
                            active++;
                        }
                    }
                }
                ((TextView) findViewById(R.id.adminServicesTotal)).setText(String.valueOf(data == null ? 0 : data.size()));
                ((TextView) findViewById(R.id.adminServicesActive)).setText(String.valueOf(active));
                findViewById(R.id.adminServicesEmpty).setVisibility(
                        data == null || data.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void showServiceDialog(@Nullable ServiceCategoryDto existing) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding / 2, padding, 0);

        TextInputLayout nameLayout = inputLayout("Service name");
        TextInputEditText name = input(nameLayout);
        TextInputLayout descriptionLayout = inputLayout("Description");
        TextInputEditText description = input(descriptionLayout);
        TextInputLayout priceLayout = inputLayout("Base price (Rs.)");
        TextInputEditText price = input(priceLayout);
        price.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        TextInputLayout etaLayout = inputLayout("ETA minutes");
        TextInputEditText eta = input(etaLayout);
        eta.setInputType(InputType.TYPE_CLASS_NUMBER);

        container.addView(nameLayout);
        container.addView(descriptionLayout);
        container.addView(priceLayout);
        container.addView(etaLayout);

        if (existing != null) {
            name.setText(existing.name);
            description.setText(existing.description);
            price.setText(String.valueOf(existing.basePrice));
            eta.setText(String.valueOf(existing.etaMinutes == null ? 15 : existing.etaMinutes));
        } else {
            eta.setText("15");
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Add service" : "Edit service")
                .setView(container)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String serviceName = text(name);
                    if (serviceName.isEmpty()) {
                        showMessage("Service name is required.");
                        return;
                    }
                    double basePrice;
                    int etaMinutes;
                    try {
                        basePrice = Double.parseDouble(text(price));
                        etaMinutes = Integer.parseInt(text(eta));
                    } catch (NumberFormatException ex) {
                        showMessage("Enter a valid price and ETA.");
                        return;
                    }
                    if (basePrice < 0 || etaMinutes < 5 || etaMinutes > 240) {
                        showMessage("Price must be >= 0 and ETA between 5 and 240 minutes.");
                        return;
                    }
                    String icon = existing == null ? serviceName.toLowerCase().split(" ")[0] : existing.iconKey;
                    ServiceCategoryBody body = new ServiceCategoryBody(serviceName, text(description),
                            basePrice, etaMinutes, icon, existing == null ? true : existing.active);
                    save(existing, body);
                })
                .show();
    }

    private void save(@Nullable ServiceCategoryDto existing, ServiceCategoryBody body) {
        showLoading("Saving service…");
        ApiCallback<ServiceCategoryDto> callback = new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceCategoryDto data) {
                hideLoading();
                showMessage("Service saved.");
                loadServices();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        };
        if (existing == null) {
            repository.createService(body, callback);
        } else {
            repository.updateService(existing.id, body, callback);
        }
    }

    private void confirmDelete(ServiceCategoryDto service) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Deactivate service?")
                .setMessage(service.name + " will be marked inactive. Existing requests keep their history.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton("Deactivate", (dialog, which) -> {
                    showLoading("Deactivating…");
                    repository.deleteService(service.id, new ApiCallback<>() {
                        @Override
                        public void onSuccess(Void data) {
                            hideLoading();
                            showMessage("Service deactivated.");
                            loadServices();
                        }

                        @Override
                        public void onError(String message, int statusCode) {
                            handleApiError(message, statusCode);
                        }
                    });
                })
                .show();
    }

    private TextInputLayout inputLayout(String hint) {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setHint(hint);
        layout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_FILLED);
        return layout;
    }

    private TextInputEditText input(TextInputLayout container) {
        TextInputEditText editText = new TextInputEditText(this);
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        container.addView(editText);
        return editText;
    }

    private String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
