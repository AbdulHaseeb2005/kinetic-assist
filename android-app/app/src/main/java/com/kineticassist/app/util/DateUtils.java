package com.kineticassist.app.util;

import android.widget.TextView;

import com.kineticassist.app.R;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public final class DateUtils {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM, h:mm a");

    private DateUtils() {
    }

    public static Instant parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (Exception ignored) {
            try {
                return Instant.parse(value);
            } catch (Exception ignoredAgain) {
                return null;
            }
        }
    }

    public static String format(String iso) {
        Instant instant = parse(iso);
        if (instant == null) {
            return "";
        }
        return DATE_FORMAT.format(instant.atZone(ZoneId.systemDefault()));
    }

    public static String timeAgo(String iso) {
        Instant instant = parse(iso);
        if (instant == null) {
            return "";
        }
        long minutes = ChronoUnit.MINUTES.between(instant, Instant.now());
        if (minutes < 1) {
            return "just now";
        }
        if (minutes < 60) {
            return minutes + " min ago";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + (hours == 1 ? " hr ago" : " hrs ago");
        }
        long days = hours / 24;
        return days + (days == 1 ? " day ago" : " days ago");
    }

    public static void applyStatusStyle(TextView view, String status) {
        view.setText(UiUtils.statusLabel(status));
        if (status == null) {
            status = "";
        }
        switch (status) {
            case "PENDING" -> {
                view.setBackgroundResource(R.drawable.bg_amber_soft);
                view.setTextColor(view.getContext().getColor(R.color.ink));
            }
            case "ACCEPTED", "ON_THE_WAY" -> {
                view.setBackgroundResource(R.drawable.bg_blue_soft);
                view.setTextColor(view.getContext().getColor(R.color.secondary));
            }
            case "ARRIVED" -> {
                view.setBackgroundResource(R.drawable.bg_teal_soft);
                view.setTextColor(view.getContext().getColor(R.color.tertiary));
            }
            case "COMPLETED", "PAID" -> {
                view.setBackgroundResource(R.drawable.bg_teal_soft);
                view.setTextColor(view.getContext().getColor(R.color.success));
            }
            case "CANCELLED", "REJECTED" -> {
                view.setBackgroundResource(R.drawable.bg_error_soft);
                view.setTextColor(view.getContext().getColor(R.color.error));
            }
            default -> {
                view.setBackgroundResource(R.drawable.bg_pill);
                view.setTextColor(view.getContext().getColor(R.color.muted));
            }
        }
    }
}
