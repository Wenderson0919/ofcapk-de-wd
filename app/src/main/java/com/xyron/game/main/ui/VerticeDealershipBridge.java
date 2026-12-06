package com.xyron.game.main.ui;
public final class VerticeDealershipBridge {
 private static boolean attempted,loaded;
 private VerticeDealershipBridge(){}
 private static native boolean nativeOpen();
 public static boolean isOpen(){
  try{if(!attempted){attempted=true;System.loadLibrary("VerticeGPS");loaded=true;}return loaded&&nativeOpen();}
  catch(UnsatisfiedLinkError|SecurityException error){return false;}
 }
}
