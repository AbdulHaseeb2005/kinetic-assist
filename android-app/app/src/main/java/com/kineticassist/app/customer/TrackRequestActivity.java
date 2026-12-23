package com.kineticassist.app.customer;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.DateUtils;
import com.kineticassist.app.util.UiUtils;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.HashSet;
import java.util.Set;

public class TrackRequestActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long requestId;
    private boolean polling;
    private boolean markerAdded;
    private ServiceRequestDto latest;

    private final Runnable poller = new Runnable() {
        @Override
        public void run() {
            if (!polling) {
                return;
            }
            loadRequest(false);
            handler.postDelayed(this, 5000);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_track_request);
        setupHeader("Track Request", "Live status updates");
        requestId = getIntent().getLongExtra("requestId", -1);
        if (requestId <= 0) {
            finish();
            return;
        }

        findViewById(R.id.trackCancel).setOnClickListener(v -> cancelRequest());
        loadRequest(true);
    }

    private void loadRequest(boolean initial) {
        if (initial) {
            showLoading("Loading live status…");
        }
        repository.request(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                latest = data;
                bind(data);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void bind(ServiceRequestDto request) {
        TextView headline = findViewById(R.id.trackHeadline);
        headline.setText(headlineFor(request));
        DateUtils.applyStatusStyle(findViewById(R.id.trackStatus), request.status);
        ((TextView) findViewById(R.id.trackAddress)).setText(
                request.address == null ? "Location shared with provider" : request.address);

        buildTimeline(request);
        bindProvider(request);
        bindPayment(request);
        bindReview(request);
        bindMap(request);

        Button cancel = findViewById(R.id.trackCancel);
        cancel.setVisibility(request.canCancel() ? View.VISIBLE : View.GONE);
        cancel.setEnabled(request.canCancel());
    }

    private String headlineFor(ServiceRequestDto request) {
        return switch (request.status) {
            case "PENDING" -> "Searching for a provider…";
            case "ACCEPTED" -> "Provider accepted your request";
            case "ON_THE_WAY" -> "Help is on the way";
            case "ARRIVED" -> "Provider has arrived";
            case "COMPLETED" -> "Service completed";
            case "CANCELLED" -> "Request cancelled";
            case "REJECTED" -> "Request declined";
            default -> "Tracking request";
        };
    }

    private void buildTimeline(ServiceRequestDto request) {
        LinearLayout timeline = findViewById(R.id.trackTimeline);
        timeline.removeAllViews();
        String[] steps = {"Submitted", "Accepted", "On Way", "Arrived", "Done"};
        String[] statuses = {"PENDING", "ACCEPTED", "ON_THE_WAY", "ARRIVED", "COMPLETED"};

        Set<String> reached = new HashSet<>();
        if (request.statusHistory != null) {
            for (var history : request.statusHistory) {
                reached.add(history.status);
            }
        }
        reached.add(request.status == null ? "" : request.status);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < steps.length; i++) {
            boolean done = reached.contains(statuses[i]);
            boolean current = statuses[i].equals(request.status);
            TextView step = new TextView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            step.setLayoutParams(params);
            step.setGravity(Gravity.CENTER);
            step.setText((done ? "● " : "○ ") + steps[i]);
            step.setTextSize(10f);
            step.setTextColor(current ? ContextCompat.getColor(this, R.color.secondary)
                    : done ? ContextCompat.getColor(this, R.color.success)
                    : ContextCompat.getColor(this, R.color.muted));
            row.addView(step);
        }
        timeline.addView(row);
    }

    private void bindProvider(ServiceRequestDto request) {
        View card = findViewById(R.id.trackProviderCard);
        if (request.provider == null) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.trackProviderName)).setText(request.provider.fullName);
        Double rating = request.provider.rating;
        ((TextView) findViewById(R.id.trackProviderRating)).setText(
                rating == null ? "Verified provider" : "★ " + String.format(java.util.Locale.US, "%.1f", rating)
                        + " • " + (request.provider.totalJobs == null ? 0 : request.provider.totalJobs) + " rescues");
        ((TextView) findViewById(R.id.trackProviderVehicle)).setText(
                request.serviceName() + " • " + request.vehicle.displayName());

        Button call = findViewById(R.id.trackCall);
        Button message = findViewById(R.id.trackMessage);
        String phone = request.provider.phone;
        if (phone == null || phone.isBlank()) {
            call.setEnabled(false);
            message.setEnabled(false);
            return;
        }
        call.setEnabled(true);
        message.setEnabled(true);
        call.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.replace(" ", "")))));
        message.setOnClickListener(v -> {
            Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone.replace(" ", "")));
            sms.putExtra("sms_body", "Hello, I'm the customer for request #" + request.id + ".");
            startActivity(sms);
        });
    }

    private void bindPayment(ServiceRequestDto request) {
        View card = findViewById(R.id.trackPaymentCard);
        if (request.payment == null) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        PaymentDto payment = request.payment;
        ((TextView) findViewById(R.id.trackPaymentAmount)).setText(UiUtils.money(payment.amount));
        DateUtils.applyStatusStyle(findViewById(R.id.trackPaymentStatus), payment.status);
        ((TextView) findViewById(R.id.trackPaymentNotice)).setText(
                UiUtils.paymentLabel(payment.method) + " • " + (payment.demoNotice == null ? "" : payment.demoNotice));

        Button pay = findViewById(R.id.trackPayDemo);
        boolean canPay = "PENDING".equals(payment.status)
                && "ONLINE_DEMO".equals(payment.method)
                && "COMPLETED".equals(request.status);
        pay.setVisibility(canPay ? View.VISIBLE : View.GONE);
        pay.setOnClickListener(v -> payDemo());
    }

    private void bindReview(ServiceRequestDto request) {
        Button review = findViewById(R.id.trackReview);
        TextView summary = findViewById(R.id.trackReviewSummary);
        boolean completed = "COMPLETED".equals(request.status);
        if (!completed) {
            review.setVisibility(View.GONE);
            summary.setVisibility(View.GONE);
            return;
        }
        if (request.review == null) {
            review.setVisibility(View.VISIBLE);
            review.setOnClickListener(v -> {
                Intent intent = new Intent(this, RateReviewActivity.class);
                intent.putExtra("requestId", request.id);
                startActivity(intent);
            });
            summary.setVisibility(View.GONE);
        } else {
            review.setVisibility(View.GONE);
            summary.setVisibility(View.VISIBLE);
            summary.setText("Your rating: ★ " + request.review.rating
                    + (request.review.comment == null || request.review.comment.isBlank()
                    ? "" : " • " + request.review.comment));
        }
    }

    private void bindMap(ServiceRequestDto request) {
        MapView map = findViewById(R.id.trackMap);
        if (request.latitude == null || request.longitude == null) {
            map.setVisibility(View.GONE);
            return;
        }
        map.setVisibility(View.VISIBLE);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        GeoPoint point = new GeoPoint(request.latitude, request.longitude);
        map.getController().setZoom(15.0);
        map.getController().setCenter(point);
        if (!markerAdded) {
            Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_location);
            if (icon != null) {
                icon.setTint(Color.parseColor("#2F6FED"));
            }
            Marker marker = new Marker(map);
            marker.setPosition(point);
            marker.setIcon(icon);
            marker.setTitle("Breakdown location");
            map.getOverlays().add(marker);
            markerAdded = true;
        }
        map.invalidate();
    }

    private void payDemo() {
        showLoading("Processing demo payment…");
        repository.payDemo(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(PaymentDto data) {
                hideLoading();
                showMessage("Demo payment marked as PAID.");
                loadRequest(false);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void cancelRequest() {
        showLoading("Cancelling request…");
        repository.cancelRequest(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                hideLoading();
                loadRequest(false);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        polling = true;
        handler.postDelayed(poller, 5000);
    }

    @Override
    protected void onStop() {
        super.onStop();
        polling = false;
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        MapView map = findViewById(R.id.trackMap);
        if (map != null) {
            map.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        MapView map = findViewById(R.id.trackMap);
        if (map != null) {
            map.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        MapView map = findViewById(R.id.trackMap);
        if (map != null) {
            map.onDetach();
        }
        super.onDestroy();
    }
}
