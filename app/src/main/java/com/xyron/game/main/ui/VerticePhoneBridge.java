package com.xyron.game.main.ui;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.util.Arrays;



public final class VerticePhoneBridge {
 public interface Command {void accept(String value);}
 public interface NameSource {String get();}
 private final Activity activity;private final WebView web;private final Command send;private final NameSource nick;
 private boolean capturing,previewing;
 public VerticePhoneBridge(Activity a,WebView w,Command send,NameSource nick){activity=a;web=w;this.send=send;this.nick=nick;}
 private String key(){return "phone_monarca_rp_"+nick.get();}
 @JavascriptInterface public String loadStore(){return activity.getSharedPreferences("vertice_phone",0).getString(key(),"{}");}
 @JavascriptInterface public void saveStore(String raw){if(raw==null||raw.length()>500000)return;try{new JSONObject(raw);activity.getSharedPreferences("vertice_phone",0).edit().putString(key(),raw).apply();}catch(Exception ignored){}}
 @JavascriptInterface public String playerName(){return nick.get();}
 @JavascriptInterface public String reply(){return VerticePhoneNative.reply();}
 @JavascriptInterface public boolean request(String command){
  if(!VerticePhoneNative.ready()||command==null||command.length()>143||!command.matches("/vphone (poll|part|feed|like|rides|driver|request|accept|pickup|finish|cancel|imagepart|imageget|discardimage|olxlist|olxpost|olxdel|invget|invuse|invdel|invgive|invstore|hello|cammode|igavatar|bankinfo|bankpix|bankdep|bankwith|bankhist) [0-9]{1,10} [A-Za-z0-9_@.$=+()/\\[\\] -]+"))return false;
  activity.runOnUiThread(()->send.accept(command));return true;
 }
 @JavascriptInterface public String destination(){JSONObject d=VerticeNavigation.getDestination();return d==null?"null":d.toString();}
 @JavascriptInterface public String photos(){
  JSONArray result=new JSONArray();File[] files=photoDir().listFiles((d,n)->n.endsWith(".jpg"));if(files==null)return "[]";
  Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
  try{for(int i=0;i<Math.min(20,files.length);i++){JSONObject item=new JSONObject();item.put("id",files[i].getName());item.put("time",files[i].lastModified());result.put(item);}}catch(Exception ignored){}return result.toString();
 }
 @JavascriptInterface public String photo(String id){
  if(id==null||!id.matches("[0-9]+\\.jpg"))return "";File p=new File(photoDir(),id);if(!p.isFile()||p.length()>2000000)return "";
  try{return "data:image/jpeg;base64,"+Base64.encodeToString(readPhoto(p),Base64.NO_WRAP);}catch(Exception e){return "";}
 }
 private byte[] readPhoto(File p)throws java.io.IOException{try(FileInputStream in=new FileInputStream(p);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);return out.toByteArray();}}
 @JavascriptInterface public String photoForPost(String id){
  if(id==null||!id.matches("[0-9]+\\.jpg"))return "";File file=new File(photoDir(),id);if(!file.isFile()||file.length()>2000000)return "";
  Bitmap original=null;
  try{original=BitmapFactory.decodeFile(file.getAbsolutePath());if(original==null)return "";
   for(int width:new int[]{280,220,176,128}){float ratio=Math.min(1f,(float)width/original.getWidth());Bitmap small=Bitmap.createScaledBitmap(original,Math.max(1,Math.round(original.getWidth()*ratio)),Math.max(1,Math.round(original.getHeight()*ratio)),true);
    try{for(int quality:new int[]{55,40,28,18}){ByteArrayOutputStream out=new ByteArrayOutputStream();small.compress(Bitmap.CompressFormat.JPEG,quality,out);String value=Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);if(value.length()<=15000)return value;}}finally{if(small!=original)small.recycle();}
   }return "";
  }catch(Exception error){return "";}finally{if(original!=null)original.recycle();}
 }
 private File photoDir(){return new File(activity.getFilesDir(),"vertice_phone_photos/"+java.util.UUID.nameUUIDFromBytes(key().getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());}
 private SurfaceView surface(View v){if(v instanceof SurfaceView)return (SurfaceView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){SurfaceView s=surface(g.getChildAt(i));if(s!=null)return s;}}return null;}
 @JavascriptInterface public void preview(){activity.runOnUiThread(()->{
  if(capturing||previewing||Build.VERSION.SDK_INT<26||activity.isFinishing())return;
  SurfaceView view=surface(activity.getWindow().getDecorView());if(view==null||view.getWidth()<2||view.getHeight()<2)return;
  previewing=true;float ratio=Math.min(1f,480f/view.getWidth());Bitmap bitmap=Bitmap.createBitmap(Math.max(1,Math.round(view.getWidth()*ratio)),Math.max(1,Math.round(view.getHeight()*ratio)),Bitmap.Config.ARGB_8888);
  try{PixelCopy.request(view,bitmap,status->{previewing=false;try{if(status==PixelCopy.SUCCESS&&!activity.isFinishing()){ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(Bitmap.CompressFormat.JPEG,65,out);String data="data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);web.evaluateJavascript("window.VerticePhonePreview&&window.VerticePhonePreview("+JSONObject.quote(data)+");",null);}}finally{bitmap.recycle();}},new Handler(Looper.getMainLooper()));}catch(Exception e){previewing=false;bitmap.recycle();}
 });}
 @JavascriptInterface public void takePhoto(){activity.runOnUiThread(()->{
  if(capturing)return;if(Build.VERSION.SDK_INT<26){photoResult("","Este Android nao oferece captura do jogo.");return;}
  SurfaceView view=surface(activity.getWindow().getDecorView());if(view==null||view.getWidth()<2||view.getHeight()<2){photoResult("","A imagem do jogo ainda nao esta pronta.");return;}
  capturing=true;float ratio=Math.min(1f,1280f/view.getWidth());Bitmap bitmap=Bitmap.createBitmap(Math.max(1,Math.round(view.getWidth()*ratio)),Math.max(1,Math.round(view.getHeight()*ratio)),Bitmap.Config.ARGB_8888);
  try{PixelCopy.request(view,bitmap,status->{
   capturing=false;
   if(status!=PixelCopy.SUCCESS){bitmap.recycle();photoResult("","Nao foi possivel capturar a imagem. Tente novamente.");return;}
   String id=Long.toString(System.currentTimeMillis())+".jpg";
   try{File folder=photoDir();if(!folder.exists()&&!folder.mkdirs())throw new java.io.IOException();try(FileOutputStream out=new FileOutputStream(new File(folder,id))){bitmap.compress(Bitmap.CompressFormat.JPEG,92,out);}photoResult(id,"");}
   catch(Exception e){photoResult("","Nao foi possivel salvar a foto.");}finally{bitmap.recycle();}
  },new Handler(Looper.getMainLooper()));}catch(Exception e){capturing=false;bitmap.recycle();photoResult("","Captura indisponivel agora.");}
 });}
 private void photoResult(String id,String error){if(activity.isFinishing())return;web.evaluateJavascript("window.VerticePhonePhoto&&window.VerticePhonePhoto("+JSONObject.quote(id)+","+JSONObject.quote(error)+");",null);}
}
