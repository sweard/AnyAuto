package com.mag.anyauto;

import java.util.ArrayList;
import java.util.List;

public class FocusSwitchTest {
    private static final String OWN = "com.zole.anyauto/com.mag.anyauto.AmapFocusService";
    private static final String DEBUG = "com.zole.anyauto.debug/com.mag.anyauto.AmapFocusService";
    private static final String OTHER = "other/.Reader";

    private static class Store implements FocusSwitch.Store {
        String value;
        List<String> writes = new ArrayList<>();
        Store(String value) { this.value = value; }
        public String read() { return value; }
        public boolean write(String v) { writes.add(v); value = v; return true; }
        public void settle() { }
    }

    public static void main(String[] args) {
        for (String list : new String[]{null, "", OTHER, DEBUG, OWN + "Extra"}) {
            Store off = new Store(list);
            assert !FocusSwitch.cycle(off, OWN, OWN);
            assert off.writes.isEmpty();
        }
        Store single = new Store(OWN);
        assert FocusSwitch.cycle(single, OWN, OWN);
        assert single.writes.equals(List.of("", OWN));
        String all = OTHER + ":" + OWN + ":" + DEBUG;
        Store enabled = new Store(all);
        assert FocusSwitch.cycle(enabled, OWN, OWN);
        assert enabled.writes.equals(List.of(OTHER + ":" + DEBUG, all));
        assert OTHER.equals(FocusSwitch.withoutOwn(OTHER + ":app/.Service", "app/app.Service", "app/.Service"));
        Store turnedOff = new Store(all) {
            int reads;
            public String read() {
                if (++reads == 2) value = OTHER;
                return value;
            }
        };
        assert !FocusSwitch.cycle(turnedOff, OWN, OWN);
        assert turnedOff.writes.isEmpty() && OTHER.equals(turnedOff.value);
        Store race = new Store(all) {
            public void settle() { value = DEBUG; }
        };
        assert !FocusSwitch.cycle(race, OWN, OWN);
        assert race.value.equals(DEBUG) && race.writes.size() == 1;
        Store denied = new Store(all) {
            public boolean write(String v) { return false; }
        };
        assert !FocusSwitch.cycle(denied, OWN, OWN) && all.equals(denied.value);
        Store restoreDenied = new Store(all) {
            public boolean write(String v) {
                if (all.equals(v)) { writes.add(v); return false; }
                return super.write(v);
            }
        };
        assert !FocusSwitch.cycle(restoreDenied, OWN, OWN);
        assert restoreDenied.writes.equals(List.of(OTHER + ":" + DEBUG, all));
        assert restoreDenied.value.equals(OTHER + ":" + DEBUG);
        System.out.println("FocusSwitch tests passed");
    }
}
