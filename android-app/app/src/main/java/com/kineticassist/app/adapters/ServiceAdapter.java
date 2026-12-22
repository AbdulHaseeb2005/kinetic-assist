package com.kineticassist.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.R;
import com.kineticassist.app.models.ServiceCategoryDto;
import com.kineticassist.app.util.IconMapper;
import com.kineticassist.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class ServiceAdapter extends RecyclerView.Adapter<ServiceAdapter.Holder> {

    public interface Listener {
        void onServiceSelected(ServiceCategoryDto service);
    }

    private final List<ServiceCategoryDto> items = new ArrayList<>();
    private final Listener listener;
    private long selectedId = -1;

    public ServiceAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<ServiceCategoryDto> services) {
        items.clear();
        if (services != null) {
            items.addAll(services);
        }
        notifyDataSetChanged();
    }

    public void setSelectedId(long id) {
        this.selectedId = id;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_service, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ServiceCategoryDto service = items.get(position);
        holder.name.setText(service.name);
        holder.description.setText(service.description);
        holder.price.setText("From " + UiUtils.money(service.basePrice));
        holder.eta.setText("~" + (service.etaMinutes == null ? "15" : service.etaMinutes) + " mins");
        holder.icon.setImageResource(IconMapper.iconFor(service.iconKey));
        holder.iconContainer.setBackgroundResource(IconMapper.backgroundFor(service.iconKey));
        boolean selected = service.id == selectedId;
        holder.selected.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        holder.itemView.setOnClickListener(v -> listener.onServiceSelected(service));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final View iconContainer;
        final ImageView selected;
        final TextView name;
        final TextView description;
        final TextView price;
        final TextView eta;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.serviceIcon);
            iconContainer = itemView.findViewById(R.id.serviceIconContainer);
            selected = itemView.findViewById(R.id.serviceSelected);
            name = itemView.findViewById(R.id.serviceName);
            description = itemView.findViewById(R.id.serviceDescription);
            price = itemView.findViewById(R.id.servicePrice);
            eta = itemView.findViewById(R.id.serviceEta);
        }
    }
}
