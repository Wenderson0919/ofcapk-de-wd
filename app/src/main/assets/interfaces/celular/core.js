(function(root){'use strict';
function calculate(raw){const s=String(raw).replace(/\s/g,'').replace(/×/g,'*').replace(/÷/g,'/');if(!s||s.length>80)throw Error('Digite uma conta.');let at=0;
 function factor(){if(s[at]==='+'){at++;return factor();}if(s[at]==='-'){at++;return -factor();}if(s[at]==='('){at++;const v=expr();if(s[at++]!==')')throw Error('Confira os parênteses.');return v;}const m=s.slice(at).match(/^(?:\d+(?:\.\d*)?|\.\d+)/);if(!m)throw Error('Conta inválida.');at+=m[0].length;return Number(m[0]);}
 function term(){let v=factor();while(s[at]==='*'||s[at]==='/'){const op=s[at++],n=factor();if(op==='/'&&n===0)throw Error('Não é possível dividir por zero.');v=op==='*'?v*n:v/n;}return v;}
 function expr(){let v=term();while(s[at]==='+'||s[at]==='-'){const op=s[at++],n=term();v=op==='+'?v+n:v-n;}return v;}
 const value=expr();if(at!==s.length||!Number.isFinite(value))throw Error('Conta inválida.');return Number(value.toPrecision(12)).toString();}
function encode(text){return Array.from(new TextEncoder().encode(text),b=>b.toString(16).padStart(2,'0')).join('');}
function decode(hex){if(!/^(?:[0-9a-f]{2})*$/i.test(hex))return '';return new TextDecoder().decode(new Uint8Array((hex.match(/../g)||[]).map(b=>parseInt(b,16))));}
function parts(text){const hex=encode(String(text).trim());if(!hex||hex.length>240)throw Error('Use uma mensagem um pouco menor.');return hex.match(/.{1,80}/g);}
function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
const api={calculate,encode,decode,parts,esc};if(typeof module==='object')module.exports=api;else root.PhoneCore=api;
})(this);
