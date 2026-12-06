package com.xyron.game.launcher.vertice;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.view.*;
import android.widget.*;
import com.xyron.game.R;
import java.util.ArrayList;

public final class HudEditor {
    private HudEditor() {}
    private static final int[] IDS={R.id.hud_money_row,R.id.hud_left_panel,R.id.WeaponShowLayout,R.id.btn_0,R.id.btn_1,R.id.btn_2,R.id.btn_weapon_wheel,R.id.hud_y,R.id.hud_f};
    private static final String[] NAMES={"Dinheiro","Vida e colete","Arma e munição","Atalho de teclas","Interações","Motor","Armas","Tecla Y","Tecla F"};
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("vertice_hud_layout",Context.MODE_PRIVATE);}
    public static void requestEdit(Context c){prefs(c).edit().putBoolean("edit_next",true).apply();}
    public static void cancelRequest(Context c){prefs(c).edit().putBoolean("edit_next",false).apply();}
    public static boolean editing(ViewGroup root){return root.getTag(R.id.vertice_hud_editor_tag)!=null;}
    private static void move(View v,float x,float y,ViewGroup root){
        float width=v.getWidth()*v.getScaleX(),height=v.getHeight()*v.getScaleY();
        v.setTranslationX(HudGeometry.position(x,width,root.getWidth())-v.getLeft());
        v.setTranslationY(HudGeometry.position(y,height,root.getHeight())-v.getTop());
    }
    public static void apply(Activity activity,ViewGroup root){
        if(root==null||editing(root))return;
        root.post(()->{
            if(activity.isFinishing()||activity.isDestroyed()||editing(root)||root.getVisibility()!=View.VISIBLE)return;
            if(root.getWidth()==0||root.getHeight()==0){root.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int oright,int ob){if(root.getWidth()>0&&root.getHeight()>0){root.removeOnLayoutChangeListener(this);apply(activity,root);}}});return;}
            SharedPreferences p=prefs(activity);
            for(int id:IDS){View v=root.findViewById(id);if(v==null)continue;
                if(v.getTag(R.id.vertice_hud_default_tag)==null)v.setTag(R.id.vertice_hud_default_tag,new Snapshot(v));
                String key="view_"+activity.getResources().getResourceEntryName(id);
                if(!p.contains(key+"_scale"))continue;
                v.setPivotX(0);v.setPivotY(0);float scale=HudGeometry.scale(p.getFloat(key+"_scale",1));v.setScaleX(scale);v.setScaleY(scale);v.setAlpha(HudGeometry.alpha(p.getFloat(key+"_alpha",1)));
                move(v,p.getFloat(key+"_x",0)*root.getWidth(),p.getFloat(key+"_y",0)*root.getHeight(),root);
            }
            if(p.getBoolean("edit_next",false)){
                p.edit().putBoolean("edit_next",false).apply();new Session(activity,root).open();
            }
        });
    }
    private static final class Snapshot{
        final float x,y,sx,sy,alpha,px,py;
        Snapshot(View v){x=v.getTranslationX();y=v.getTranslationY();sx=v.getScaleX();sy=v.getScaleY();alpha=v.getAlpha();px=v.getPivotX();py=v.getPivotY();}
        void restore(View v){v.setPivotX(px);v.setPivotY(py);v.setTranslationX(x);v.setTranslationY(y);v.setScaleX(sx);v.setScaleY(sy);v.setAlpha(alpha);}
    }
    public static void close(ViewGroup root){
        if(root!=null && root.getTag(R.id.vertice_hud_editor_tag) instanceof Session)((Session)root.getTag(R.id.vertice_hud_editor_tag)).finish(false);
    }
    private static final class Session{
        final Activity activity;final ViewGroup root;final ArrayList<View> views=new ArrayList<>();final ArrayList<String> labels=new ArrayList<>();final ArrayList<Snapshot> before=new ArrayList<>();
        FrameLayout layer;View selection;LinearLayout panel;ScrollView controlsScroll;Spinner picker;SeekBar size,opacity;TextView caption;int current;boolean controls;boolean reset;float downX,downY,startX,startY;boolean dragging;
        Session(Activity a,ViewGroup r){activity=a;root=r;}
        int dp(float value){return VerticeUi.dp(activity,value);}
        void open(){
            for(int i=0;i<IDS.length;i++){View v=root.findViewById(IDS[i]);if(v!=null&&v.getVisibility()==View.VISIBLE&&v.getWidth()>0){views.add(v);labels.add(NAMES[i]);before.add(new Snapshot(v));}}
            if(views.isEmpty()){Toast.makeText(activity,"Aguarde o HUD aparecer e tente novamente.",Toast.LENGTH_LONG).show();return;}
            root.setTag(R.id.vertice_hud_editor_tag,this);
            layer=new FrameLayout(activity);layer.setBackgroundColor(0x22000000);layer.setClickable(true);layer.setFocusableInTouchMode(true);
            root.addView(layer,new ViewGroup.LayoutParams(-1,-1));layer.bringToFront();layer.requestFocus();
            selection=new View(activity);selection.setBackground(VerticeUi.background(0x15EE2043,0xFFFF3157));layer.addView(selection,new FrameLayout.LayoutParams(1,1));
            panel=VerticeUi.column(activity);panel.setPadding(dp(12),dp(8),dp(12),dp(8));panel.setBackground(VerticeUi.background(0xF20D1016,0xFF555963));
            ScrollView panelScroll=new ScrollView(activity);controlsScroll=panelScroll;panelScroll.addView(panel);FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(dp(250),-1,Gravity.END|Gravity.TOP);pp.setMargins(0,dp(8),dp(8),dp(8));layer.addView(panelScroll,pp);
            caption=VerticeUi.text(activity,"EDITAR HUD • arraste os elementos",13);panel.addView(caption);
            TextView note=VerticeUi.text(activity,"Mapa e controles do jogo mantêm o padrão.",10);note.setTextColor(0xFFB7BAC4);panel.addView(note);
            picker=new Spinner(activity);picker.setPopupBackgroundDrawable(VerticeUi.background(0xFF25272E,0xFF555963));
            ArrayAdapter<String> adapter=new ArrayAdapter<String>(activity,android.R.layout.simple_spinner_item,labels){
                @Override public View getView(int p,View c,ViewGroup g){TextView v=(TextView)super.getView(p,c,g);v.setTextColor(0xFFFFFFFF);return v;}
                @Override public View getDropDownView(int p,View c,ViewGroup g){TextView v=(TextView)super.getDropDownView(p,c,g);v.setTextColor(0xFFFFFFFF);return v;}
            };adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);picker.setAdapter(adapter);panel.addView(picker);
            panel.addView(VerticeUi.text(activity,"Tamanho",11));size=new SeekBar(activity);size.setMax(100);panel.addView(size);
            panel.addView(VerticeUi.text(activity,"Visibilidade",11));opacity=new SeekBar(activity);opacity.setMax(70);panel.addView(opacity);
            size.setOnSeekBarChangeListener(listener(true));opacity.setOnSeekBarChangeListener(listener(false));
            picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int position,long id){current=position;sync();}});
            LinearLayout actions=new LinearLayout(activity);panel.addView(actions);TextView save=VerticeUi.button(activity,"SALVAR",true),cancel=VerticeUi.button(activity,"CANCELAR",false);actions.addView(save,new LinearLayout.LayoutParams(0,-2,1));actions.addView(cancel,new LinearLayout.LayoutParams(0,-2,1));save.setOnClickListener(v->finish(true));cancel.setOnClickListener(v->finish(false));
            TextView defaults=VerticeUi.button(activity,"RESTAURAR PADRÃO",false);panel.addView(defaults);defaults.setOnClickListener(v->{for(View target:views){Object tag=target.getTag(R.id.vertice_hud_default_tag);if(tag instanceof Snapshot)((Snapshot)tag).restore(target);}reset=true;sync();});
            layer.setOnKeyListener((v,key,event)->{if(key==KeyEvent.KEYCODE_BACK&&event.getAction()==KeyEvent.ACTION_UP){finish(false);return true;}return false;});
            layer.setOnTouchListener((v,event)->touch(event));layer.post(this::sync);
        }
        SeekBar.OnSeekBarChangeListener listener(boolean scaling){return new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int progress,boolean user){if(!user||controls)return;View target=views.get(current);float x=target.getLeft()+target.getTranslationX(),y=target.getTop()+target.getTranslationY();if(scaling){target.setPivotX(0);target.setPivotY(0);float s=HudGeometry.scale(.6f+progress/100f);target.setScaleX(s);target.setScaleY(s);move(target,x,y,root);}else target.setAlpha(HudGeometry.alpha(.3f+progress/100f));reset=false;outline();}};}
        void sync(){if(layer==null||views.isEmpty())return;controls=true;View target=views.get(current);size.setProgress(Math.round((target.getScaleX()-.6f)*100));opacity.setProgress(Math.round((target.getAlpha()-.3f)*100));controls=false;outline();}
        void outline(){if(layer==null)return;View v=views.get(current);FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)selection.getLayoutParams();p.width=Math.max(1,Math.round(v.getWidth()*v.getScaleX()));p.height=Math.max(1,Math.round(v.getHeight()*v.getScaleY()));p.leftMargin=Math.round(v.getLeft()+v.getTranslationX());p.topMargin=Math.round(v.getTop()+v.getTranslationY());selection.setLayoutParams(p); if(controlsScroll!=null){FrameLayout.LayoutParams cp=(FrameLayout.LayoutParams)controlsScroll.getLayoutParams();cp.gravity=(p.leftMargin+p.width/2f>root.getWidth()/2f?Gravity.START:Gravity.END)|Gravity.TOP;controlsScroll.setLayoutParams(cp);}caption.setText("EDITAR HUD • "+labels.get(current));}
        boolean touch(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){dragging=false;
                for(int i=views.size()-1;i>=0;i--){View v=views.get(i);float x=v.getLeft()+v.getTranslationX(),y=v.getTop()+v.getTranslationY();if(e.getX()>=x&&e.getX()<=x+v.getWidth()*v.getScaleX()&&e.getY()>=y&&e.getY()<=y+v.getHeight()*v.getScaleY()){current=i;picker.setSelection(i);sync();dragging=true;downX=e.getX();downY=e.getY();startX=x;startY=y;break;}}
                return true;
            }
            if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&dragging){move(views.get(current),startX+e.getX()-downX,startY+e.getY()-downY,root);reset=false;outline();return true;}
            if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){dragging=false;return true;}return true;
        }
        void finish(boolean save){if(layer==null)return;
            if(save){SharedPreferences.Editor editor=prefs(activity).edit();if(reset)editor.clear();else for(View v:views){String key="view_"+activity.getResources().getResourceEntryName(v.getId());editor.putFloat(key+"_scale",HudGeometry.scale(v.getScaleX())).putFloat(key+"_alpha",HudGeometry.alpha(v.getAlpha())).putFloat(key+"_x",(v.getLeft()+v.getTranslationX())/Math.max(1,root.getWidth())).putFloat(key+"_y",(v.getTop()+v.getTranslationY())/Math.max(1,root.getHeight()));}if(!editor.commit()){Toast.makeText(activity,"Não foi possível salvar o HUD.",Toast.LENGTH_LONG).show();return;}}
            else for(int i=0;i<views.size();i++)before.get(i).restore(views.get(i));
            root.removeView(layer);layer=null;root.setTag(R.id.vertice_hud_editor_tag,null);Toast.makeText(activity,save?"HUD salvo neste aparelho.":"Alterações descartadas.",Toast.LENGTH_SHORT).show();
        }
    }
}
