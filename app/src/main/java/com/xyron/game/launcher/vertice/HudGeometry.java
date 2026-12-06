package com.xyron.game.launcher.vertice;

public final class HudGeometry {
    private HudGeometry() {}
    public static float finite(float value,float fallback){return Float.isNaN(value)||Float.isInfinite(value)?fallback:value;}
    public static float scale(float value){return Math.max(.6f,Math.min(1.6f,finite(value,1f)));}
    public static float alpha(float value){return Math.max(.3f,Math.min(1f,finite(value,1f)));}
    public static float position(float value,float extent,float viewport){
        return Math.max(0,Math.min(Math.max(0,viewport-extent),finite(value,0)));
    }
}
