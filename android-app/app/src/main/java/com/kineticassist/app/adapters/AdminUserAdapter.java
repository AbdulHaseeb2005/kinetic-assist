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

        void onVerify(AdminUserDto user);

        void onManageServices(AdminUserDto user);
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
        boolean pendingVerification = "PROVIDER".equals(user.role)
                && (user.verified == null || !user.verified);
        if (pendingVerification) {
            DateUtils.applyStatusStyle(holder.status, "PENDING");
            holder.status.setText("Pending");
        } else {
            DateUtils.applyStatusStyle(holder.status, user.active ? "COMPLETED" : "CANCELLED");
            holder.status.setText(user.active ? "Active" : "Suspended");
        }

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
            if (pendingVerification) {
                stats.append(" • Pending verification");
            }
        }
        holder.stats.setText(stats.toString());
        holder.action.setText(user.active ? "Suspend" : "Reactivate");
        holder.action.setOnClickListener(v -> listener.onToggleStatus(user));
        holder.verify.setVisibility(pendingVerification ? View.VISIBLE : View.GONE);
        holder.verify.setOnClickListener(v -> listener.onVerify(user));
        boolean isProvider = "PROVIDER".equals(user.role);
        holder.services.setVisibility(isProvider ? View.VISIBLE : View.GONE);
        holder.services.setOnClickListener(v -> listener.onManageServices(user));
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
        final Button verify;
        final Button services;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.adminUserName);
            email = itemView.findViewById(R.id.adminUserEmail);
            phone = itemView.findViewById(R.id.adminUserPhone);
            status = itemView.findViewById(R.id.adminUserStatus);
            stats = itemView.findViewById(R.id.adminUserStats);
            action = itemView.findViewById(R.id.adminUserAction);
            verify = itemView.findViewById(R.id.adminUserVerify);
            services = itemView.findViewById(R.id.adminUserServices);
        }
    }
}
