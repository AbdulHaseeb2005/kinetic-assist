package com.kineticassist.app.provider;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.BaseActivity;
import com.kineticassist.app.R;
import com.kineticassist.app.adapters.PaymentAdapter;
import com.kineticassist.app.api.ApiCallback;
import com.kineticassist.app.api.ProviderRepository;
import com.kineticassist.app.models.EarningsDto;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.util.RoleHome;
import com.kineticassist.app.util.UiUtils;

public class ProviderEarningsActivity extends BaseActivity {

    private final ProviderRepository repository = new ProviderRepository();
    private PaymentAdapter paidAdapter;
    private PaymentAdapter pendingAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole("PROVIDER")) {
            return;
        }
        setContentView(R.layout.activity_provider_earnings);
        setupHeader(getString(R.string.earnings), "Completed & paid services only");

        RecyclerView paid = findViewById(R.id.earningsPaidList);
        paid.setLayoutManager(new LinearLayoutManager(this));
        paidAdapter = new PaymentAdapter();
        paid.setAdapter(paidAdapter);

        RecyclerView pending = findViewById(R.id.earningsPendingList);
        pending.setLayoutManager(new LinearLayoutManager(this));
        pendingAdapter = new PaymentAdapter(this::confirmCash);
        pending.setAdapter(pendingAdapter);

        RoleHome.setupProviderNav(this, findViewById(R.id.bottomNav), R.id.nav_provider_earnings);
        loadEarnings();
    }

    private void loadEarnings() {
        showLoading("Loading earnings…");
        repository.earnings(new ApiCallback<>() {
            @Override
            public void onSuccess(EarningsDto data) {
                hideLoading();
                if (data == null) {
                    return;
                }
                ((TextView) findViewById(R.id.earningsTotal)).setText(UiUtils.money(data.totalEarned));
                ((TextView) findViewById(R.id.earningsMonth)).setText(UiUtils.money(data.thisMonthEarned));
                ((TextView) findViewById(R.id.earningsPending)).setText(UiUtils.money(data.pendingAmount));

                paidAdapter.submit(data.paidPayments);
                pendingAdapter.submit(data.pendingPayments);
                findViewById(R.id.earningsPaidEmpty).setVisibility(
                        data.paidPayments == null || data.paidPayments.isEmpty() ? View.VISIBLE : View.GONE);
                findViewById(R.id.earningsPendingEmpty).setVisibility(
                        data.pendingPayments == null || data.pendingPayments.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }

    private void confirmCash(PaymentDto payment) {
        if (payment.requestId == null) {
            return;
        }
        showLoading("Confirming cash payment…");
        repository.confirmCash(payment.requestId, new ApiCallback<>() {
            @Override
            public void onSuccess(PaymentDto data) {
                hideLoading();
                showMessage("Cash payment confirmed.");
                loadEarnings();
            }

            @Override
            public void onError(String message, int statusCode) {
                handleApiError(message, statusCode);
            }
        });
    }
}
