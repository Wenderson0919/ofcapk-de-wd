(function(root){'use strict';
function delta(a,b){return Math.atan2(Math.sin(b-a),Math.cos(b-a));}
class Motion{
 constructor(){this.valid=false;this.x=0;this.y=0;this.heading=0;this.target=null;}
 set(s){if(!s||![s.x,s.y,s.heading].every(Number.isFinite)){this.valid=false;this.target=null;return;}this.target={x:s.x,y:s.y,heading:s.heading};if(!this.valid||Math.hypot(s.x-this.x,s.y-this.y)>250){this.x=s.x;this.y=s.y;this.heading=s.heading;}this.valid=true;}
 step(ms){if(!this.valid||!this.target)return false;const t=this.target,dt=Math.max(0,Math.min(80,ms)),p=1-Math.exp(-dt/65),h=1-Math.exp(-dt/75);this.x+=(t.x-this.x)*p;this.y+=(t.y-this.y)*p;this.heading+=delta(this.heading,t.heading)*h;const moving=Math.hypot(t.x-this.x,t.y-this.y)>.02||Math.abs(delta(this.heading,t.heading))>.0003;if(!moving){this.x=t.x;this.y=t.y;this.heading=t.heading;}return moving;}
}
if(typeof module==='object')module.exports=Motion;else root.VerticeMiniMotion=Motion;
})(this);
