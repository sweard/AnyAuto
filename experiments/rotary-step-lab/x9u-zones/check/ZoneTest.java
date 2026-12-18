package com.mag.anyauto;
import java.util.*;
public class ZoneTest {
 static FocusTarget b(int l,int t,int r,int d){return new FocusTarget(l,t,r,d);}
 public static void main(String[] args){
  UcarTargets u = new UcarTargets();
  FocusTarget p=b(8,312,361,392),left=b(8,312,184,392),right=b(184,312,360,392);
  List<FocusTarget> a=new ArrayList<>(List.of(p));
  u.exit=left; u.normalize(a,800); assert a.equals(List.of(p));
  u.cancel=right; u.normalize(a,800); assert a.equals(List.of(left,right));
  assert StepOrder.adjacent(a,right,-1,0)==left;
  SmartFocus focus=new SmartFocus(true);
  SmartFocus.Frame dialog=new SmartFocus.Frame(10,a);
  SmartFocus.Frame expired=new SmartFocus.Frame(10,List.of(p));
  assert focus.update(dialog,800,400,40,352,0,0)==left;
  assert focus.canTap(dialog) && !focus.canTap(expired);
  assert focus.update(dialog,800,400,96,352,1,0)==right;
  assert focus.update(dialog,800,400,272,352,-1,0)==left;
  SmartFocus.Confirmation held=focus.hold(dialog,0);
  assert held.valid(dialog,100) && !held.valid(expired,100);
  assert !held.valid(new SmartFocus.Frame(11,a),100);
  assert !held.valid(dialog,20001);
  u=new UcarTargets();
  u.search=b(10,10,290,72); u.cruise=b(10,334,70,390); u.zoom=b(734,10,790,66);
  u.home=b(22,92,146,170); u.company=b(154,92,278,170);
  FocusTarget hole=b(10,290,60,334); u.empty.add(hole);
  a=new ArrayList<>(List.of(u.search,u.cruise,u.zoom,hole,b(60,102,146,136),b(192,102,278,136)));
  int split=u.normalize(a,800);
  assert a.size()==5 && !a.contains(hole);
  assert StepOrder.adjacent(a,u.search,1,split)==u.home;
  assert StepOrder.adjacent(a,u.home,1,split)==u.company;
  assert StepOrder.adjacent(a,u.zoom,-1,split)==u.cruise;
  u=new UcarTargets();u.routeList=b(22,65,278,254); u.routeStart=b(22,266,278,310);
  FocusTarget row=b(22,65,278,134); u.routeRows.add(row);
  a=new ArrayList<>(List.of(b(34,71,266,103),b(34,104,266,127),u.routeStart)); u.normalize(a,800);
  assert a.equals(List.of(row,u.routeStart));
  a=new ArrayList<>(List.of(b(22,65,140,134),b(140,65,278,134))); u.normalize(a,800);
  assert a.size()==2;
  System.out.println("PASS paired exit, missing sibling, blank, panels, route row, side-by-side");
 }
}
