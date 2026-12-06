importScripts('roads.js','route-core.js');
const router=new VerticeRouter(self.VERTICE_ROADS);
self.onmessage=function(event){const {id,from,to}=event.data;try{self.postMessage({id,...router.route(from,to)});}catch(error){self.postMessage({id,error:'Falha ao calcular rota'});}};
