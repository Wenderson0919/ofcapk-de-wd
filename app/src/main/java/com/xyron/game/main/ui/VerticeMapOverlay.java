package com.xyron.game.main.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.HashSet;

public final class VerticeMapOverlay {
    public interface PositionSource { float[] get(); }
    private static final String PAGE="file:///android_asset/vertice-map/index.html";
    private final Activity activity;
    private final PositionSource source;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private FrameLayout layer;
    private WebView web;
    private boolean visible,loaded,destroyed;
    public VerticeMapOverlay(Activity activity,PositionSource source){this.activity=activity;this.source=source;}
    private final Runnable tick=new Runnable(){@Override public void run(){
        if(!visible||destroyed||activity.isFinishing()||activity.isDestroyed())return;
        if(loaded){
            String payload="null";
            try{
                float[] p=source.get();
                VerticeNavigation.updateCheckpoint(p);
                if(p!=null&&p.length>=2&&!Float.isNaN(p[0])&&!Float.isNaN(p[1])&&!Float.isInfinite(p[0])&&!Float.isInfinite(p[1])&&Math.abs(p[0])<=3000&&Math.abs(p[1])<=3000){
                    JSONObject j=new JSONObject();j.put("x",p[0]);j.put("y",p[1]);
                    if(p.length>=3&&!Float.isNaN(p[2])&&!Float.isInfinite(p[2]))j.put("z",p[2]);
                    payload=j.toString();
                }
            }catch(Exception|UnsatisfiedLinkError error){android.util.Log.w("VerticeMap","Posicao nativa indisponivel",error);}
            web.evaluateJavascript("window.VerticeMapPosition && window.VerticeMapPosition("+payload+");",null);
            JSONObject destination=VerticeNavigation.getDestination();
            web.evaluateJavascript("window.VerticeMapDestination && window.VerticeMapDestination("+(destination==null?"null":destination.toString())+");",null);
        }
        handler.postDelayed(this,1000);
    }};
    @SuppressWarnings("deprecation")
    private void create(){
        layer=new FrameLayout(activity);layer.setClickable(true);layer.setFocusable(true);layer.setBackgroundColor(0x66070A10);
        web=new WebView(activity);web.setBackgroundColor(Color.TRANSPARENT);web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(false);
        web.getSettings().setAllowFileAccess(true);web.getSettings().setAllowContentAccess(false);
        web.getSettings().setAllowFileAccessFromFileURLs(false);web.getSettings().setAllowUniversalAccessFromFileURLs(false);
        web.getSettings().setSupportMultipleWindows(false);web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(),"AndroidMap");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,String url){return url==null||!url.startsWith(PAGE);}
            @Override public void onPageFinished(WebView v,String url){if(PAGE.equals(url)){loaded=true;handler.removeCallbacks(tick);if(visible)handler.post(tick);}}
        });
        layer.addView(web,new FrameLayout.LayoutParams(-1,-1));
        activity.addContentView(layer,new ViewGroup.LayoutParams(-1,-1));web.loadUrl(PAGE);
    }
    public void show(){if(destroyed)return;if(layer==null)create();visible=true;layer.setVisibility(View.VISIBLE);layer.bringToFront();web.onResume();handler.removeCallbacks(tick);handler.post(tick);}
    public boolean isVisible(){return visible&&!destroyed;}
    public void hide(){visible=false;handler.removeCallbacks(tick);if(layer!=null)layer.setVisibility(View.GONE);if(web!=null)web.onPause();}
    public void destroy(){if(destroyed)return;hide();destroyed=true;
        if(web!=null){web.removeJavascriptInterface("AndroidMap");web.stopLoading();layer.removeView(web);web.destroy();web=null;}
        if(layer!=null&&layer.getParent() instanceof ViewGroup)((ViewGroup)layer.getParent()).removeView(layer);layer=null;
    }
    private final class Bridge {
        @JavascriptInterface public void navigate(double x,double y,double z,String name){
            if(Double.isNaN(x)||Double.isInfinite(x)||Double.isNaN(y)||Double.isInfinite(y)||Double.isNaN(z)||Double.isInfinite(z)||Math.abs(x)>3000||Math.abs(y)>3000||z< -100||z>2000)return;
            activity.runOnUiThread(()->{
                VerticeNavigation.setDestination(x,y,z,name);
                boolean offeredTeleport=VerticePhoneNative.markMap(x,y,z);
                hide();
                if(!offeredTeleport)android.widget.Toast.makeText(activity,"GPS marcado, mas não foi possível avisar o servidor. Tente marcar novamente.",android.widget.Toast.LENGTH_LONG).show();
            });
        }
        @JavascriptInterface public void cancelRoute(){activity.runOnUiThread(()->VerticeNavigation.clear());}
        @JavascriptInterface public void close(){activity.runOnUiThread(()->hide());}
        @JavascriptInterface public String getLocations(){return activity.getSharedPreferences("vertice_map",0).getString("locations","[]");}
        @JavascriptInterface public boolean saveLocations(String raw){
            if(destroyed||raw==null||raw.length()>40000)return false;
            try{
                JSONArray array=new JSONArray(raw);if(array.length()>100)return false;
                JSONArray clean=new JSONArray();HashSet<String> ids=new HashSet<>();
                for(int i=0;i<array.length();i++){
                    JSONObject p=array.getJSONObject(i);String id=p.getString("id"),name=p.getString("name").trim();
                    double x=p.getDouble("x"),y=p.getDouble("y");
                    if(id.isEmpty()||id.length()>80||!ids.add(id)||name.isEmpty()||name.length()>48||Double.isNaN(x)||Double.isNaN(y)||Double.isInfinite(x)||Double.isInfinite(y)||Math.abs(x)>3000||Math.abs(y)>3000)return false;
                    JSONObject item=new JSONObject();item.put("id",id);item.put("name",name);item.put("x",x);item.put("y",y);clean.put(item);
                }
                return activity.getSharedPreferences("vertice_map",0).edit().putString("locations",clean.toString()).commit();
            }catch(Exception error){return false;}
        }
    }
}
