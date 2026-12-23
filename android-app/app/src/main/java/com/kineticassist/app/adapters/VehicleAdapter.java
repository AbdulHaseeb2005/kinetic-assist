package com.kineticassist.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.R;
import com.kineticassist.app.models.VehicleDto;

import java.util.ArrayList;
import java.util.List;

public class VehicleAdapter extends RecyclerView.Adapter<VehicleAdapter.Holder> {

    public interface Listener {
        void onEdit(VehicleDto vehicle);

        void onDelete(VehicleDto vehicle);

        void onMakeDefault(VehicleDto vehicle);

        void onSelect(VehicleDto vehicle);
    }

    private final List<VehicleDto> items = new ArrayList<>();
    private final Listener listener;
    private boolean selectMode;

    public void setSelectMode(boolean selectMode) {
        this.selectMode = selectMode;
    }

    public VehicleAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<VehicleDto> vehicles) {
        items.clear();
        if (vehicles != null) {
            items.addAll(vehicles);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_vehicle, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        VehicleDto vehicle = items.get(position);
        holder.name.setText(vehicle.displayName());
        StringBuilder details = new StringBuilder();
        if (vehicle.year != null) {
            details.append(vehicle.year).append(" • ");
        }
        details.append(vehicle.color == null ? "Vehicle" : vehicle.color);
        holder.details.setText(details.toString());
        holder.plate.setText(vehicle.plateNumber);
        holder.defaultChip.setVisibility(vehicle.isDefault ? View.VISIBLE : View.GONE);
        if (selectMode) {
            holder.makeDefault.setVisibility(View.GONE);
            holder.edit.setVisibility(View.GONE);
            holder.delete.setVisibility(View.GONE);
            holder.itemView.setOnClickListener(v -> listener.onSelect(vehicle));
        } else {
            holder.edit.setVisibility(View.VISIBLE);
            holder.delete.setVisibility(View.VISIBLE);
            holder.makeDefault.setVisibility(vehicle.isDefault ? View.GONE : View.VISIBLE);
            holder.makeDefault.setOnClickListener(v -> listener.onMakeDefault(vehicle));
            holder.edit.setOnClickListener(v -> listener.onEdit(vehicle));
            holder.delete.setOnClickListener(v -> listener.onDelete(vehicle));
            holder.itemView.setOnClickListener(v -> listener.onEdit(vehicle));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView defaultChip;
        final TextView plate;
        final TextView name;
        final TextView details;
        final ImageButton edit;
        final ImageButton delete;
        final Button makeDefault;

        Holder(@NonNull View itemView) {
            super(itemView);
            defaultChip = itemView.findViewById(R.id.vehicleDefaultChip);
            plate = itemView.findViewById(R.id.vehiclePlateChip);
            name = itemView.findViewById(R.id.vehicleName);
            details = itemView.findViewById(R.id.vehicleDetails);
            edit = itemView.findViewById(R.id.vehicleEdit);
            delete = itemView.findViewById(R.id.vehicleDelete);
            makeDefault = itemView.findViewById(R.id.vehicleMakeDefault);
        }
    }
}
