package com.kineticassist.app.util;

import android.app.Activity;
import android.content.Intent;
import android.view.MenuItem;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.kineticassist.app.R;
import com.kineticassist.app.admin.AdminDashboardActivity;
import com.kineticassist.app.admin.AdminProfileActivity;
import com.kineticassist.app.admin.AdminRequestsActivity;
import com.kineticassist.app.admin.AdminServicesActivity;
import com.kineticassist.app.admin.AdminUsersActivity;
import com.kineticassist.app.auth.TokenManager;
import com.kineticassist.app.customer.CustomerHomeActivity;
import com.kineticassist.app.customer.CustomerProfileActivity;
import com.kineticassist.app.customer.RequestHistoryActivity;
import com.kineticassist.app.customer.VehiclesActivity;
import com.kineticassist.app.provider.IncomingRequestsActivity;
import com.kineticassist.app.provider.ProviderDashboardActivity;
import com.kineticassist.app.provider.ProviderEarningsActivity;
import com.kineticassist.app.provider.ProviderProfileActivity;

public final class RoleHome {

    private RoleHome() {
    }

    public static void start(Activity activity) {
        String role = TokenManager.get(activity).getRole();
        Intent intent;
        if ("PROVIDER".equals(role)) {
            intent = new Intent(activity, ProviderDashboardActivity.class);
        } else if ("ADMIN".equals(role)) {
            intent = new Intent(activity, AdminDashboardActivity.class);
        } else {
            intent = new Intent(activity, CustomerHomeActivity.class);
        }
        activity.startActivity(intent);
        activity.finish();
    }

    public static void openProfile(Activity activity) {
        String role = TokenManager.get(activity).getRole();
        if ("PROVIDER".equals(role)) {
            activity.startActivity(new Intent(activity, ProviderProfileActivity.class));
        } else if ("ADMIN".equals(role)) {
            activity.startActivity(new Intent(activity, AdminProfileActivity.class));
        } else {
            activity.startActivity(new Intent(activity, CustomerProfileActivity.class));
        }
    }

    public static void setupCustomerNav(Activity activity, BottomNavigationView nav, int selectedId) {
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == selectedId) {
                return true;
            }
            Class<?> target;
            int id = item.getItemId();
            if (id == R.id.nav_customer_home) {
                target = CustomerHomeActivity.class;
            } else if (id == R.id.nav_customer_vehicles) {
                target = VehiclesActivity.class;
            } else if (id == R.id.nav_customer_history) {
                target = RequestHistoryActivity.class;
            } else {
                target = CustomerProfileActivity.class;
            }
            openTab(activity, target);
            return false;
        });
        selectTab(nav, selectedId);
    }

    public static void setupProviderNav(Activity activity, BottomNavigationView nav, int selectedId) {
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == selectedId) {
                return true;
            }
            Class<?> target;
            int id = item.getItemId();
            if (id == R.id.nav_provider_dashboard) {
                target = ProviderDashboardActivity.class;
            } else if (id == R.id.nav_provider_requests) {
                target = IncomingRequestsActivity.class;
            } else if (id == R.id.nav_provider_earnings) {
                target = ProviderEarningsActivity.class;
            } else {
                target = ProviderProfileActivity.class;
            }
            openTab(activity, target);
            return false;
        });
        selectTab(nav, selectedId);
    }

    public static void setupAdminNav(Activity activity, BottomNavigationView nav, int selectedId) {
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == selectedId) {
                return true;
            }
            Class<?> target;
            int id = item.getItemId();
            if (id == R.id.nav_admin_dashboard) {
                target = AdminDashboardActivity.class;
            } else if (id == R.id.nav_admin_users) {
                target = AdminUsersActivity.class;
            } else if (id == R.id.nav_admin_services) {
                target = AdminServicesActivity.class;
            } else if (id == R.id.nav_admin_requests) {
                target = AdminRequestsActivity.class;
            } else {
                target = AdminProfileActivity.class;
            }
            openTab(activity, target);
            return false;
        });
        selectTab(nav, selectedId);
    }

    private static void openTab(Activity activity, Class<?> target) {
        Intent intent = new Intent(activity, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        activity.startActivity(intent);
    }

    /**
     * Marks this screen's tab as selected. The checked state is applied immediately and
     * re-applied once the bottom navigation has been laid out, so the highlight is correct
     * on the very first visit instead of waiting for a second tap.
     */
    private static void selectTab(BottomNavigationView nav, int selectedId) {
        MenuItem item = nav.getMenu().findItem(selectedId);
        if (item != null) {
            item.setChecked(true);
        }
        nav.post(() -> nav.setSelectedItemId(selectedId));
    }
}
