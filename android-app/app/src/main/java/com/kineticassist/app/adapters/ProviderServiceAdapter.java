package com.kineticassist.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.kineticassist.app.R;
import com.kineticassist.app.models.ProviderServiceDto;
import com.kineticassist.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class ProviderServiceAdapter extends RecyclerView.Adapter<ProviderServiceAdapter.Holder> {

    public interface Listener {
        void onToggle(ProviderServiceDto service, boolean active);

        void onEditPrice(ProviderServiceDto service);
    }

    private final List<ProviderServiceDto> items = new ArrayList<>();
    private final Listener listener;

    public ProviderServiceAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<ProviderServiceDto> services) {
        items.clear();
        if (services != null) {
            items.addAll(services);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_provider_service, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ProviderServiceDto service = items.get(position);
        holder.name.setText(service.name);
        holder.description.setText(service.description);
        holder.price.setText("Base rate: " + UiUtils.money(service.effectivePrice()));
        holder.toggle.setOnCheckedChangeListener(null);
        holder.toggle.setChecked(service.active);
        holder.toggle.setOnCheckedChangeListener((buttonView, isChecked) -> listener.onToggle(service, isChecked));
        holder.edit.setOnClickListener(v -> listener.onEditPrice(service));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView description;
        final TextView price;
        final ImageButton edit;
        final MaterialSwitch toggle;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.providerServiceName);
            description = itemView.findViewById(R.id.providerServiceDescription);
            price = itemView.findViewById(R.id.providerServicePrice);
            edit = itemView.findViewById(R.id.providerServiceEdit);
            toggle = itemView.findViewById(R.id.providerServiceSwitch);
        }
    }
}
