package com.mag.anyauto;

class NudgePairsTest {
    public static void main(String[] args) {
        NudgePairs p = new NudgePairs();
        assert p.take(3,1000,true);
        assert !p.take(3,984,false);
        assert p.take(3,1100,false);
        assert !p.take(3,1210,true);
        assert p.take(2,1300,true);
        assert p.take(3,1310,false);
        assert p.take(3,1350,false);
        assert !p.take(3,1320,true);
        assert !p.take(3,1370,true);
        assert p.take(2,1550,false);
        assert p.take(2,2020,true);
        System.out.println("PASS nudge dedup, both orders, direction and repeated steps");
    }
}
