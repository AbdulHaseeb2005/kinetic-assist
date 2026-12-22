package com.kineticassist.app.provider;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.util.UiUtils;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class CustomerLocationActivity extends BaseActivity {

    private double latitude;
    private double longitude;
    private String customerPhone;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("PROVIDER")) {
            return;
        }
        setContentView(R.layout.activity_customer_location);
        setupHeader(getString(R.string.customer_location), "Live breakdown pin");

        latitude = getIntent().getDoubleExtra("latitude", 0);
        longitude = getIntent().getDoubleExtra("longitude", 0);
        String address = getIntent().getStringExtra("address");
        String name = getIntent().getStringExtra("customerName");
        customerPhone = getIntent().getStringExtra("customerPhone");

        ((TextView) findViewById(R.id.customerLocationName)).setText(name == null ? "Customer" : name);
        ((TextView) findViewById(R.id.customerLocationAddress)).setText(
                address == null ? "Address not provided" : address);
        ((TextView) findViewById(R.id.customerLocationCoords)).setText(
                String.format(java.util.Locale.US, "%.5f, %.5f", latitude, longitude));

        MapView map = findViewById(R.id.customerLocationMap);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        GeoPoint point = new GeoPoint(latitude, longitude);
        map.getController().setZoom(16.0);
        map.getController().setCenter(point);
        Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_location);
        if (icon != null) {
            icon.setTint(Color.parseColor("#E5484D"));
        }
        Marker marker = new Marker(map);
        marker.setPosition(point);
        marker.setIcon(icon);
        marker.setTitle("Breakdown point");
        map.getOverlays().add(marker);
        map.invalidate();

        findViewById(R.id.customerLocationOpen).setOnClickListener(v -> openExternalMap());
        findViewById(R.id.customerLocationCall).setOnClickListener(v -> {
            if (customerPhone == null || customerPhone.isBlank()) {
                showMessage("No phone number was shared.");
                return;
            }
            startActivity(new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + customerPhone.replace(" ", ""))));
        });
    }

    private void openExternalMap() {
        String geo = "geo:" + latitude + "," + longitude
                + "?q=" + latitude + "," + longitude + "(Breakdown%20location)";
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(geo));
        try {
            startActivity(intent);
        } catch (Exception ex) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.openstreetmap.org/?mlat=" + latitude + "&mlon=" + longitude)));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        MapView map = findViewById(R.id.customerLocationMap);
        if (map != null) {
            map.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        MapView map = findViewById(R.id.customerLocationMap);
        if (map != null) {
            map.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        MapView map = findViewById(R.id.customerLocationMap);
        if (map != null) {
            map.onDetach();
        }
        super.onDestroy();
    }
}
