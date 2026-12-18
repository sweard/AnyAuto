package com.mag.anyauto;

public class AmapModeTest {
    public static void main(String[] args) {
        String pkg = "com.autonavi.minimap";
        String splash = "com.autonavi.map.activity.UcarSplashActivity";
        assert AmapMode.read(null) == AmapMode.AUTO;
        assert AmapMode.read("invalid") == AmapMode.AUTO;
        for (AmapMode mode : AmapMode.values()) {
            assert AmapMode.read(mode.name()) == mode;
            assert !mode.preferCar("com.example.other");
        }
        assert AmapMode.AUTO.preferCar(pkg);
        assert AmapMode.CAR.preferCar(pkg);
        assert !AmapMode.PHONE.preferCar(pkg);
        assert AmapMode.isCarEntry(pkg, splash);
        assert !AmapMode.isCarEntry(pkg, "com.autonavi.map.activity.SplashActivity");
        assert !AmapMode.isCarEntry("com.example.other", splash);
        for (int result : new int[]{0, 2, 3}) assert AmapMode.started(result);
        for (int result : new int[]{-92, -91, 1, 100, 102}) assert !AmapMode.started(result);
        System.out.println("AmapMode tests passed");
    }
}
