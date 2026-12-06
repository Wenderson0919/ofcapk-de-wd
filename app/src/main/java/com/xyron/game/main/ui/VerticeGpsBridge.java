package com.xyron.game.main.ui;

/** Loads only the GPS addon; never replaces or initializes libSAMP. */
public final class VerticeGpsBridge {
    private static boolean attempted,loaded;
    private static String loadError="";
    private VerticeGpsBridge() {}
    private static synchronized boolean ensureLoaded(){
        if(!attempted){attempted=true;try{System.loadLibrary("VerticeGPS");loaded=true;}catch(UnsatisfiedLinkError|SecurityException e){loadError="O módulo libVerticeGPS.so não está instalado no APK.";}}
        return loaded;
    }
    private static native float[] nativeRead();
    private static native String nativeStatus();
    public static float[] readSnapshot(){
        if(!ensureLoaded())throw new IllegalStateException(loadError);
        return nativeRead();
    }
    public static String status(){return ensureLoaded()?nativeStatus():loadError;}
}
