(()=>{'use strict';
const $=id=>document.getElementById(id),C=SettingsCore;
const groups={graphics:[0,1,2,4,5,7,30],display:[16,19,24],audio:[11,12,13,14,33,34],controls:[3,6,8,9,10,15,18,21,23,25,26,27,28,29,31,32,35],language:[17]};
const titles={graphics:'Gráficos',display:'Tela',audio:'Áudio',controls:'Controles',language:'Idioma'};
const descriptions={graphics:'Encontre o equilíbrio entre visual e desempenho.',display:'Ajuste a imagem e os elementos do jogo.',audio:'Sua cidade com o som do seu jeito.',controls:'Escolha como você joga.',language:'Idioma dos menus e textos originais do GTA.'};
const names={0:'Qualidade visual',1:'Resolução',2:'Distância de visão',3:'Direção dos veículos',5:'Sombras',6:'Modo de mira',7:'Reflexos nos carros',8:'Acelerômetro',9:'Controles de toque',10:'Altura da câmera',11:'Volume dos efeitos',12:'Volume da música',13:'Sintonia automática',14:'Estação de rádio',15:'Inverter câmera vertical',16:'Brilho',17:'Idioma do GTA',19:'HUD original',24:'Legendas',25:'Sensibilidade horizontal do analógico',26:'Sensibilidade vertical do analógico',29:'Vibração',30:'Limitador de quadros',31:'Sensibilidade horizontal da câmera',32:'Sensibilidade vertical da câmera',33:'Áudio HRTF'};
const choices={0:['Baixa','Média','Alta','Muito alta'],3:['Analógico','Botões','Deslizar'],5:['Desligadas','Baixas','Avançadas'],6:['Mira automática','Mira livre'],7:['Desligados','Baixos','Médios','Altos'],8:['Desligado','Baixo','Alto'],9:['Clássico','Adaptativo'],10:['Baixa','Alta'],17:['English','Français','Deutsch','Italiano','Español','Русский','日本語','한국어']};
let rows=[],values={},tab='graphics',timer=0,epoch=0,visible=false,busy=false,confirmAction=null,readyState=false,loadFailure='';
function status(s){$('status').textContent=s;}
function dirty(){return C.diff(rows,values).length;}
function update(){const n=dirty();document.body.classList.toggle('dirty',!!n);$('apply').disabled=busy||!readyState||!n;$('reset').disabled=busy||!readyState||!rows.length;document.querySelectorAll('[data-preset]').forEach(b=>b.disabled=busy||!readyState);$('hud').disabled=busy;if(!busy)status(!readyState?(loadFailure||'Carregando opções reais do GTA…'):(n?n+' alteração(ões) para aplicar.':'Tudo pronto. Suas preferências estão atualizadas.'));}
function set(r,value){values[r.id]=C.clamp(value,r);update();}
function render(){
 $('section-title').textContent=titles[tab];$('description').textContent=descriptions[tab];$('presets').hidden=tab!=='graphics';$('rows').replaceChildren();
 const list=rows.filter(r=>groups[tab].includes(r.id));$('count').textContent=list.length+' opções';$('empty').hidden=!!list.length;
 list.forEach(r=>{const row=document.createElement('div');row.className='setting-row';const label=document.createElement('label');label.textContent=names[r.id]||r.name||r.key;const control=document.createElement('div');control.className='control';const id='option-'+r.id;label.htmlFor=id;
 if(r.kind==='range'){const input=document.createElement('input'),out=document.createElement('output');input.id=id;input.type='range';input.min=r.min;input.max=r.max;input.step=1;input.value=values[r.id];out.textContent=input.value+(r.max===100?'%':'');input.oninput=()=>{set(r,input.value);out.textContent=input.value+(r.max===100?'%':'');row.classList.toggle('changed',values[r.id]!==r.value);};control.append(input,out);}
 else if(r.min===0&&r.max===1&&![6,9,10].includes(r.id)){const b=document.createElement('button');b.id=id;b.className='switch';b.setAttribute('role','switch');b.setAttribute('aria-label',label.textContent);b.setAttribute('aria-checked',values[r.id]===1);b.onclick=()=>{set(r,values[r.id]?0:1);b.setAttribute('aria-checked',values[r.id]===1);row.classList.toggle('changed',values[r.id]!==r.value);};control.append(b);}
 else {const s=document.createElement('select');s.id=id;for(let i=r.min;i<=r.max;i++){const o=document.createElement('option');o.value=i;o.textContent=(choices[r.id]||r.choices||[])[i-r.min]||String(i);s.append(o);}s.value=values[r.id];s.onchange=()=>{set(r,s.value);row.classList.toggle('changed',values[r.id]!==r.value);};control.append(s);}
 row.classList.toggle('changed',values[r.id]!==r.value);row.append(label,control);$('rows').append(row);});
 document.querySelectorAll('[data-tab]').forEach(b=>b.classList.toggle('active',b.dataset.tab===tab));update();
}
function read(){try{return JSON.parse(AndroidSettings.read());}catch(e){return {ready:false,message:'Abra esta tela dentro do jogo com o módulo instalado.'};}}
function show(){clearTimeout(timer);visible=true;busy=false;readyState=false;loadFailure='';epoch++;rows=[];values={};$('rows').replaceChildren();$('loading').hidden=false;$('empty').hidden=true;$('retry').hidden=true;$('loading').classList.remove('failed');$('loading').querySelector('strong').textContent='Carregando suas preferências';update();const token=epoch;let attempts=0;
 const poll=()=>{
 if(!visible||token!==epoch)return;
 const snapshot=read();
 if(snapshot.ready){
  rows=C.normalize(snapshot.rows);values=C.draft(rows);
  if(rows.length){readyState=true;loadFailure='';$('loading').hidden=true;render();return;}
  snapshot.message='O GTA retornou uma tabela sem opções disponíveis.';
 }
 loadFailure=snapshot.message||'Aguardando resposta do módulo.';
 $('load-message').textContent=loadFailure;update();
 if(++attempts<24)timer=setTimeout(poll,250);
 else {
  $('loading').classList.add('failed');
  $('loading').querySelector('strong').textContent='Não foi possível carregar as opções';
  $('load-message').textContent=loadFailure+' Use Tentar novamente ou envie um print desta mensagem.';
  $('retry').hidden=false;
 }
 };poll();
}
function hide(){visible=false;epoch++;clearTimeout(timer);$('confirm').hidden=true;}
function confirm(title,text,action){$('confirm').querySelector('h2').textContent=title;$('confirm').querySelector('p').textContent=text;confirmAction=action;$('confirm').hidden=false;}
function leave(action){if(busy){status('Aguarde a aplicação das configurações.');return;}if(dirty())confirm('Descartar alterações?','Você ainda não aplicou suas alterações. Sair sem salvar?',action);else action();}
document.querySelectorAll('[data-tab]').forEach(b=>b.onclick=()=>{tab=b.dataset.tab;render();});
document.querySelectorAll('[data-preset]').forEach(b=>b.onclick=()=>{if(busy)return;values=C.preset(rows,values,b.dataset.preset);render();});
$('reset').onclick=()=>confirm('Voltar ao padrão?','Os valores originais deste aparelho serão selecionados. Toque em Aplicar para salvar.',()=>{values=C.reset(rows);render();});
$('retry').onclick=show;
$('keep').onclick=()=>{$('confirm').hidden=true;};$('restore').onclick=()=>{$('confirm').hidden=true;if(confirmAction)confirmAction();};
$('close').onclick=()=>leave(()=>AndroidSettings.close());$('hud').onclick=()=>leave(()=>AndroidSettings.editHud());
$('apply').onclick=()=>{if(busy)return;const changes=C.diff(rows,values);if(!changes.length)return;let ticket=0;try{ticket=AndroidSettings.apply(JSON.stringify(changes));}catch(e){}if(!ticket){status('Não foi possível aplicar. Tente novamente.');return;}
 busy=true;document.querySelector('.content').inert=true;update();status('Aplicando no GTA e salvando suas preferências…');const token=epoch;let attempts=0;
 const poll=()=>{if(!visible||token!==epoch)return;const s=read();if(s.ready&&s.operation>=ticket){busy=false;document.querySelector('.content').inert=false;if(s.success){rows=C.normalize(s.rows);values=C.draft(rows);render();}else update();status(s.message||'Concluído.');return;}if(++attempts<40)timer=setTimeout(poll,200);else{busy=false;document.querySelector('.content').inert=false;update();status('O GTA não confirmou a aplicação. Reabra a tela para conferir os valores.');}};timer=setTimeout(poll,100);
};
window.VerticeSettingsShow=()=>{document.querySelector('.content').inert=false;show();};window.VerticeSettingsHide=hide;show();
})();
