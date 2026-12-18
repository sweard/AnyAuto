package com.mag.anyauto;

import java.util.List;

public class NativeZoomTest {
    public static void main(String[] args) {
        UcarTargets u = new UcarTargets();
        FocusTarget plus = new FocusTarget(734, 10, 790, 66);
        FocusTarget minus = new FocusTarget(734, 66, 790, 122);
        u.record("hc_common_scale_large_btn", plus, false, false, false);
        u.record("unknown", minus, true, false, false);
        assert u.larger == null && u.smaller == null;
        u.record("hc_common_scale_small_btn", minus, true, false, false);
        u.record("hc_common_scale_large_btn", plus, true, false, false);
        assert !u.duplicateZoom;
        SmartFocus.Frame f = new SmartFocus.Frame(1, List.of(plus,minus), false, null, 300, u.larger, u.smaller);
        assert f.larger == plus && f.smaller == minus;
        u.record("hc_common_scale_large_btn", minus, true, false, false);
        assert u.duplicateZoom;
        for (SmartFocus.Status s: SmartFocus.Status.values()) {
            if (s == SmartFocus.Status.READY) continue;
            f = new SmartFocus.Frame(s);
            assert f.larger == null && f.smaller == null;
        }
        System.out.println("Native zoom ID tests passed");
    }
}
