package com.xyron.game.launcher.vertice;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class VerticeUi {
    private VerticeUi() {}
    public static int dp(Context c,float value){return Math.round(value*c.getResources().getDisplayMetrics().density);}
    public static GradientDrawable background(int color,int border) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(14);d.setStroke(1,border);return d;
    }
    public static TextView text(Context c,String value,int size) {
        TextView t=new TextView(c);t.setText(value);t.setTextColor(Color.WHITE);t.setTextSize(size);return t;
    }
    public static TextView button(Context c,String value,boolean red) {
        TextView t=text(c,value,12);t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(dp(c,12),dp(c,10),dp(c,12),dp(c,10));t.setMinHeight(dp(c,42));
        t.setBackground(background(red?0xFFD91339:0xFF25272E,red?0xFFEF3152:0xFF555963));
        t.setClickable(true);t.setFocusable(true);return t;
    }
    public static LinearLayout column(Context c) {
        LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
}
