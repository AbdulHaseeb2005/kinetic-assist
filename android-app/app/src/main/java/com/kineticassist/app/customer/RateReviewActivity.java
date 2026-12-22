package com.kineticassist.app.customer;

import android.os.Bundle;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.CustomerRepository;
import com.kineticassist.app.models.ReviewDto;
import com.kineticassist.app.models.ReviewRequestBody;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class RateReviewActivity extends BaseActivity {

    private final CustomerRepository repository = new CustomerRepository();
    private long requestId;
    private int rating = 5;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("CUSTOMER")) {
            return;
        }
        setContentView(R.layout.activity_rate_review);
        setupHeader(getString(R.string.rate_experience), "Your feedback improves dispatch quality");
        requestId = getIntent().getLongExtra("requestId", -1);
        if (requestId <= 0) {
            finish();
            return;
        }

        RatingBar ratingBar = findViewById(R.id.reviewRating);
        TextView label = findViewById(R.id.reviewRatingLabel);
        ratingBar.setOnRatingBarChangeListener((bar, value, fromUser) -> {
            rating = Math.max(1, Math.round(value));
            label.setText(labelFor(rating));
        });
        label.setText(labelFor(5));

        findViewById(R.id.reviewSubmit).setOnClickListener(v -> submitReview());
        findViewById(R.id.reviewSkip).setOnClickListener(v -> finish());
        loadRequest();
    }

    private String labelFor(int value) {
        String text = switch (value) {
            case 1 -> "Poor";
            case 2 -> "Fair";
            case 3 -> "Good";
            case 4 -> "Very Good";
            default -> "Excellent";
        };
        return text + " (" + value + ".0 / 5.0)";
    }

    private void loadRequest() {
        repository.request(requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(ServiceRequestDto data) {
                if (data == null) {
                    return;
                }
                ((TextView) findViewById(R.id.reviewProviderName)).setText(
                        data.provider == null ? "Provider" : data.provider.fullName);
                String service = data.serviceName();
                String vehicle = data.vehicle == null ? "" : " • " + data.vehicle.displayName();
                String date = data.completedAt == null ? "" : " • " + DateUtils.format(data.completedAt);
                ((TextView) findViewById(R.id.reviewServiceLine)).setText(service + vehicle + date);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void submitReview() {
        ChipGroup tagsGroup = findViewById(R.id.reviewTags);
        List<String> tags = new ArrayList<>();
        for (int i = 0; i < tagsGroup.getChildCount(); i++) {
            Chip chip = (Chip) tagsGroup.getChildAt(i);
            if (chip.isChecked()) {
                tags.add(chip.getText().toString());
            }
        }
        TextInputEditText commentInput = findViewById(R.id.reviewComment);
        String comment = commentInput.getText() == null ? "" : commentInput.getText().toString().trim();

        showLoading("Submitting review…");
        repository.review(requestId, new ReviewRequestBody(rating, comment, String.join(",", tags)), new ApiCallback<>() {
            @Override
            public void onSuccess(ReviewDto data) {
                hideLoading();
                showMessage("Thanks for your feedback!");
                finish();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }
}
