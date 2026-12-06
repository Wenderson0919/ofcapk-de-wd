package com.xyron.game.launcher.fragments;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.fragment.app.Fragment;
import com.xyron.game.R;
import com.xyron.game.launcher.MainActivity;
import com.xyron.game.launcher.vertice.ProfilesActivity;
import com.xyron.game.launcher.util.GameDataVerifier;

public class ServersFragment extends Fragment {
 private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 private TextView text(String value,int size,int color){TextView t=new TextView(requireContext());t.setText(value);t.setTextColor(color);t.setTextSize(size);return t;}
 private TextView button(String label,Runnable action){TextView b=text(label,10,Color.WHITE);b.setGravity(Gravity.CENTER);b.setTypeface(null,Typeface.BOLD);b.setBackgroundResource(R.drawable.vertice_chat_send_v2);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(36));lp.topMargin=dp(14);b.setLayoutParams(lp);b.setOnClickListener(v->action.run());return b;}
 private LinearLayout card(LinearLayout row,String title,String sub){LinearLayout c=new LinearLayout(requireContext());c.setOrientation(1);c.setPadding(dp(18),dp(17),dp(18),dp(17));c.setBackgroundResource(R.drawable.vertice_central_card);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(5),0,dp(5),0);c.setLayoutParams(lp);TextView h=text(title,17,Color.WHITE);h.setTypeface(null,Typeface.BOLD);c.addView(h);TextView d=text(sub,10,0xFFABB3C4);d.setPadding(0,dp(9),0,0);d.setMinHeight(dp(47));c.addView(d);row.addView(c);return c;}
 @Override public View onCreateView(LayoutInflater inflater,ViewGroup parent,Bundle state){
  ScrollView scroll=new ScrollView(requireContext());scroll.setFillViewport(true);LinearLayout content=new LinearLayout(requireContext());content.setOrientation(1);content.setPadding(dp(24),dp(65),dp(24),dp(22));scroll.addView(content);
  TextView tag=text("TUDO O QUE VOCÊ PRECISA",9,0xFFF12750);tag.setLetterSpacing(.16f);content.addView(tag);TextView title=text("Central Monarca",28,Color.WHITE);title.setTypeface(null,Typeface.BOLD);content.addView(title);TextView sub=text("Prepare seu personagem e entre na cidade.",12,0xFFB5BDCD);sub.setPadding(0,dp(5),0,dp(20));content.addView(sub);
  LinearLayout row=new LinearLayout(requireContext());row.setOrientation(0);content.addView(row);
  LinearLayout profiles=card(row,"Seus personagens","Escolha seu perfil sem digitar o nick de novo.");profiles.addView(button("ABRIR PERFIS",()->startActivity(new Intent(requireContext(),ProfilesActivity.class))));
  LinearLayout files=card(row,"Arquivos do jogo","Confira se a data está completa antes de jogar.");TextView status=text("Pronto para verificar",10,0xFFB5BDCD);files.addView(status);TextView verify=button("VERIFICAR DATA",()->{});files.addView(verify);verify.setOnClickListener(v->{verify.setEnabled(false);status.setText("Verificando arquivos…");android.content.Context app=requireContext().getApplicationContext();new Thread(()->{boolean ready=GameDataVerifier.hasRequiredGameData(app);android.os.Handler h=new android.os.Handler(android.os.Looper.getMainLooper());h.post(()->{if(getView()!=null){status.setText(ready?"Arquivos essenciais encontrados.":"Faltam arquivos. Use Baixar dados no início.");status.setTextColor(ready?0xFF66DDAA:0xFFFFC178);verify.setEnabled(true);}});},"vertice-check").start();});
  LinearLayout guide=card(row,"Guia da cidade","Leia as regras e use os recursos do APK.");guide.addView(button("LER REGRAS",()->{Dialog d=new Dialog(requireContext());View view=LayoutInflater.from(requireContext()).inflate(R.layout.dialog_maresia_rules,null,false);view.findViewById(R.id.rules_close_button).setOnClickListener(v->d.dismiss());d.setContentView(view);d.show();if(d.getWindow()!=null){d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);d.getWindow().setLayout(-1,-2);}}));
  LinearLayout foot=new LinearLayout(requireContext());foot.setOrientation(0);foot.setGravity(Gravity.CENTER_VERTICAL);foot.setPadding(dp(6),dp(14),dp(6),0);content.addView(foot);TextView hint=text("Precisa de ajuda? Fale com a comunidade.",11,0xFFB5BDCD);foot.addView(hint,new LinearLayout.LayoutParams(0,-2,1));TextView discord=button("DISCORD",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://discord.gg/WqSzMmj3Vx")));}catch(android.content.ActivityNotFoundException e){Toast.makeText(requireContext(),"Nenhum navegador disponível.",Toast.LENGTH_SHORT).show();}});discord.setLayoutParams(new LinearLayout.LayoutParams(dp(112),dp(34)));foot.addView(discord);
  return scroll;
 }
}
