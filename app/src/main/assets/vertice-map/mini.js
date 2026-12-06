(function(){'use strict';
const canvas=document.getElementById('mini'),ctx=canvas.getContext('2d'),map=new Image(),motion=new VerticeMiniMotion();
const compass=document.getElementById('compass'),name=document.getElementById('name'),distance=document.getElementById('distance');
const raster=document.createElement('canvas');raster.width=raster.height=1536;let rasterReady=false;
let state=null,route=null,last=null,key='',width=120,height=86,ratio=1,animation=0,previousTime=0,active=false;
const service=new VerticeRouteService(result=>{route=result;labels();schedule();});
function xy(x,y){const scale=width/1000;return [width*.5+(x-motion.x)*scale,height*.53-(y-motion.y)*scale];}
function schedule(){if(active&&!animation)animation=requestAnimationFrame(frame);}
function frame(now){animation=0;if(!active)return;const dt=previousTime?now-previousTime:16;previousTime=now;const moving=motion.step(dt);draw();if(moving)schedule();else previousTime=0;}
function labels(){const d=state&&state.destination;name.textContent=d?(d.name||'Destino'):'Mapa da cidade';distance.textContent=!d?'GPS':route?(route.error?'Destino marcado':route.distance<1000?Math.round(route.distance)+' m':(route.distance/1000).toFixed(1)+' km'):'Calculando';}
function draw(){
 ctx.clearRect(0,0,width,height);ctx.fillStyle='#121319';ctx.fillRect(0,0,width,height);if(!motion.valid||!state)return;
 const center=xy(motion.x,motion.y),scale=width/1000;ctx.save();ctx.translate(...center);ctx.rotate(motion.heading);ctx.translate(-center[0],-center[1]);
 if(rasterReady){const top=xy(-3000,3000);ctx.drawImage(raster,top[0],top[1],6000*scale,6000*scale);}
 const d=state.destination;
 if(route&&!route.error&&route.points&&route.points.length){
  ctx.lineJoin='round';ctx.lineCap='round';ctx.beginPath();route.points.forEach((p,i)=>{const v=xy(p[0],p[1]);i?ctx.lineTo(...v):ctx.moveTo(...v);});ctx.strokeStyle='#21102e';ctx.lineWidth=6;ctx.stroke();ctx.strokeStyle='#b36cff';ctx.lineWidth=3;ctx.stroke();
  if(d){const end=route.points[route.points.length-1];ctx.setLineDash([3,3]);ctx.beginPath();ctx.moveTo(...xy(end[0],end[1]));ctx.lineTo(...xy(d.x,d.y));ctx.stroke();ctx.setLineDash([]);}
 }
 if(d){const p=xy(d.x,d.y);ctx.fillStyle='#D4AF37';ctx.strokeStyle='#fff';ctx.lineWidth=1.5;ctx.beginPath();ctx.arc(...p,4,0,Math.PI*2);ctx.fill();ctx.stroke();}
 ctx.restore();compass.style.transform='rotate('+motion.heading+'rad)';
 // Keep distant job checkpoints visible at the edge, even outside the streets.
 if(d){const p=xy(d.x,d.y),dx=p[0]-center[0],dy=p[1]-center[1],c=Math.cos(motion.heading),s=Math.sin(motion.heading),x=center[0]+dx*c-dy*s,y=center[1]+dx*s+dy*c;
  if(x<7||x>width-7||y<12||y>height-29){const angle=Math.atan2(y-center[1],x-center[0]),tx=x-center[0],ty=y-center[1],k=Math.min((width/2-8)/Math.max(.001,Math.abs(tx)),(height*.53-29)/Math.max(.001,Math.abs(ty)),1);ctx.save();ctx.translate(center[0]+tx*k,center[1]+ty*k);ctx.rotate(angle+Math.PI/2);ctx.beginPath();ctx.moveTo(0,-4);ctx.lineTo(3,3);ctx.lineTo(-3,3);ctx.closePath();ctx.fillStyle='#D4AF37';ctx.fill();ctx.restore();}
 }
 ctx.save();ctx.translate(...center);ctx.beginPath();ctx.moveTo(0,-7);ctx.lineTo(5,6);ctx.lineTo(0,3);ctx.lineTo(-5,6);ctx.closePath();ctx.lineWidth=3;ctx.strokeStyle='#101116';ctx.stroke();ctx.fillStyle='#fff';ctx.fill();ctx.restore();
}
window.VerticeMiniState=function(s){state=s;motion.set(s);if(!motion.valid){service.cancel();route=null;window.VerticeMiniPause();draw();return;}active=true;
 const d=s.destination,nextKey=d?`${d.x},${d.y},${d.z||0}`:'';
 if(!d){if(key)service.cancel();route=null;last=null;key='';}
 else {const now=Date.now(),changed=key!==nextKey,elapsed=last?now-last.time:Infinity;if(changed||!last||(elapsed>1200&&Math.hypot(s.x-last.x,s.y-last.y)>60)||elapsed>6000){if(changed)route=null;key=nextKey;last={x:s.x,y:s.y,time:now};service.calculate({x:s.x,y:s.y,z:s.z},d);}}
 labels();schedule();};
window.VerticeMiniPause=function(){active=false;cancelAnimationFrame(animation);animation=0;previousTime=0;};
function resize(){ratio=Math.min(2,window.devicePixelRatio||1);width=document.documentElement.clientWidth;height=document.documentElement.clientHeight;canvas.width=width*ratio;canvas.height=height*ratio;ctx.setTransform(ratio,0,0,ratio,0,0);schedule();}
map.onload=()=>{const c=raster.getContext('2d');c.filter='invert(1) brightness(.85)';c.drawImage(map,0,0,1536,1536);c.filter='none';rasterReady=true;schedule();};map.src='map.svg';
canvas.onclick=()=>{if(window.AndroidMini)AndroidMini.openMap();};window.addEventListener('resize',resize);resize();
})();
