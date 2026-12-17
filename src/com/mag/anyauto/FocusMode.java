package com.mag.anyauto;

/** Persist names, not menu indices. A missing app preference follows the global mode. */
enum FocusMode {
    AUTO("自动"), SMART("智能焦点"), FREE("自由鼠标");

    final String label;

    FocusMode(String label) { this.label = label; }

    static FocusMode read(String name, FocusMode fallback) {
        if (name != null) for (FocusMode mode : values()) if (mode.name().equals(name)) return mode;
        return fallback;
    }

    boolean useFocus(boolean connected) {
        return this == SMART || (this == AUTO && connected);
    }

    // Only an identified application window with no usable controls permits a raw pointer.
    boolean allowFallback(SmartFocus.Status status) {
        return this == AUTO && status == SmartFocus.Status.EMPTY;
    }
}
