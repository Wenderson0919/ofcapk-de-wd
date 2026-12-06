package com.xyron.game.main.ui;
import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public final class VerticeSettingsOverlay {
    private static final String PAGE="file:///android_asset/vertice-settings/index.html";
    private final Activity activity;
    private final Runnable editHud;
    private FrameLayout layer;
    private WebView web;
    private boolean visible,destroyed;
    public VerticeSettingsOverlay(Activity activity,Runnable editHud){this.activity=activity;this.editHud=editHud;}
    @SuppressWarnings("deprecation")
    private void create(){
        layer=new FrameLayout(activity);layer.setClickable(true);layer.setFocusable(true);layer.setBackgroundColor(0xA807080C);
        web=new WebView(activity);web.setBackgroundColor(Color.TRANSPARENT);web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.getSettings().setJavaScriptEnabled(true);web.getSettings().setAllowFileAccess(true);web.getSettings().setAllowContentAccess(false);
        web.getSettings().setAllowUniversalAccessFromFileURLs(false);web.getSettings().setAllowFileAccessFromFileURLs(false);web.getSettings().setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());web.addJavascriptInterface(new Bridge(),"AndroidSettings");
        web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,String url){return !PAGE.equals(url);}});
        layer.addView(web,new FrameLayout.LayoutParams(-1,-1));activity.addContentView(layer,new ViewGroup.LayoutParams(-1,-1));web.loadUrl(PAGE);
    }
    public void show(){if(destroyed)return;if(layer==null)create();visible=true;layer.setVisibility(View.VISIBLE);layer.bringToFront();web.onResume();web.evaluateJavascript("window.VerticeSettingsShow && window.VerticeSettingsShow();",null);}
    public boolean isVisible(){return visible&&!destroyed;}
    public void hide(){visible=false;if(layer!=null)layer.setVisibility(View.GONE);if(web!=null){web.evaluateJavascript("window.VerticeSettingsHide && window.VerticeSettingsHide();",null);web.onPause();}}
    public void destroy(){if(destroyed)return;hide();destroyed=true;if(web!=null){web.removeJavascriptInterface("AndroidSettings");web.stopLoading();layer.removeView(web);web.destroy();web=null;}if(layer!=null&&layer.getParent() instanceof ViewGroup)((ViewGroup)layer.getParent()).removeView(layer);layer=null;}
    private final class Bridge {
        @JavascriptInterface public String read(){return VerticeSettingsBridge.read();}
        @JavascriptInterface public int apply(String raw){return VerticeSettingsBridge.apply(raw);}
        @JavascriptInterface public void close(){activity.runOnUiThread(()->hide());}
        @JavascriptInterface public void editHud(){activity.runOnUiThread(()->{hide();editHud.run();});}
    }
}
