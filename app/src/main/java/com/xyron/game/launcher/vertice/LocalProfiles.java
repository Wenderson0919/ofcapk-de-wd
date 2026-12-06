package com.xyron.game.launcher.vertice;

import android.content.Context;
import android.content.SharedPreferences;
import org.ini4j.Wini;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class LocalProfiles {
    private LocalProfiles() {}
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("vertice_local_profiles", Context.MODE_PRIVATE);
    }
    public static final class Profile {
        public final String id, nickname;
        public final int avatar;
        public Profile(String id, String nickname, int avatar) {
            this.id=id; this.nickname=nickname; this.avatar=ProfileRules.avatar(avatar);
        }
    }
    public static List<Profile> list(Context c) {
        List<Profile> result=new ArrayList<>();
        try {
            JSONArray array=new JSONArray(prefs(c).getString("profiles", "[]"));
            for(int i=0;i<array.length() && result.size()<ProfileRules.LIMIT;i++) {
                JSONObject j=array.getJSONObject(i);
                String nickname=j.optString("nickname");
                if(ProfileRules.validNickname(nickname)) result.add(new Profile(j.getString("id"),nickname,j.optInt("avatar")));
            }
        } catch(Exception error) { android.util.Log.e("VerticeProfiles","Falha ao ler perfis",error); }
        return result;
    }
    private static void persist(Context c,List<Profile> profiles,String selected) throws Exception {
        JSONArray array=new JSONArray();
        for(Profile p:profiles) {
            JSONObject j=new JSONObject();j.put("id",p.id);j.put("nickname",p.nickname);j.put("avatar",p.avatar);array.put(j);
        }
        if(!prefs(c).edit().putString("profiles",array.toString()).putString("selected",selected).commit())
            throw new java.io.IOException("Não foi possível salvar os perfis.");
    }
    public static String selected(Context c) { return prefs(c).getString("selected", ""); }
    public static String currentNickname(Context c) {
        try {
            File dir=c.getExternalFilesDir(null); if(dir==null)return "";
            File file=new File(dir,"SAMP/settings.ini"); if(!file.isFile())return "";
            String name=new Wini(file).get("client","name");return name==null?"":name.trim();
        } catch(Exception e) { return ""; }
    }
    public static void select(Context c,Profile profile) throws Exception {
        File dir=c.getExternalFilesDir(null);
        if(dir==null)throw new java.io.IOException("Armazenamento indisponível.");
        File file=new File(dir,"SAMP/settings.ini");File parent=file.getParentFile();
        if(!parent.isDirectory() && !parent.mkdirs())throw new java.io.IOException("Não foi possível preparar os arquivos.");
        if(!file.exists() && !file.createNewFile())throw new java.io.IOException("Não foi possível criar as configurações.");
        Wini ini=new Wini(file);ini.put("client","name",profile.nickname);ini.store();
        if(!prefs(c).edit().putString("selected",profile.id).commit())
            throw new java.io.IOException("O nick foi aplicado, mas não foi possível marcar o perfil selecionado.");
    }
    public static Profile save(Context c,String id,String nickname,int avatar) throws Exception {
        nickname=nickname.trim();
        if(!ProfileRules.validNickname(nickname))throw new IllegalArgumentException("Use de 3 a 24 letras, números ou _, começando por uma letra.");
        List<Profile> profiles=list(c);int index=-1;
        for(int i=0;i<profiles.size();i++) {
            Profile p=profiles.get(i);if(p.id.equals(id))index=i;
            else if(p.nickname.equalsIgnoreCase(nickname))throw new IllegalArgumentException("Esse nick já está salvo.");
        }
        if(index<0 && profiles.size()>=ProfileRules.LIMIT)throw new IllegalArgumentException("Limite de 12 perfis neste aparelho.");
        Profile profile=new Profile(index<0?UUID.randomUUID().toString():id,nickname,avatar);
        if(index<0)profiles.add(profile);else profiles.set(index,profile);
        persist(c,profiles,selected(c));
        // Editing the active profile also updates the nick used by the game.
        if(profile.id.equals(selected(c)))select(c,profile);
        return profile;
    }
    public static void remove(Context c,String id) throws Exception {
        List<Profile> profiles=list(c);
        for(int i=profiles.size()-1;i>=0;i--)if(profiles.get(i).id.equals(id))profiles.remove(i);
        // Removal is local only: the game's last nick and the server account are retained.
        persist(c,profiles,id.equals(selected(c))?"":selected(c));
    }
    public static void importCurrent(Context c) throws Exception {
        String name=currentNickname(c);if(!ProfileRules.validNickname(name))return;
        for(Profile p:list(c))if(p.nickname.equalsIgnoreCase(name))return;
        if(list(c).size()<ProfileRules.LIMIT)save(c,null,name,0);
    }
}
