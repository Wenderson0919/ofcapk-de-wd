(function(root){'use strict';
 const MAX=1000000000;
 const integer=(v,fallback=0)=>Number.isInteger(v)&&v>=0&&v<=MAX?v:fallback;
 function valid(board){return Array.isArray(board)&&board.length===9&&board.every(x=>Number.isInteger(x)&&x>=0&&x<6);}
 function symbol(random){const n=Number(random());return Number.isFinite(n)?Math.min(5,Math.max(0,Math.floor(n*6))):0;}
 function board(random=Math.random){return Array.from({length:9},()=>symbol(random));}
 function evaluate(values){if(!valid(values))return {gain:0,matched:[],full:false,lines:0};const full=values.every(x=>x===values[0]);if(full)return {gain:500,matched:[0,1,2,3,4,5,6,7,8],full:true,lines:6};const matched=new Set();let lines=0;for(const line of [[0,1,2],[3,4,5],[6,7,8],[0,3,6],[1,4,7],[2,5,8]]){if(values[line[0]]===values[line[1]]&&values[line[1]]===values[line[2]]){lines++;line.forEach(i=>matched.add(i));}}return {gain:lines*30,matched:[...matched],full:false,lines};}
 function restore(raw){const s=raw&&typeof raw==='object'?raw:{};return {version:2,board:valid(s.board)?s.board.slice():[0,1,2,3,4,5,1,2,3],score:integer(s.score),best:s.version===2?integer(s.best):0,spins:s.version===2?integer(s.spins):0,gain:s.version===2?Math.min(500,integer(s.gain)):0};}
 function spin(raw,random=Math.random){const previous=restore(raw),values=board(random),result=evaluate(values);return {...result,state:{version:2,board:values,score:Math.min(MAX,previous.score+result.gain),best:Math.max(previous.best,result.gain),spins:Math.min(MAX,previous.spins+1),gain:result.gain}};}
 const api={symbol,board,valid,evaluate,restore,spin};if(typeof module==='object'&&module.exports)module.exports=api;else root.TigreCore=api;
})(this);
