package com.xyron.game.main.ui;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import java.util.IdentityHashMap;
import java.util.Map;
public final class VerticeDealershipHud {
 private final ViewGroup root;private final int moneyId;private final Runnable opened,closed;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final IdentityHashMap<View,Integer> previous=new IdentityHashMap<>();
 private boolean running,active;
 public VerticeDealershipHud(ViewGroup root,int moneyId,Runnable opened,Runnable closed){this.root=root;this.moneyId=moneyId;this.opened=opened;this.closed=closed;}
 private final Runnable tick=new Runnable(){@Override public void run(){if(!running)return;boolean next=VerticeDealershipBridge.isOpen();if(next!=active){active=next;if(active)opened.run();else restore();}enforce();handler.postDelayed(this,100);}};
 public void enforce(){if(!active)return;for(int i=0;i<root.getChildCount();i++){View child=root.getChildAt(i);if(child.getId()==moneyId)continue;if(!previous.containsKey(child))previous.put(child,child.getVisibility());child.setVisibility(View.INVISIBLE);}}
 private void restore(){for(Map.Entry<View,Integer> entry:previous.entrySet())if(entry.getKey().getParent()==root)entry.getKey().setVisibility(entry.getValue());previous.clear();closed.run();}
 public void start(){if(running)return;running=true;handler.post(tick);}
 public void stop(){running=false;handler.removeCallbacks(tick);if(active){active=false;restore();}}
}
