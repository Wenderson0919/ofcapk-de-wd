package com.xyron.game.main.ui;

import org.json.JSONObject;

/** Main-thread navigation state shared by the full map and mini map. */
public final class VerticeNavigation {
    private static volatile JSONObject destination;
    private static String checkpointKey = "";
    private static boolean fromServer;
    private VerticeNavigation() {}
    public static JSONObject getDestination() { return destination; }
    public static void setDestination(double x, double y, double z, String name) {
        if (Double.isNaN(x) || Double.isInfinite(x) || Double.isNaN(y) || Double.isInfinite(y) || Math.abs(x)>3000 || Math.abs(y)>3000) return;
        try {
            JSONObject item = new JSONObject();
            item.put("x",x); item.put("y",y);
            if (!Double.isNaN(z) && !Double.isInfinite(z)) item.put("z",z);
            item.put("name",name == null ? "Destino" : name.substring(0,Math.min(48,name.length())));
            destination=item; fromServer=false;
        } catch (Exception ignored) {}
    }
    public static boolean isServerDestination() { return fromServer; }
    public static void clear() { destination=null; fromServer=false; }
    public static void reset() { clear(); checkpointKey=""; }
    public static void updateCheckpoint(float[] s) {
        if(s==null||s.length<9)return;
        boolean active=s[4]==1||s[4]==2;
        for(int i=5;i<=7;i++)if(Float.isNaN(s[i])||Float.isInfinite(s[i]))return;
        if(active&&(Math.abs(s[5])>3000||Math.abs(s[6])>3000))return;
        String key=active ? s[4]+":"+s[5]+","+s[6]+","+s[7] : "";
        if (key.equals(checkpointKey)) return;
        checkpointKey=key;
        if (key.isEmpty()) { if(fromServer)clear(); return; }
        setDestination(s[5],s[6],s[7],s[4]==2?"Checkpoint de corrida":"Objetivo do servidor"); fromServer=true;
    }
}
