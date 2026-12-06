package com.xyron.game.launcher.vertice;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import com.xyron.game.R;
import java.util.List;

public class ProfilesActivity extends Activity {
    private final int[] avatars={R.drawable.vertice_avatar_0,R.drawable.vertice_avatar_1,R.drawable.vertice_avatar_2,
        R.drawable.vertice_avatar_3,R.drawable.vertice_avatar_4,R.drawable.vertice_avatar_5};
    private int dp(float v){return VerticeUi.dp(this,v);}
    private void error(Exception e){Toast.makeText(this,e.getMessage()==null?"Não foi possível salvar.":e.getMessage(),Toast.LENGTH_LONG).show();}
    @Override public void onCreate(Bundle state){super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        try{LocalProfiles.importCurrent(this);}catch(Exception e){error(e);}render();
    }
    private void render(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xFF0B0D12);
        LinearLayout root=VerticeUi.column(this);root.setPadding(dp(22),dp(16),dp(22),dp(16));scroll.addView(root);setContentView(scroll);
        LinearLayout top=new LinearLayout(this);top.setGravity(android.view.Gravity.CENTER_VERTICAL);root.addView(top);
        TextView title=VerticeUi.text(this,"MONARCA • MEUS PERFIS",22);title.setTypeface(null,1);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView close=VerticeUi.button(this,"VOLTAR",false);top.addView(close);close.setOnClickListener(v->finish());
        TextView hint=VerticeUi.text(this,"Nicks salvos neste aparelho. O login da conta continua no servidor; os avatares são ilustrativos.",11);hint.setTextColor(0xFFB7BAC4);hint.setPadding(0,dp(8),0,dp(12));root.addView(hint);
        TextView add=VerticeUi.button(this,"+ NOVO PERFIL",true);root.addView(add);add.setOnClickListener(v->edit(null));
        HorizontalScrollView horizontal=new HorizontalScrollView(this);LinearLayout cards=new LinearLayout(this);horizontal.addView(cards);root.addView(horizontal);
        List<LocalProfiles.Profile> profiles=LocalProfiles.list(this);
        if(profiles.isEmpty()){TextView empty=VerticeUi.text(this,"Adicione seu primeiro personagem pelo nick que usa no jogo.",14);empty.setPadding(0,dp(24),0,0);root.addView(empty);}
        String current=LocalProfiles.currentNickname(this);
        for(LocalProfiles.Profile profile:profiles){
            boolean active=profile.id.equals(LocalProfiles.selected(this)) && profile.nickname.equalsIgnoreCase(current);
            LinearLayout card=VerticeUi.column(this);card.setPadding(dp(10),dp(10),dp(10),dp(10));
            card.setBackground(VerticeUi.background(0xFF171A21,active?0xFFEF2547:0xFF454950));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(174),-2);cp.setMargins(0,dp(14),dp(12),0);cards.addView(card,cp);
            ImageView image=new ImageView(this);image.setImageResource(avatars[profile.avatar]);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setContentDescription("Avatar ilustrativo de "+profile.nickname);card.addView(image,new LinearLayout.LayoutParams(-1,dp(140)));
            TextView nick=VerticeUi.text(this,profile.nickname,16);nick.setMaxLines(2);nick.setPadding(0,dp(10),0,dp(5));card.addView(nick);
            TextView state=VerticeUi.text(this,active?"SELECIONADO":"PERFIL LOCAL",10);state.setTextColor(active?0xFFF32C4F:0xFF9EA3AF);card.addView(state);
            TextView use=VerticeUi.button(this,active?"USAR ESTE PERFIL":"SELECIONAR",true);card.addView(use);
            use.setOnClickListener(v->{try{LocalProfiles.select(this,profile);Toast.makeText(this,"Nick aplicado: "+profile.nickname,Toast.LENGTH_SHORT).show();render();}catch(Exception e){error(e);}});
            TextView edit=VerticeUi.button(this,"EDITAR",false);card.addView(edit);edit.setOnClickListener(v->edit(profile));
            TextView remove=VerticeUi.button(this,"REMOVER",false);card.addView(remove);remove.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Remover perfil local?").setMessage("Isso remove apenas o atalho deste aparelho. A conta no servidor continua existindo.").setNegativeButton("Cancelar",null).setPositiveButton("Remover",(d,w)->{try{LocalProfiles.remove(this,profile.id);render();}catch(Exception e){error(e);}}).show());
        }
    }
    private void edit(LocalProfiles.Profile profile){
        final android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout panel=VerticeUi.column(this);panel.setPadding(dp(22),dp(18),dp(22),dp(18));
        panel.setBackground(VerticeUi.background(0xFF11151E,0xFF343B4C));
        LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);panel.addView(header);
        LinearLayout heading=VerticeUi.column(this);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        TextView eyebrow=VerticeUi.text(this,"SEU PERSONAGEM",9);eyebrow.setTextColor(0xFFF12750);eyebrow.setLetterSpacing(.18f);heading.addView(eyebrow);
        TextView title=VerticeUi.text(this,profile==null?"Criar perfil":"Editar perfil",23);title.setTypeface(null,1);heading.addView(title);
        TextView close=VerticeUi.button(this,"FECHAR",false);close.setTextSize(9);close.setMinHeight(dp(32));header.addView(close);close.setOnClickListener(v->dialog.dismiss());
        LinearLayout body=new LinearLayout(this);body.setOrientation(0);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(18);panel.addView(body,bp);
        LinearLayout portrait=VerticeUi.column(this);portrait.setBackground(VerticeUi.background(0xFF080C12,0xFF303646));portrait.setPadding(dp(5),dp(5),dp(5),dp(9));LinearLayout.LayoutParams portraitParams=new LinearLayout.LayoutParams(dp(142),-2);portraitParams.rightMargin=dp(20);body.addView(portrait,portraitParams);
        ImageView preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setAdjustViewBounds(true);portrait.addView(preview,new LinearLayout.LayoutParams(-1,dp(160)));
        TextView portraitLabel=VerticeUi.text(this,"PRÉVIA DO PERFIL",8);portraitLabel.setGravity(android.view.Gravity.CENTER);portraitLabel.setTextColor(0xFF9EA8BC);portraitLabel.setPadding(0,dp(7),0,0);portrait.addView(portraitLabel);
        LinearLayout form=VerticeUi.column(this);body.addView(form,new LinearLayout.LayoutParams(0,-2,1));
        TextView label=VerticeUi.text(this,"NOME NO JOGO",9);label.setTextColor(0xFFB7C1D4);form.addView(label);
        EditText nickname=new EditText(this);nickname.setSingleLine(true);nickname.setTextColor(Color.WHITE);nickname.setTextSize(14);nickname.setHintTextColor(0xFF68758B);nickname.setHint("Nome_Sobrenome");nickname.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);nickname.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});nickname.setPadding(dp(12),dp(7),dp(12),dp(7));nickname.setBackground(VerticeUi.background(0xFF1B2230,0xFF3A4458));nickname.setText(profile==null?"":profile.nickname);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,dp(42));np.topMargin=dp(6);form.addView(nickname,np);
        TextView choose=VerticeUi.text(this,"ESCOLHA SEU AVATAR",9);choose.setTextColor(0xFFB7C1D4);choose.setPadding(0,dp(15),0,dp(8));form.addView(choose);
        HorizontalScrollView gallery=new HorizontalScrollView(this);gallery.setHorizontalScrollBarEnabled(false);LinearLayout thumbs=new LinearLayout(this);gallery.addView(thumbs);form.addView(gallery);
        final int[] selected={profile==null?0:profile.avatar};final ImageView[] choices=new ImageView[avatars.length];
        for(int i=0;i<avatars.length;i++){final int at=i;ImageView thumb=new ImageView(this);choices[i]=thumb;thumb.setImageResource(avatars[i]);thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);thumb.setPadding(dp(3),dp(3),dp(3),dp(3));thumb.setContentDescription("Selecionar personagem "+(i+1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(54),dp(66));lp.rightMargin=dp(7);thumbs.addView(thumb,lp);thumb.setOnClickListener(v->{selected[0]=at;preview.setImageResource(avatars[at]);for(int k=0;k<choices.length;k++){choices[k].setBackground(VerticeUi.background(0xFF171E2A,k==at?0xFFF12750:0xFF353D4E));choices[k].setSelected(k==at);}});}
        for(int i=0;i<choices.length;i++)choices[i].setBackground(VerticeUi.background(0xFF171E2A,i==selected[0]?0xFFF12750:0xFF353D4E));preview.setImageResource(avatars[selected[0]]);
        TextView help=VerticeUi.text(this,"O avatar é ilustrativo. A skin do jogo continua a mesma.",10);help.setTextColor(0xFF8E9AB1);help.setPadding(0,dp(10),0,0);form.addView(help);
        LinearLayout actions=new LinearLayout(this);actions.setGravity(android.view.Gravity.END);LinearLayout.LayoutParams ac=new LinearLayout.LayoutParams(-1,-2);ac.topMargin=dp(16);panel.addView(actions,ac);
        TextView cancel=VerticeUi.button(this,"CANCELAR",false);LinearLayout.LayoutParams cb=new LinearLayout.LayoutParams(dp(108),dp(38));cb.rightMargin=dp(8);actions.addView(cancel,cb);cancel.setOnClickListener(v->dialog.dismiss());
        TextView save=VerticeUi.button(this,"SALVAR PERFIL",true);actions.addView(save,new LinearLayout.LayoutParams(dp(142),dp(38)));save.setOnClickListener(v->{try{LocalProfiles.save(this,profile==null?null:profile.id,nickname.getText().toString(),selected[0]);dialog.dismiss();render();}catch(Exception error){nickname.setError(error.getMessage());nickname.requestFocus();}});
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(panel);dialog.setContentView(scroll);dialog.show();
        android.view.Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawableResource(android.R.color.transparent);int width=Math.min(dp(650),Math.round(getResources().getDisplayMetrics().widthPixels*.92f));int height=Math.min(dp(355),Math.round(getResources().getDisplayMetrics().heightPixels*.90f));window.setLayout(width,height);window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.68f);}
    }
}
