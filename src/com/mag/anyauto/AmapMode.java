package com.mag.anyauto;

/** Preference names are stable across menu reordering and language changes. */
enum AmapMode {
    AUTO, CAR, PHONE;

    static final String PACKAGE = "com.autonavi.minimap";
    static final String CAR_ENTRY = "com.autonavi.map.activity.UcarSplashActivity";

    static AmapMode read(String name) {
        for (AmapMode mode : values()) if (mode.name().equals(name)) return mode;
        return AUTO;
    }

    boolean preferCar(String pkg) {
        return this != PHONE && PACKAGE.equals(pkg);
    }

    static boolean isCarEntry(String pkg, String activity) {
        return PACKAGE.equals(pkg) && CAR_ENTRY.equals(activity);
    }

    // ActivityManager can also return positive results for cancelled or blocked starts.
    static boolean started(int result) {
        return result == 0 || result == 2 || result == 3; // success, task to front, delivered to top
    }
}
