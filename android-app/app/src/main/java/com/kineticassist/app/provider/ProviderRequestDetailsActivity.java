package com.kineticassist.app.provider;

import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.ProviderRepository;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.DateUtils;
import com.kineticassist.app.util.UiUtils;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class ProviderRequestDetailsActivity extends BaseActivity {

    private final ProviderRepository repository = new ProviderRepository();
    private long requestId;
    private ServiceRequestDto request;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("PROVIDER")) {
            return;
        }
        setContentView(R.layout.activity_provider_request_details);
        setupHeader(getString(R.string.request_details), "Review before accepting");
        requestId = getIntent().getLongExtra("requestId", -1);
        if (requestId <= 0) {
            finish();
            return;
        }

        findViewById(R.id.requestCustomerCall).setOnClickListener(v -> callCustomer());
        findViewById(R.id.requestViewLocation).setOnClickListener(v -> openCustomerLocation());
        findViewById(R.id.requestAcceptAction).setOnClickListener(v -> accept());
        findViewById(R.id.requestRejectAction).setOnClickListener(v -> reject());
        findViewById(R.id.requestOnWayAction).setOnClickListener(v -> updateStatus("ON_THE_WAY"));
        findViewById(R.id.requestArrivedAction).setOnClickListener(v -> updateStatus("ARRIVED"));
        findViewById(R.id.requestCompleteAction).setOnClickListener(v -> updateStatus("COMPLETED"));
        findViewById(R.id.requestConfirmCash).setOnClickListener(v -> confirmCash());
        loadRequest(true);
    }

    private void loadRequest(boolean initial) {
        if (initial) {
            showLoading("Loading request…");
        }
        repository.request(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                request = data;
                bind(data);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void bind(ServiceRequestDto data) {
        DateUtils.applyStatusStyle(findViewById(R.id.requestDetailStatus), data.status);
        ((TextView) findViewById(R.id.requestDetailId)).setText("REQ-#" + data.id);
        ((TextView) findViewById(R.id.requestCustomerName)).setText(
                data.customer == null ? "Customer" : data.customer.fullName);
        ((TextView) findViewById(R.id.requestCustomerPhone)).setText(
                data.customer == null || data.customer.phone == null ? "" : data.customer.phone);
        findViewById(R.id.requestCustomerCall).setEnabled(
                data.customer != null && data.customer.phone != null && !data.customer.phone.isBlank());

        if (data.vehicle != null) {
            ((TextView) findViewById(R.id.requestVehicleInfo)).setText(
                    data.vehicle.displayName() + (data.vehicle.year == null ? "" : " • " + data.vehicle.year)
                            + (data.vehicle.color == null ? "" : " • " + data.vehicle.color));
            ((TextView) findViewById(R.id.requestVehiclePlate)).setText(data.vehicle.plateNumber);
        }
        ((TextView) findViewById(R.id.requestServiceCategory)).setText(data.serviceName());
        ((TextView) findViewById(R.id.requestProblem)).setText(UiUtils.problemLabel(data.problemType));
        ((TextView) findViewById(R.id.requestDescription)).setText(data.description);
        ((TextView) findViewById(R.id.requestAddress)).setText(
                data.address == null ? "Location not shared" : data.address);
        ((TextView) findViewById(R.id.requestPaymentMethod)).setText(UiUtils.paymentLabel(data.paymentMethod));
        ((TextView) findViewById(R.id.requestEstimatedPrice)).setText(
                UiUtils.money(data.finalPrice != null ? data.finalPrice : data.estimatedPrice));

        bindPhoto(data);
        bindMap(data);
        bindActions(data);
    }

    private void bindPhoto(ServiceRequestDto data) {
        View image = findViewById(R.id.requestIssueImage);
        if (data.imageBase64 == null || data.imageBase64.isBlank()) {
            image.setVisibility(View.GONE);
            return;
        }
        try {
            byte[] bytes = Base64.decode(data.imageBase64, Base64.DEFAULT);
            ((android.widget.ImageView) image).setImageBitmap(
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
            image.setVisibility(View.VISIBLE);
        } catch (Exception ex) {
            image.setVisibility(View.GONE);
        }
    }

    private void bindMap(ServiceRequestDto data) {
        MapView map = findViewById(R.id.requestMap);
        if (data.latitude == null || data.longitude == null) {
            map.setVisibility(View.GONE);
            findViewById(R.id.requestViewLocation).setEnabled(false);
            return;
        }
        map.setVisibility(View.VISIBLE);
        findViewById(R.id.requestViewLocation).setEnabled(true);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        GeoPoint point = new GeoPoint(data.latitude, data.longitude);
        map.getController().setZoom(15.0);
        map.getController().setCenter(point);
        Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_location);
        if (icon != null) {
            icon.setTint(Color.parseColor("#E5484D"));
        }
        Marker marker = new Marker(map);
        marker.setPosition(point);
        marker.setIcon(icon);
        marker.setTitle("Breakdown location");
        map.getOverlays().add(marker);
        map.invalidate();
    }

    private void bindActions(ServiceRequestDto data) {
        int gone = View.GONE;
        int visible = View.VISIBLE;
        findViewById(R.id.requestAcceptAction).setVisibility(gone);
        findViewById(R.id.requestRejectAction).setVisibility(gone);
        findViewById(R.id.requestOnWayAction).setVisibility(gone);
        findViewById(R.id.requestArrivedAction).setVisibility(gone);
        findViewById(R.id.requestCompleteAction).setVisibility(gone);
        findViewById(R.id.requestConfirmCash).setVisibility(gone);

        boolean assignedToMe = data.provider != null
                && data.provider.id == tokenManager.getUserId();
        switch (data.status) {
            case "PENDING" -> {
                findViewById(R.id.requestAcceptAction).setVisibility(visible);
                findViewById(R.id.requestRejectAction).setVisibility(visible);
            }
            case "ACCEPTED" -> {
                if (assignedToMe) {
                    findViewById(R.id.requestOnWayAction).setVisibility(visible);
                }
            }
            case "ON_THE_WAY" -> {
                if (assignedToMe) {
                    findViewById(R.id.requestArrivedAction).setVisibility(visible);
                }
            }
            case "ARRIVED" -> {
                if (assignedToMe) {
                    findViewById(R.id.requestCompleteAction).setVisibility(visible);
                }
            }
            case "COMPLETED" -> {
                if (assignedToMe && data.payment != null
                        && "PENDING".equals(data.payment.status)
                        && "CASH".equals(data.payment.method)) {
                    findViewById(R.id.requestConfirmCash).setVisibility(visible);
                }
            }
            default -> {
            }
        }
    }

    private void callCustomer() {
        if (request == null || request.customer == null || request.customer.phone == null) {
            return;
        }
        startActivity(new Intent(Intent.ACTION_DIAL,
                Uri.parse("tel:" + request.customer.phone.replace(" ", ""))));
    }

    private void openCustomerLocation() {
        if (request == null || request.latitude == null || request.longitude == null) {
            showMessage("The customer has not shared a location.");
            return;
        }
        Intent intent = new Intent(this, CustomerLocationActivity.class);
        intent.putExtra("latitude", request.latitude);
        intent.putExtra("longitude", request.longitude);
        intent.putExtra("address", request.address);
        intent.putExtra("customerName", request.customer == null ? "Customer" : request.customer.fullName);
        intent.putExtra("customerPhone", request.customer == null ? "" : request.customer.phone);
        startActivity(intent);
    }

    private void accept() {
        showLoading("Accepting…");
        repository.accept(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Request accepted.");
                loadRequest(false);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void reject() {
        showLoading("Rejecting…");
        repository.reject(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Request rejected.");
                finish();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void updateStatus(String status) {
        showLoading("Updating status…");
        repository.updateStatus(requestId, status, null, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Status updated.");
                loadRequest(false);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void confirmCash() {
        showLoading("Recording payment…");
        repository.confirmCash(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(PaymentDto data) {
                hideLoading();
                showMessage("Cash payment marked as received.");
                loadRequest(false);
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
        MapView map = findViewById(R.id.requestMap);
        if (map != null) {
            map.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        MapView map = findViewById(R.id.requestMap);
        if (map != null) {
            map.onPause();
        }
    }
}
