package com.xyron.game.main.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.constraintlayout.widget.ConstraintLayout;
import org.json.JSONObject;

public final class VerticeMiniMap {
    public interface Source { float[] snapshot(); void ready(boolean ready); }
    private final Activity activity;
    private final Source source;
    private final Runnable openMap;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final FrameLayout frame;
    private final WebView web;
    private boolean running,loaded,destroyed,warned;
    private int missingSnapshots;
    private static final String PAGE="file:///android_asset/vertice-map/mini.html";
    @SuppressWarnings("deprecation")
    public VerticeMiniMap(Activity activity,ConstraintLayout parent,Source source,Runnable openMap) {
        this.activity=activity;this.source=source;this.openMap=openMap;
        frame=new FrameLayout(activity);frame.setBackgroundColor(0xFF121319);
        android.graphics.drawable.GradientDrawable outline=new android.graphics.drawable.GradientDrawable();
        outline.setColor(0xFF121319);outline.setCornerRadius(dp(6));frame.setBackground(outline);frame.setClipToOutline(true);
        ConstraintLayout.LayoutParams lp=new ConstraintLayout.LayoutParams(dp(120),dp(86));
        lp.startToStart=ConstraintLayout.LayoutParams.PARENT_ID;lp.bottomToBottom=ConstraintLayout.LayoutParams.PARENT_ID;
        lp.leftMargin=0;lp.bottomMargin=0;
        frame.setVisibility(View.GONE);parent.addView(frame,lp);
        web=new WebView(activity);web.setBackgroundColor(Color.TRANSPARENT);web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.getSettings().setJavaScriptEnabled(true);web.getSettings().setAllowFileAccess(true);
        web.getSettings().setAllowContentAccess(false);web.getSettings().setAllowUniversalAccessFromFileURLs(false);
        web.getSettings().setAllowFileAccessFromFileURLs(false);web.getSettings().setSupportMultipleWindows(false);
        web.addJavascriptInterface(new Bridge(),"AndroidMini");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,String url){return !PAGE.equals(url);}
            @Override public void onPageFinished(WebView v,String url){if(PAGE.equals(url))loaded=true;}
        });
        frame.addView(web,new FrameLayout.LayoutParams(-1,-1));web.loadUrl(PAGE);
    }
    private int dp(float n){return Math.round(n*activity.getResources().getDisplayMetrics().density);}
    private void ready(boolean value){try{source.ready(value);}catch(UnsatisfiedLinkError ignored){}}
    private final Runnable tick=new Runnable(){@Override public void run(){
        if(!running||destroyed||activity.isFinishing()||activity.isDestroyed())return;
        try {
            float[] s=source.snapshot();
            boolean valid=s!=null&&s.length>=9;
            if(valid)for(float v:s)if(Float.isNaN(v)||Float.isInfinite(v)){valid=false;break;}
            valid=valid&&Math.abs(s[0])<=3000&&Math.abs(s[1])<=3000&&s[8]==0;
            if(valid&&loaded){
                missingSnapshots=0;
                VerticeNavigation.updateCheckpoint(s);
                JSONObject dest=VerticeNavigation.getDestination();
                if(dest!=null&&!VerticeNavigation.isServerDestination()&&Math.hypot(s[0]-dest.optDouble("x"),s[1]-dest.optDouble("y"))<15&&(!dest.has("z")||Math.abs(s[2]-dest.optDouble("z"))<8))VerticeNavigation.clear();
                JSONObject data=new JSONObject();data.put("x",s[0]);data.put("y",s[1]);data.put("z",s[2]);data.put("heading",s[3]);data.put("destination",VerticeNavigation.getDestination());
                web.evaluateJavascript("window.VerticeMiniState && window.VerticeMiniState("+data.toString()+");",null);
                frame.setVisibility(View.VISIBLE);ready(true);
            }else{frame.setVisibility(View.GONE);ready(false);if(loaded&&++missingSnapshots==24&&!warned){warned=true;Toast.makeText(activity,VerticeGpsBridge.status(),Toast.LENGTH_LONG).show();}}
        }catch(UnsatisfiedLinkError error){
            frame.setVisibility(View.GONE);ready(false);
            if(!warned){warned=true;Toast.makeText(activity,"GPS Monarca: compile e instale a libSAMP desta atualização.",Toast.LENGTH_LONG).show();}
        }catch(Exception error){frame.setVisibility(View.GONE);ready(false);if(!warned){warned=true;Toast.makeText(activity,VerticeGpsBridge.status(),Toast.LENGTH_LONG).show();}}
        handler.postDelayed(this,50);
    }};
    public void show(){if(destroyed||running)return;running=true;web.onResume();handler.post(tick);}
    public void hide(){web.evaluateJavascript("window.VerticeMiniPause && window.VerticeMiniPause();",null);running=false;handler.removeCallbacks(tick);ready(false);frame.setVisibility(View.GONE);web.onPause();}
    public void destroy(){if(destroyed)return;hide();destroyed=true;web.removeJavascriptInterface("AndroidMini");web.stopLoading();frame.removeView(web);web.destroy();if(frame.getParent() instanceof ViewGroup)((ViewGroup)frame.getParent()).removeView(frame);VerticeNavigation.reset();}
    private final class Bridge {@JavascriptInterface public void openMap(){activity.runOnUiThread(openMap);}}
}
