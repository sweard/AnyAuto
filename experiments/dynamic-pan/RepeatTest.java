package com.mag.anyauto;
import java.util.List;
class RepeatTest {
    public static void main(String[] args) {
        var plus = new FocusTarget(734,10,790,66);
        var minus = new FocusTarget(734,66,790,122);
        var row = new FocusTarget(22,230,278,284);
        var traffic = new FocusTarget(131,334,191,390);
        var boxes = List.of(plus,minus,row,traffic);
        assert !PanExit.leave(boxes,plus,minus);
        assert !PanExit.leave(boxes,row,traffic);
        assert PanExit.leave(boxes,minus,minus);
        assert PanExit.leave(boxes,traffic,traffic);
        assert !PanExit.leave(boxes,plus,plus);
        var f = new SmartFocus(true);
        var s = new SmartFocus.Frame(1,boxes,false,null,300);
        assert f.update(s,800,400,762,38,0,0) == plus;
        var r = new RepeatWindow(f,s,100);
        assert r.valid(s,3099) && !r.valid(s,3100);
        r.renew(f,s,2100);
        assert r.valid(s,4100);
        assert !r.valid(new SmartFocus.Frame(2,boxes,false,null,300),4200);
        assert !r.valid(new SmartFocus.Frame(1,List.of(plus,minus),false,null,300),4200);
        assert !r.valid(new SmartFocus.Frame(1,boxes,true,null,300),4200);
        assert f.update(s,800,400,762,38,0,1)==minus;
        assert !r.valid(s,4300);
        r.renew(f,s,4300);
        assert r.valid(s,7299) && !r.valid(s,7300);
        String key="CarApp.H : Received interaction event: Key(event=KeyEvent(nativeKeyEvent=KeyEvent { action=ACTION_DOWN, keyCode=KEYCODE_SYSTEM_NAVIGATION_UP, scanCode=0, metaState=0, flags=0x4, repeatCount=0, eventTime=125213521000000, downTime=0, deviceId=0, source=0x0, displayId=-1 }), timeMillis=125213526).";
        var sample=RotaryRows.parse(key);
        assert sample != null && sample.delta()==10;
        assert RotaryRows.parse(key.replace("ACTION_DOWN","ACTION_UP"))==null;
        var parser=new RotaryRows(125213500);
        assert parser.accept(List.of(sample,sample),125213527).size()==1;
        assert parser.accept(List.of(sample),125213530).isEmpty();
        var lost = List.of(new RotaryRows.Sample(0,RotaryRows.FOCUS_LOST,125213532));
        assert parser.accept(lost,125213533).equals(lost);
        System.out.println("Repeat tests passed");
    }
}
