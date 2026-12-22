package com.kineticassist.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.R;
import com.kineticassist.app.models.ServiceCategoryDto;
import com.kineticassist.app.util.DateUtils;
import com.kineticassist.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class AdminServiceAdapter extends RecyclerView.Adapter<AdminServiceAdapter.Holder> {

    public interface Listener {
        void onEdit(ServiceCategoryDto service);

        void onDelete(ServiceCategoryDto service);
    }

    private final List<ServiceCategoryDto> items = new ArrayList<>();
    private final Listener listener;

    public AdminServiceAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<ServiceCategoryDto> services) {
        items.clear();
        if (services != null) {
            items.addAll(services);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_service, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ServiceCategoryDto service = items.get(position);
        holder.name.setText(service.name);
        holder.description.setText(service.description);
        holder.price.setText("Base: " + UiUtils.money(service.basePrice) + " • ~" +
                (service.etaMinutes == null ? "15" : service.etaMinutes) + " mins");
        DateUtils.applyStatusStyle(holder.status, service.active ? "COMPLETED" : "CANCELLED");
        holder.status.setText(service.active ? "Active" : "Inactive");
        holder.edit.setOnClickListener(v -> listener.onEdit(service));
        holder.delete.setOnClickListener(v -> listener.onDelete(service));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView description;
        final TextView price;
        final TextView status;
        final ImageButton edit;
        final ImageButton delete;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.adminServiceName);
            description = itemView.findViewById(R.id.adminServiceDescription);
            price = itemView.findViewById(R.id.adminServicePrice);
            status = itemView.findViewById(R.id.adminServiceStatus);
            edit = itemView.findViewById(R.id.adminServiceEdit);
            delete = itemView.findViewById(R.id.adminServiceDelete);
        }
    }
}
