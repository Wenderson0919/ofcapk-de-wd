(function (root) {
  'use strict';
  const valid = p => p && Number.isFinite(p.x) && Number.isFinite(p.y) && Math.abs(p.x) <= 3000 && Math.abs(p.y) <= 3000;
  const api = {
    valid,
    project: p => valid(p) ? {x:(p.x+3000)/6000,y:(3000-p.y)/6000} : null,
    unproject: (x,y) => Number.isFinite(x)&&Number.isFinite(y)&&x>=0&&x<=1&&y>=0&&y<=1 ? {x:x*6000-3000,y:3000-y*6000} : null,
    distance: (a,b) => valid(a)&&valid(b)?Math.hypot(a.x-b.x,a.y-b.y):null,
    zoom: n => Math.max(.7,Math.min(5,Number.isFinite(n)?n:1)),
    points: (input,limit=100) => {
      if(!Array.isArray(input))return [];
      const seen=new Set();return input.filter(p=>p&&typeof p.id==='string'&&p.id.length<=80&&typeof p.name==='string'&&p.name.trim()&&p.name.length<=48&&valid(p)&&!seen.has(p.id)&&seen.add(p.id)).slice(0,Math.min(1000,Math.max(0,limit))).map(p=>({id:p.id,name:p.name.trim(),x:p.x,y:p.y,...(Number.isFinite(p.z)?{z:p.z}:{}),...(typeof p.category==='string'?{category:p.category.slice(0,48)}:{})}));
    }
  };
  if(typeof module!=='undefined'&&module.exports)module.exports=api;else root.MapCore=api;
})(typeof window==='undefined'?globalThis:window);
