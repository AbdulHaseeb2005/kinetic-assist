package com.kineticassist.app.util;

import android.content.Context;

import java.text.NumberFormat;
import java.util.Locale;

public final class UiUtils {

    private UiUtils() {
    }

    public static String money(double amount) {
        NumberFormat format = NumberFormat.getIntegerInstance(Locale.US);
        return "Rs. " + format.format(amount);
    }

    public static String statusLabel(String status) {
        if (status == null) {
            return "Unknown";
        }
        return switch (status) {
            case "PENDING" -> "Pending";
            case "ACCEPTED" -> "Accepted";
            case "ON_THE_WAY" -> "On the Way";
            case "ARRIVED" -> "Arrived";
            case "COMPLETED" -> "Completed";
            case "CANCELLED" -> "Cancelled";
            case "REJECTED" -> "Rejected";
            default -> status;
        };
    }

    public static String problemLabel(String problem) {
        if (problem == null) {
            return "Issue";
        }
        return switch (problem) {
            case "ENGINE_PROBLEM" -> "Engine Problem";
            case "FLAT_TIRE" -> "Flat Tyre";
            case "BATTERY_DEAD" -> "Battery Dead";
            case "OVERHEATING" -> "Overheating";
            case "ACCIDENT" -> "Accident";
            default -> "Other";
        };
    }

    public static String paymentLabel(String method) {
        if ("ONLINE_DEMO".equals(method)) {
            return "Online (Demo)";
        }
        return "Cash on Delivery";
    }

    public static boolean isEmailValid(String email) {
        return email != null && android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    public static int dp(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
