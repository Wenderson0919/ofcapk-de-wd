(function(root){'use strict';
const excluded=[20,22,36];
function normalize(rows){const seen=new Set();return (rows||[]).filter(r=>Number.isInteger(r.id)&&r.id>=0&&r.id<37&&!excluded.includes(r.id)&&!seen.has(r.id)&&seen.add(r.id)&&Number.isInteger(r.min)&&Number.isInteger(r.max)&&r.min<=r.max&&r.min>=0&&r.max<=1000).map(r=>({...r,value:clamp(r.value,r),defaultValue:clamp(r.defaultValue,r)}));}
function clamp(v,r){return Math.max(r.min,Math.min(r.max,Math.round(Number(v)||0)));}
function draft(rows){return Object.fromEntries(rows.map(r=>[r.id,r.value]));}
function diff(rows,values){return rows.filter(r=>clamp(values[r.id],r)!==r.value).map(r=>({id:r.id,value:clamp(values[r.id],r)}));}
function reset(rows){return Object.fromEntries(rows.map(r=>[r.id,r.defaultValue]));}
const presets={performance:{0:0,1:50,2:45,5:0,7:0},balanced:{0:1,1:65,2:70,5:1,7:1},quality:{0:3,1:100,2:100,5:2,7:3}};
function preset(rows,values,name){const next={...values};rows.forEach(r=>{if(Object.hasOwnProperty.call(presets[name]||{},r.id))next[r.id]=clamp(presets[name][r.id],r);});return next;}
const api={normalize,clamp,draft,diff,reset,preset};if(typeof module==='object')module.exports=api;else root.SettingsCore=api;
})(this);
