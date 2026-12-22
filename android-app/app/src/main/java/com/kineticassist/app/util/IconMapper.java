package com.kineticassist.app.util;

import com.kineticassist.app.R;

public final class IconMapper {

    private IconMapper() {
    }

    public static int iconFor(String iconKey) {
        if (iconKey == null) {
            return R.drawable.ic_wrench;
        }
        return switch (iconKey.toLowerCase()) {
            case "towing" -> R.drawable.ic_truck;
            case "tyre" -> R.drawable.ic_tyre;
            case "battery" -> R.drawable.ic_battery;
            case "fuel" -> R.drawable.ic_fuel;
            default -> R.drawable.ic_wrench;
        };
    }

    public static int backgroundFor(String iconKey) {
        if (iconKey == null) {
            return R.drawable.bg_amber_soft;
        }
        return switch (iconKey.toLowerCase()) {
            case "towing" -> R.drawable.bg_blue_soft;
            case "battery" -> R.drawable.bg_blue_soft;
            case "tyre", "fuel" -> R.drawable.bg_gray_soft;
            default -> R.drawable.bg_amber_soft;
        };
    }
}
