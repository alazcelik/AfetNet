#pragma once
// The chat page the node serves over Wi-Fi (for iPhones and any phone
// without the Android app). One file: HTML + CSS + JavaScript.
// It polls GET /state every 2 s and sends command lines with POST /cmd,
// the same lines the Android app sends over Bluetooth (see node.h).

const char page[] PROGMEM = R"HTML(<!doctype html>
<html lang="tr"><head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="apple-mobile-web-app-capable" content="yes">
<title>AfetNet</title>
<style>
:root{--bg:#0e1621;--card:#17212b;--in:#182533;--out:#2b5278;--acc:#5288c1;--tx:#fff;--mut:#7f91a4}
*{box-sizing:border-box;margin:0}
body{font:16px -apple-system,system-ui,sans-serif;background:var(--bg);color:var(--tx);max-width:560px;margin:auto;height:100dvh;display:flex;flex-direction:column}
header{padding:12px 16px;background:var(--card);display:flex;align-items:center;gap:12px}
header b{font-size:18px}header small{display:block;color:var(--mut);font-size:13px}
#back{display:none;background:none;border:0;color:var(--tx);font-size:22px}
main{flex:1;overflow-y:auto;padding:8px}
.row{display:flex;align-items:center;gap:12px;padding:10px;border-radius:12px;background:var(--card);margin-bottom:6px}
.av{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;font-weight:600;flex:none}
.row>div:not(.av){min-width:0;flex:1}.row small{color:var(--mut);display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.b{max-width:80%;padding:6px 10px;border-radius:14px;margin:4px 0;background:var(--in);word-wrap:break-word;width:fit-content}
.b.me{background:var(--out);margin-left:auto}.b i{display:block;font-style:normal;font-size:13px;color:#6ab3f3}
.b small{float:right;margin:6px 0 0 10px;color:#9fb3c8;font-size:12px}.b small.ok{color:#4fc3f7}
footer{display:flex;gap:8px;padding:8px;background:var(--card)}
input,select{flex:1;min-width:0;padding:10px 14px;border-radius:20px;border:0;background:#202b36;color:var(--tx);font-size:16px}
button{border:0;border-radius:20px;background:var(--acc);color:#fff;padding:10px 16px;font-size:15px}
nav{display:flex;background:var(--card)}nav button{flex:1;background:none;border-radius:0;color:var(--mut)}nav button.on{color:var(--acc)}
.card{background:var(--card);border-radius:12px;padding:14px;margin-bottom:10px}.card p{color:var(--mut);font-size:13px;margin:6px 0}
#toast{position:fixed;left:50%;bottom:90px;transform:translateX(-50%);background:#000c;padding:8px 14px;border-radius:16px;display:none}
.warn{color:#ff8a65}
</style></head><body>
<header><button id="back" onclick="closeRoom()">&larr;</button><div><b id="title">Chats</b><small id="sub">connecting...</small></div></header>
<main id="main"></main>
<footer id="composer" style="display:none"><input id="msg" maxlength="140" placeholder="Message" onkeydown="if(event.key=='Enter')send()"><button onclick="send()">&#10148;</button></footer>
<nav id="nav"><button class="on" onclick="tab('chats',this)">Chats</button><button onclick="tab('nodes',this)">Nodes</button><button onclick="tab('me',this)">Settings</button></nav>
<div id="toast"></div>
<script>
let me={},peers={},acks=new Set(),reads=new Set(),readSent=new Set(),msgs=[],view='chats',room=null,extraRooms=[];
const $=id=>document.getElementById(id);
const esc=s=>String(s).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
const colors=['#e17076','#7bc862','#e5ca77','#65aadd','#a695e7','#ee7aae','#6ec9cb','#faa774'];
const color=s=>colors[[...s].reduce((a,c)=>a+c.charCodeAt(0),0)%colors.length];
const split=(l,n)=>{const p=l.split('|');return p.slice(0,n-1).concat([p.slice(n-1).join('|')])};
function toast(t){const e=$('toast');e.textContent=t;e.style.display='block';clearTimeout(e.t);e.t=setTimeout(()=>e.style.display='none',2500)}
async function cmd(line){try{const r=await fetch('/cmd',{method:'POST',body:line});const t=await r.text();if(!r.ok)toast(t.replace('ERR|',''));return r.ok}catch(e){toast('No connection to node');return false}}
async function poll(){
 try{const t=await (await fetch('/state',{cache:'no-store'})).text();
  peers={};acks=new Set();reads=new Set();msgs=[];
  for(const l of t.split('\n')){
   if(l.startsWith('M|')){const p=l.split('|');me={id:p[1],nick:p[2],pwr:+p[3],sent:p[4],heard:p[5],rssi:p[6],snr:p[7]}}
   else if(l.startsWith('P|')){const p=l.split('|');peers[p[1]]={id:p[1],nick:p[2],rssi:+p[3],snr:+p[4],age:+p[5]}}
   else if(l.startsWith('K|'))acks.add(l.slice(2));
   else if(l.startsWith('R|'))reads.add(l.slice(2));
   else if(l.startsWith('A1|')){const p=split(l,6);msgs.push({src:p[1],id:p[2],room:p[3],nick:p[4],text:p[5]})}}
  $('sub').textContent=room?roomSub(room):'Node '+me.id+' · '+me.pwr+' dBm';render()}
 catch(e){$('sub').textContent='Reconnecting...'}}
function roomOf(m){if(m.room.startsWith('@'))return m.src==me.id?m.room:'@'+m.src;return m.room}
function roomName(r){if(r=='*')return 'Mesh Chat';if(r.startsWith('@')){const p=peers[r.slice(1)];return p?p.nick:'Node '+r.slice(1)}return r}
function roomSub(r){if(r.startsWith('@')){const p=peers[r.slice(1)];return p?('RSSI '+p.rssi+' · SNR '+p.snr):'direct message'}return r=='*'?'everyone in range':'public group'}
function ago(s){return s<60?s+'s ago':s<3600?Math.floor(s/60)+'m ago':Math.floor(s/3600)+'h ago'}
function render(){
 const m=$('main');
 if(room){const list=msgs.filter(x=>roomOf(x)==room);const atBottom=m.scrollHeight-m.scrollTop-m.clientHeight<60;
  let readUpTo=-1;list.forEach((x,i)=>{if(x.src==me.id&&reads.has(x.id))readUpTo=i});
  const inc=list.filter(x=>x.src!=me.id).pop();if(room.startsWith('@')&&inc&&!readSent.has(inc.id)&&!document.hidden){readSent.add(inc.id);cmd('READ|'+inc.id)}
  m.innerHTML=list.map((x,i)=>{const mine=x.src==me.id;const tick=mine?(i<=readUpTo?'<small class="ok">✓✓</small>':acks.has(x.id)?'<small>✓✓</small>':'<small>✓</small>'):'';
   return '<div class="b'+(mine?' me':'')+'">'+(mine?'':'<i style="color:'+color(x.src)+'">'+esc(x.nick||'Node '+x.src)+' · '+x.src+'</i>')+esc(x.text)+tick+'</div>'}).join('')||'<p class="card">No messages yet.</p>';
  if(atBottom)m.scrollTop=m.scrollHeight;return}
 if(view=='chats'){const rooms=['*',...extraRooms];msgs.forEach(x=>{const r=roomOf(x);if(!rooms.includes(r))rooms.push(r)});
  m.innerHTML='<div class="row" onclick="newRoom()"><div class="av" style="background:#2b5278">+</div><div><b>New group or DM</b><small>#name or a 4-character node ID</small></div></div>'+
   rooms.map(r=>{const last=msgs.filter(x=>roomOf(x)==r).pop();const n=roomName(r);
    return '<div class="row" onclick="openRoom(\''+esc(r)+'\')"><div class="av" style="background:'+color(r)+'">'+(r=='*'?'\u{1F310}':esc([...n.replace('#','')][0]||'?'))+'</div><div><b>'+esc(n)+'</b><small>'+(last?esc((last.nick||last.src)+': '+last.text):'no messages')+'</small></div></div>'}).join('')}
 else if(view=='nodes'){const list=Object.values(peers).sort((a,b)=>a.age-b.age);
  m.innerHTML='<div class="card"><button onclick="scan()">Scan nearby nodes</button><p>Nodes answer within a second. Tap a node to message it.</p></div>'+
   (list.map(p=>'<div class="row" onclick="openRoom(\'@'+p.id+'\')"><div class="av" style="background:'+color(p.id)+'">'+esc([...p.nick][0])+'</div><div><b>'+esc(p.nick)+' · '+p.id+'</b><small>RSSI '+p.rssi+' dBm · SNR '+p.snr+' · '+ago(p.age)+'</small></div></div>').join('')||'<p class="card">No nodes heard yet. Try Scan.</p>')}
 else if(!$('nick')){m.innerHTML='<div class="card"><b>Name</b><p>Shown next to your messages.</p><div style="display:flex;gap:8px"><input id="nick" maxlength="20" value="'+esc(me.nick||'')+'"><button onclick="cmd(\'NICK|\'+$(\'nick\').value).then(ok=>ok&&toast(\'Saved\'))">Save</button></div></div>'+
   '<div class="card"><b>Transmit power: <span id="pv">'+me.pwr+'</span> dBm</b><input id="pwr" type="range" min="-9" max="22" value="'+me.pwr+'" oninput="pv.textContent=this.value;pw.style.display=this.value>14?\'block\':\'none\'" style="width:100%;margin:10px 0"><p id="pw" class="warn" style="display:'+(me.pwr>14?'block':'none')+'">Above 14 dBm: over the legal limit, and the node may reset on USB power.</p><button onclick="cmd(\'PWR|\'+$(\'pwr\').value).then(ok=>ok&&toast(\'Saved\'))">Save power</button></div>'+
   '<div class="card"><b>Node '+me.id+'</b><p>Sent '+me.sent+' · Heard '+me.heard+' · Last RSSI '+me.rssi+' · SNR '+me.snr+'</p><p>Messages are not encrypted: any LoRa receiver nearby can read them.</p></div>'}}
function tab(v,b){view=v;$('sub').textContent='Node '+me.id+' \u00b7 '+me.pwr+' dBm';document.querySelectorAll('nav button').forEach(x=>x.classList.toggle('on',x==b));$('title').textContent=b.textContent;$('main').innerHTML='';render()}
function openRoom(r){room=r;$('title').textContent=roomName(r);$('sub').textContent=roomSub(r);$('back').style.display='block';$('composer').style.display='flex';$('nav').style.display='none';render();$('main').scrollTop=1e9}
function closeRoom(){room=null;$('back').style.display='none';$('composer').style.display='none';$('nav').style.display='flex';$('title').textContent='Chats';$('sub').textContent='Node '+me.id+' \u00b7 '+me.pwr+' dBm';view='chats';document.querySelectorAll('nav button').forEach((x,i)=>x.classList.toggle('on',i==0));render()}
function newRoom(){let r=(prompt('Group (#name) or node ID (4 characters):')||'').trim();if(!r)return;
 if(/^[0-9a-fA-F]{4}$/.test(r))r='@'+r.toUpperCase();else if(!r.startsWith('#'))r='#'+r;
 if(r.length>21||r.includes('|'))return toast('Too long');if(!extraRooms.includes(r))extraRooms.push(r);openRoom(r)}
async function send(){const t=$('msg').value.trim();if(!t)return;if(await cmd('SEND|'+room+'|'+t)){$('msg').value='';poll()}}
async function scan(){if(await cmd('SCAN'))toast('Scanning...');setTimeout(poll,1500)}
poll();setInterval(poll,2000);
</script></body></html>)HTML";
