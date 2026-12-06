package com.xyron.game.main.ui;
public final class VerticePhoneNative {
 private static boolean loaded;
 private static synchronized void load(){if(!loaded){System.loadLibrary("VerticeGPS");loaded=true;}}
 private static native String nativeReply();
 private static native boolean nativeMarkMap(double x,double y,double z);
 public static String reply(){try{load();return nativeReply();}catch(UnsatisfiedLinkError|SecurityException e){return "{}";}}
 public static boolean ready(){try{return new org.json.JSONObject(reply()).optInt("proto",0)==2;}catch(org.json.JSONException e){return false;}}
 public static boolean markMap(double x,double y,double z){try{load();return nativeMarkMap(x,y,z);}catch(UnsatisfiedLinkError|SecurityException e){return false;}}
}
