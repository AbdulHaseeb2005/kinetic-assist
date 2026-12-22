package com.kineticassist.app.customer;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.CreateServiceRequestBody;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.LocationHelper;
import com.kineticassist.app.util.RequestDraft;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

public class ConfirmLocationActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private MapView map;
    private Marker marker;
    private TextInputEditText addressInput;
    private TextInputEditText landmarkInput;
    private Double latitude;
    private Double longitude;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_confirm_location);
        setupHeader("Confirm Location", "Step 3 of 4 • Where help is needed");

        RequestDraft draft = RequestDraft.get();
        addressInput = findViewById(R.id.locationAddressInput);
        landmarkInput = findViewById(R.id.locationLandmarkInput);
        ((TextView) findViewById(R.id.locationVehicle)).setText(draft.vehicleName + " • " + draft.vehiclePlate);

        map = findViewById(R.id.locationMap);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(14.0);
        map.getController().setCenter(new GeoPoint(33.6844, 73.0479));

        Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_location);
        if (icon != null) {
            icon.setTint(Color.parseColor("#E5484D"));
        }
        marker = new Marker(map);
        marker.setIcon(icon);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle("Breakdown spot");

        MapEventsOverlay events = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                setPoint(p.getLatitude(), p.getLongitude(), true);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        map.getOverlays().add(events);
        map.getOverlays().add(marker);

        findViewById(R.id.locationRefresh).setOnClickListener(v -> requestLocation());
        Button confirm = findViewById(R.id.locationConfirm);
        confirm.setOnClickListener(v -> submitRequest());

        requestLocation();
    }

    private void requestLocation() {
        withLocationPermission(() -> LocationHelper.getLocation(this, new LocationHelper.LocationCallback() {
            @Override
            public void onLocation(Location location) {
                setPoint(location.getLatitude(), location.getLongitude(), true);
                ((TextView) findViewById(R.id.locationGpsStatus)).setText("GPS lock established • tap the map to adjust");
            }

            @Override
            public void onUnavailable(String message) {
                ((TextView) findViewById(R.id.locationGpsStatus)).setText("GPS unavailable • tap the map or type an address");
            }
        }));
    }

    private void setPoint(double lat, double lng, boolean geocode) {
        latitude = lat;
        longitude = lng;
        GeoPoint point = new GeoPoint(lat, lng);
        marker.setPosition(point);
        map.getController().animateTo(point);
        map.invalidate();
        if (geocode) {
            LocationHelper.reverseGeocode(lat, lng, address -> addressInput.setText(address));
        }
    }

    private void submitRequest() {
        String address = addressInput.getText() == null ? "" : addressInput.getText().toString().trim();
        if (address.isEmpty() && latitude == null) {
            showMessage("Please set your location on the map or type an address.");
            return;
        }
        RequestDraft draft = RequestDraft.get();
        draft.address = address.isEmpty() ? null : address;
        draft.landmark = landmarkInput.getText() == null ? null : landmarkInput.getText().toString().trim();
        draft.latitude = latitude;
        draft.longitude = longitude;

        CreateServiceRequestBody body = new CreateServiceRequestBody(
                draft.vehicleId, draft.serviceId, draft.problemType, draft.paymentMethod,
                draft.description, draft.landmark, draft.address, draft.latitude, draft.longitude,
                draft.imageBase64);

        showLoading("Submitting your request…");
        repository.createRequest(body, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                if (data == null) {
                    showMessage(getString(R.string.something_went_wrong));
                    return;
                }
                RequestDraft.reset();
                Intent intent = new Intent(ConfirmLocationActivity.this, FindingAssistanceActivity.class);
                intent.putExtra("requestId", data.id);
                startActivity(intent);
                finish();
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
        if (map != null) {
            map.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (map != null) {
            map.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        if (map != null) {
            map.onDetach();
        }
        super.onDestroy();
    }
}
