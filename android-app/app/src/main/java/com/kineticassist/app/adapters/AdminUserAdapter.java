package com.kineticassist.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kineticassist.app.R;
import com.kineticassist.app.models.AdminUserDto;
import com.kineticassist.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.Holder> {

    public interface Listener {
        void onToggleStatus(AdminUserDto user);
    }

    private final List<AdminUserDto> items = new ArrayList<>();
    private final Listener listener;

    public AdminUserAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<AdminUserDto> users) {
        items.clear();
        if (users != null) {
            items.addAll(users);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        AdminUserDto user = items.get(position);
        holder.name.setText(user.fullName);
        holder.email.setText(user.email);
        holder.phone.setText(user.phone == null ? "" : user.phone);
        DateUtils.applyStatusStyle(holder.status, user.active ? "COMPLETED" : "CANCELLED");
        holder.status.setText(user.active ? "Active" : "Suspended");

        StringBuilder stats = new StringBuilder(user.role);
        if ("CUSTOMER".equals(user.role)) {
            stats.append(" • ").append(user.vehicleCount).append(" vehicles • ")
                    .append(user.requestCount).append(" requests");
        } else if ("PROVIDER".equals(user.role)) {
            stats.append(" • ").append(user.requestCount).append(" jobs");
            if (user.rating != null) {
                stats.append(" • ★ ").append(String.format(java.util.Locale.US, "%.1f", user.rating));
            }
            if (user.online != null) {
                stats.append(user.online ? " • Online" : " • Offline");
            }
        }
        holder.stats.setText(stats.toString());
        holder.action.setText(user.active ? "Suspend" : "Reactivate");
        holder.action.setOnClickListener(v -> listener.onToggleStatus(user));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView email;
        final TextView phone;
        final TextView status;
        final TextView stats;
        final Button action;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.adminUserName);
            email = itemView.findViewById(R.id.adminUserEmail);
            phone = itemView.findViewById(R.id.adminUserPhone);
            status = itemView.findViewById(R.id.adminUserStatus);
            stats = itemView.findViewById(R.id.adminUserStats);
            action = itemView.findViewById(R.id.adminUserAction);
        }
    }
}
