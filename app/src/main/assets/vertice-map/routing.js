(function(root){'use strict';
// Preloaded local scripts avoid file:// Worker restrictions in Android WebView.
root.VerticeRouteService=function(callback){
 let next=0,router=null;
 if(typeof root.VerticeRouter==='function'&&Array.isArray(root.VERTICE_ROADS))router=new root.VerticeRouter(root.VERTICE_ROADS);
 return {
  calculate(from,to){const id=++next;setTimeout(()=>{
   if(id!==next)return;
   let result;
   try{result=router?router.route(from,to):{error:'Rede de ruas indisponível. Atualize os arquivos do mapa.'};}
   catch(error){result={error:'Não foi possível calcular a rota.'};}
   if(id===next)callback({id,...result});
  },0);},
  cancel(){next++;}
 };
};
})(typeof window==='undefined'?self:window);
