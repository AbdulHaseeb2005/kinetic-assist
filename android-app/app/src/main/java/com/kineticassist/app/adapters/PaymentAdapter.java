package com.kineticassist.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.R;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.util.DateUtils;
import com.kineticassist.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class PaymentAdapter extends RecyclerView.Adapter<PaymentAdapter.Holder> {

    public interface Listener {
        void onMarkPaid(PaymentDto payment);
    }

    private final List<PaymentDto> items = new ArrayList<>();
    private final Listener listener;

    public PaymentAdapter() {
        this(null);
    }

    public PaymentAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<PaymentDto> payments) {
        items.clear();
        if (payments != null) {
            items.addAll(payments);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_payment, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PaymentDto payment = items.get(position);
        holder.title.setText(UiUtils.money(payment.amount) + " • " + UiUtils.paymentLabel(payment.method));
        holder.subtitle.setText("Request #" + payment.requestId + " • " + DateUtils.format(payment.createdAt));
        holder.status.setText(payment.status);
        DateUtils.applyStatusStyle(holder.status, payment.status);

        boolean canConfirm = listener != null
                && "PENDING".equals(payment.status)
                && "CASH".equals(payment.method)
                && payment.requestId != null;
        holder.action.setVisibility(canConfirm ? View.VISIBLE : View.GONE);
        if (canConfirm) {
            holder.action.setOnClickListener(v -> listener.onMarkPaid(payment));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final TextView status;
        final Button action;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.paymentTitle);
            subtitle = itemView.findViewById(R.id.paymentSubtitle);
            status = itemView.findViewById(R.id.paymentStatus);
            action = itemView.findViewById(R.id.paymentAction);
        }
    }
}
