(function(root){'use strict';
class Heap{constructor(){this.a=[];}push(id,f){const a=this.a;let i=a.length;a.push({id,f});while(i){const p=(i-1)>>1;if(a[p].f<=f)break;a[i]=a[p];i=p;}a[i]={id,f};}pop(){const a=this.a,out=a[0],tail=a.pop();if(a.length){let i=0;while(i*2+1<a.length){let c=i*2+1;if(c+1<a.length&&a[c+1].f<a[c].f)c++;if(a[c].f>=tail.f)break;a[i]=a[c];i=c;}a[i]=tail;}return out;}}
class Router{
 constructor(nodes){this.nodes=nodes;}
 distance(a,b){return Math.hypot(a[0]-b[0],a[1]-b[1],a[2]-b[2]);}
 nearest(p){let best=-1,d=Infinity;for(let i=0;i<this.nodes.length;i++){const n=this.nodes[i],v=Math.hypot(n[0]-p.x,n[1]-p.y,Number.isFinite(p.z)?n[2]-p.z:0);if(v<d){best=i;d=v;}}return {id:best,d};}
 route(from,to){
  if(!from||!to||![from.x,from.y,to.x,to.y].every(Number.isFinite))return {error:'Posição indisponível'};
  const start=this.nearest(from),end=this.nearest(to);if(start.id<0||end.id<0||start.d>300||end.d>300)return {error:'Destino ou jogador longe da rede de ruas'};
  const n=this.nodes,g=new Float64Array(n.length),parent=new Int32Array(n.length),done=new Uint8Array(n.length),heap=new Heap();g.fill(Infinity);parent.fill(-1);g[start.id]=0;heap.push(start.id,this.distance(n[start.id],n[end.id]));
  while(heap.a.length){const u=heap.pop().id;if(done[u])continue;done[u]=1;if(u===end.id)break;for(let k=3;k<n[u].length;k++){const v=n[u][k];if(done[v])continue;const cost=g[u]+this.distance(n[u],n[v]);if(cost<g[v]){g[v]=cost;parent[v]=u;heap.push(v,cost+this.distance(n[v],n[end.id]));}}}
  if(!done[end.id])return {error:'Não há ligação entre essas ruas'};
  const ids=[];for(let i=end.id;i>=0;i=parent[i]){ids.push(i);if(i===start.id)break;}ids.reverse();
  return {ids,points:ids.map(i=>n[i].slice(0,3)),distance:g[end.id]+start.d+end.d,roadDistance:g[end.id],startGap:start.d,endGap:end.d};
 }
}
if(typeof module!=='undefined')module.exports=Router;else root.VerticeRouter=Router;
})(typeof self==='undefined'?globalThis:self);
