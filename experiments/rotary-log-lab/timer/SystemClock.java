package android.os;
public class SystemClock { public static volatile long time=100; public static long elapsedRealtime() {return time;} }
