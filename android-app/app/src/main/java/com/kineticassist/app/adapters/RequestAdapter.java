package com.kineticassist.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.R;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.util.DateUtils;
import com.kineticassist.app.util.IconMapper;
import com.kineticassist.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Reused for customer history, provider incoming/recent lists and admin request lists.
 * Only the actions relevant to the screen are shown.
 */
public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.Holder> {

    public interface Listener {
        void onClick(ServiceRequestDto request);

        default void onAccept(ServiceRequestDto request) {
        }

        default void onReject(ServiceRequestDto request) {
        }

        default void onDetails(ServiceRequestDto request) {
            onClick(request);
        }
    }

    private final List<ServiceRequestDto> items = new ArrayList<>();
    private final Listener listener;
    private final boolean showAcceptReject;
    private final boolean showDetailsButton;
    private final String subtitleMode;

    /** subtitleMode: "customer", "provider" or "admin". */
    public RequestAdapter(Listener listener, boolean showAcceptReject, boolean showDetailsButton, String subtitleMode) {
        this.listener = listener;
        this.showAcceptReject = showAcceptReject;
        this.showDetailsButton = showDetailsButton;
        this.subtitleMode = subtitleMode;
    }

    public void submit(List<ServiceRequestDto> requests) {
        items.clear();
        if (requests != null) {
            items.addAll(requests);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_request, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ServiceRequestDto request = items.get(position);
        holder.title.setText(request.serviceName());
        holder.subtitle.setText(UiUtils.problemLabel(request.problemType) + " • " + UiUtils.paymentLabel(request.paymentMethod));
        DateUtils.applyStatusStyle(holder.status, request.status);

        if ("provider".equals(subtitleMode) && request.customer != null) {
            holder.subtitle.setText(request.customer.fullName + " • " + UiUtils.problemLabel(request.problemType));
        } else if (("admin".equals(subtitleMode) || "customer".equals(subtitleMode)) && request.provider != null) {
            holder.subtitle.setText("Provider: " + request.provider.fullName);
        }

        if (request.vehicle != null) {
            holder.vehicle.setText(request.vehicle.displayName() + " • " + request.vehicle.plateNumber);
        } else {
            holder.vehicle.setText("");
        }
        holder.address.setText(request.address == null ? "Location not shared" : request.address);
        holder.date.setText(DateUtils.format(request.createdAt));
        double price = request.finalPrice != null ? request.finalPrice : request.estimatedPrice;
        holder.price.setText(UiUtils.money(price));
        holder.icon.setImageResource(IconMapper.iconFor(
                request.serviceCategory == null ? null : request.serviceCategory.iconKey));

        boolean canAccept = showAcceptReject && "PENDING".equals(request.status);
        holder.actions.setVisibility(canAccept ? View.VISIBLE : View.GONE);
        holder.detailsButton.setVisibility(showDetailsButton ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> listener.onClick(request));
        holder.accept.setOnClickListener(v -> listener.onAccept(request));
        holder.reject.setOnClickListener(v -> listener.onReject(request));
        holder.detailsButton.setOnClickListener(v -> listener.onDetails(request));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView subtitle;
        final TextView status;
        final TextView vehicle;
        final TextView address;
        final TextView date;
        final TextView price;
        final View actions;
        final Button accept;
        final Button reject;
        final Button detailsButton;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.requestIcon);
            title = itemView.findViewById(R.id.requestTitle);
            subtitle = itemView.findViewById(R.id.requestSubtitle);
            status = itemView.findViewById(R.id.requestStatus);
            vehicle = itemView.findViewById(R.id.requestVehicle);
            address = itemView.findViewById(R.id.requestAddress);
            date = itemView.findViewById(R.id.requestDate);
            price = itemView.findViewById(R.id.requestPrice);
            actions = itemView.findViewById(R.id.requestActions);
            accept = itemView.findViewById(R.id.requestAccept);
            reject = itemView.findViewById(R.id.requestReject);
            detailsButton = itemView.findViewById(R.id.requestDetailsButton);
        }
    }
}
