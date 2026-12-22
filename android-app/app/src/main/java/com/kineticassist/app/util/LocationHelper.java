package com.kineticassist.app.util;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.Locale;

public final class LocationHelper {

    private LocationHelper() {
    }

    public interface LocationCallback {
        void onLocation(Location location);

        void onUnavailable(String message);
    }

    public interface AddressCallback {
        void onAddress(String address);
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Returns a real device fix. It never invents coordinates: if no fix is available
     * the caller must fall back to manual address entry.
     */
    public static void getLocation(Activity activity, LocationCallback callback) {
        if (!hasPermission(activity)) {
            callback.onUnavailable("Location permission not granted");
            return;
        }
        LocationManager manager = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) {
            callback.onUnavailable("Location service unavailable");
            return;
        }
        Location best = null;
        for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                Location location = manager.getLastKnownLocation(provider);
                if (location != null && (best == null || location.getTime() > best.getTime())) {
                    best = location;
                }
            } catch (SecurityException ignored) {
                // permission revoked between checks
            }
        }
        if (best != null && System.currentTimeMillis() - best.getTime() < 10 * 60 * 1000) {
            callback.onLocation(best);
            return;
        }

        Handler handler = new Handler(Looper.getMainLooper());
        boolean[] done = {false};
        LocationListener listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (done[0]) {
                    return;
                }
                done[0] = true;
                handler.removeCallbacksAndMessages(null);
                try {
                    manager.removeUpdates(this);
                } catch (SecurityException ignored) {
                    // permission revoked between checks
                }
                callback.onLocation(location);
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }

            @Override
            public void onStatusChanged(String provider, int status, android.os.Bundle extras) {
            }
        };

        // Listen to every enabled provider at once so a fix arrives from whichever is ready
        // first: GPS outdoors, network indoors.
        boolean requested = false;
        for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                if (manager.isProviderEnabled(provider)) {
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper());
                    requested = true;
                }
            } catch (SecurityException ignored) {
                // provider not permitted with the granted precision
            } catch (IllegalArgumentException ignored) {
                // provider unavailable on this device
            }
        }

        if (!requested) {
            callback.onUnavailable("Turn on location services or enter the address manually.");
            return;
        }

        handler.postDelayed(() -> {
            if (done[0]) {
                return;
            }
            done[0] = true;
            try {
                manager.removeUpdates(listener);
            } catch (SecurityException ignored) {
                // permission revoked between checks
            }
            callback.onUnavailable("Could not get a GPS fix. Enter the address manually.");
        }, 15000);
    }

    public static void reverseGeocode(double latitude, double longitude, AddressCallback callback) {
        String fallback = String.format(Locale.US, "%.5f, %.5f", latitude, longitude);
        if (!Geocoder.isPresent()) {
            callback.onAddress(fallback);
            return;
        }
        new Thread(() -> {
            String result = fallback;
            try {
                Geocoder geocoder = new Geocoder(com.kineticassist.app.KineticAssistApp.getAppContext(), Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    StringBuilder builder = new StringBuilder();
                    for (int i = 0; i <= address.getMaxAddressLineIndex(); i++) {
                        if (i > 0) {
                            builder.append(", ");
                        }
                        builder.append(address.getAddressLine(i));
                    }
                    if (builder.length() > 0) {
                        result = builder.toString();
                    }
                }
            } catch (Exception ignored) {
                // keep coordinate fallback
            }
            String finalResult = result;
            new Handler(Looper.getMainLooper()).post(() -> callback.onAddress(finalResult));
        }).start();
    }
}
