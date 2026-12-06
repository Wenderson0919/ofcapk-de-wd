package com.xyron.game.main.ui;
import org.json.JSONArray;
import org.json.JSONObject;
public final class VerticeSettingsBridge {
    private static boolean loaded;
    private VerticeSettingsBridge(){}
    private static synchronized void load(){if(!loaded){System.loadLibrary("VerticeGPS");loaded=true;}}
    private static native String nativeRead();
    private static native int nativeApply(int[] ids,int[] values);
    public static String read(){try{load();return nativeRead();}catch(UnsatisfiedLinkError|SecurityException e){return "{\"ready\":false,\"message\":\"Instale o módulo de configurações desta atualização.\"}";}}
    public static int apply(String raw){
        if(raw==null||raw.length()>12000)return 0;
        try{load();JSONArray rows=new JSONArray(raw);if(rows.length()<1||rows.length()>34)return 0;
            int[] ids=new int[rows.length()],values=new int[rows.length()];boolean[] seen=new boolean[37];
            for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);ids[i]=row.getInt("id");values[i]=row.getInt("value");if(ids[i]<0||ids[i]>=37||seen[ids[i]]||values[i]<0||values[i]>1000)return 0;seen[ids[i]]=true;}
            return nativeApply(ids,values);
        }catch(Exception|UnsatisfiedLinkError e){return 0;}
    }
}
