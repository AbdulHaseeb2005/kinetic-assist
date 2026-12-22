package com.kineticassist.app.provider;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.RequestAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.ProviderRepository;
import com.kineticassist.app.models.ProviderDashboardDto;
import com.kineticassist.app.models.ProviderProfileDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.LocationHelper;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class ProviderDashboardActivity extends BaseActivity {

    private final ProviderRepository repository = new ProviderRepository();
    private RequestAdapter availableAdapter;
    private RequestAdapter recentAdapter;
    private MaterialSwitch onlineSwitch;
    private boolean suppressSwitchCallback;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("PROVIDER")) {
            return;
        }
        setContentView(R.layout.activity_provider_dashboard);
        setupHeader("Captain Dashboard", "Ready to help someone today?");

        ((TextView) findViewById(R.id.providerGreeting)).setText(
                "Good day, " + firstName(tokenManager.getName()) + "!");

        RecyclerView available = findViewById(R.id.providerAvailableList);
        available.setLayoutManager(new LinearLayoutManager(this));
        availableAdapter = new RequestAdapter(new RequestAdapter.Listener() {
            @Override
            public void onClick(ServiceRequestDto request) {
                openDetails(request.id);
            }

            @Override
            public void onAccept(ServiceRequestDto request) {
                accept(request.id);
            }

            @Override
            public void onReject(ServiceRequestDto request) {
                reject(request.id);
            }
        }, true, true, "provider");
        available.setAdapter(availableAdapter);

        RecyclerView recent = findViewById(R.id.providerRecentList);
        recent.setLayoutManager(new LinearLayoutManager(this));
        recentAdapter = new RequestAdapter(request -> openDetails(request.id), false, false, "provider");
        recent.setAdapter(recentAdapter);

        onlineSwitch = findViewById(R.id.providerOnlineSwitch);
        onlineSwitch.setOnCheckedChangeListener((buttonView, checked) -> {
            if (!suppressSwitchCallback) {
                updateAvailability(checked);
            }
        });

        findViewById(R.id.providerViewAllRequests).setOnClickListener(v ->
                startActivity(new Intent(this, IncomingRequestsActivity.class)));
        RoleHome.setupProviderNav(this, findViewById(R.id.bottomNav), R.id.nav_provider_dashboard);
        loadDashboard();
        loadProfile();
    }

    private String firstName(String name) {
        if (name == null || name.isBlank()) {
            return "Captain";
        }
        return name.split(" ")[0];
    }

    private void loadDashboard() {
        showLoading("Loading dashboard…");
        repository.dashboard(new ApiCallback<>() {
            @Override
            public void onSuccess(ProviderDashboardDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                suppressSwitchCallback = true;
                onlineSwitch.setChecked(data.online);
                suppressSwitchCallback = false;
                ((TextView) findViewById(R.id.providerOnlineLabel)).setText(data.online ? "Online & available" : "Offline");

                ((TextView) findViewById(R.id.providerStatNew)).setText(String.valueOf(data.newRequests));
                ((TextView) findViewById(R.id.providerStatCompleted)).setText(String.valueOf(data.completedRequests));
                ((TextView) findViewById(R.id.providerStatEarnings)).setText(UiUtils.money(data.earnings));

                availableAdapter.submit(data.availableRequests);
                recentAdapter.submit(data.recentRequests);
                findViewById(R.id.providerAvailableEmpty).setVisibility(
                        data.availableRequests == null || data.availableRequests.isEmpty() ? View.VISIBLE : View.GONE);
                findViewById(R.id.providerRecentEmpty).setVisibility(
                        data.recentRequests == null || data.recentRequests.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void loadProfile() {
        repository.profile(new ApiCallback<>() {
            @Override
            public void onSuccess(ProviderProfileDto data) {
                bindMap(data);
            }

            @Override
            public void onError(String message, int statusCode) {
                // Secondary information only.
            }
        });
    }

    private void bindMap(ProviderProfileDto profile) {
        MapView map = findViewById(R.id.providerMap);
        if (profile == null || profile.latitude == null || profile.longitude == null) {
            map.setVisibility(View.GONE);
            return;
        }
        map.setVisibility(View.VISIBLE);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        GeoPoint point = new GeoPoint(profile.latitude, profile.longitude);
        map.getController().setZoom(14.0);
        map.getController().setCenter(point);
        Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_car);
        if (icon != null) {
            icon.setTint(Color.parseColor("#2F6FED"));
        }
        Marker marker = new Marker(map);
        marker.setPosition(point);
        marker.setIcon(icon);
        marker.setTitle("Your live dispatch location");
        map.getOverlays().add(marker);
        map.invalidate();
    }

    private void updateAvailability(boolean online) {
        if (online) {
            withLocationPermission(() -> LocationHelper.getLocation(this, new LocationHelper.LocationCallback() {
                @Override
                public void onLocation(Location location) {
                    sendAvailability(true, location.getLatitude(), location.getLongitude());
                }

                @Override
                public void onUnavailable(String message) {
                    showMessage("Going online without GPS. Enable location for faster dispatch.");
                    sendAvailability(true, null, null);
                }
            }));
        } else {
            sendAvailability(false, null, null);
        }
    }

    private void sendAvailability(boolean online, Double lat, Double lng) {
        showLoading(online ? "Going online…" : "Going offline…");
        repository.setAvailability(online, lat, lng, new ApiCallback<>() {
            @Override
            public void onSuccess(ProviderProfileDto data) {
                hideLoading();
                ((TextView) findViewById(R.id.providerOnlineLabel)).setText(online ? "Online & available" : "Offline");
                showMessage(online ? "You are online." : "You are offline.");
                loadDashboard();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void accept(long requestId) {
        showLoading("Accepting request…");
        repository.accept(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Request accepted.");
                loadDashboard();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void reject(long requestId) {
        showLoading("Declining request…");
        repository.reject(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                showMessage("Request declined.");
                loadDashboard();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void openDetails(long requestId) {
        Intent intent = new Intent(this, ProviderRequestDetailsActivity.class);
        intent.putExtra("requestId", requestId);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tokenManager.isLoggedIn()) {
            loadDashboard();
            loadProfile();
        }
    }

}
