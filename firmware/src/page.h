#pragma once

const char page[] PROGMEM = R"HTML(<!doctype html>
<html lang="en" data-theme="dark">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<title>AfetNet</title>
<style>
:root{
  --bg:#0e1621;--card:#17212b;--card2:#202b36;--text:#f5f5f5;--muted:#7f91a4;
  --accent:#5288c1;--accent2:#2b5278;--mine:#2b5278;--theirs:#182533;
  --border:#101921;--nav:rgba(23,33,43,.92);--ok:#4fae4e;--warn:#e5a00d;
}
[data-theme="light"]{
  --bg:#eef2f5;--card:#ffffff;--card2:#f4f4f5;--text:#111b21;--muted:#667781;
  --accent:#3390ec;--accent2:#e3f2fd;--mine:#eeffde;--theirs:#ffffff;
  --border:#e6e6e6;--nav:rgba(255,255,255,.94);--ok:#2e7d32;--warn:#d97706;
}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
body{margin:0;background:var(--bg);color:var(--text);font:15px/1.35 -apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;height:100dvh;overflow:hidden;display:flex;flex-direction:column}
.app{max-width:520px;width:100%;height:100%;margin:auto;position:relative;display:flex;flex-direction:column;background:var(--bg)}
header{background:var(--card);padding:12px 16px;display:flex;align-items:center;gap:12px;border-bottom:1px solid var(--border);min-height:58px}
header h1{font-size:19px;margin:0;font-weight:600;flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
header small{display:block;font-size:12px;color:var(--muted);font-weight:400}
.icon-btn{background:var(--card2);color:var(--text);border:0;width:36px;height:36px;border-radius:50%;font-size:16px;cursor:pointer;display:grid;place-items:center}
.view{flex:1;overflow-y:auto;padding:10px 12px 92px;display:none}
.view.active{display:block}
.search{width:100%;background:var(--card2);color:var(--text);border:0;border-radius:20px;padding:10px 16px;font:inherit;margin-bottom:10px;outline:none}
.card{background:var(--card);border-radius:16px;overflow:hidden;margin-bottom:12px}
.row{display:flex;align-items:center;gap:12px;padding:12px 14px;cursor:pointer;border-bottom:1px solid var(--border);background:transparent;border-left:0;border-right:0;border-top:0;width:100%;text-align:left;color:inherit;font:inherit}
.row:last-child{border-bottom:0}
.row:active{background:var(--card2)}
.av{width:46px;height:46px;border-radius:50%;background:var(--accent);color:#fff;font-weight:700;font-size:17px;display:grid;place-items:center;flex-shrink:0}
.info{flex:1;min-width:0}
.info b{display:block;font-size:15px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.info span{display:block;font-size:13px;color:var(--muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;margin-top:2px}
.meta{text-align:right;font-size:12px;color:var(--muted);flex-shrink:0}
.lq{font-size:11px;padding:2px 7px;border-radius:10px;background:var(--card2);display:inline-block;margin-top:3px}
.lq.good{color:var(--ok)}.lq.mid{color:var(--warn)}.lq.bad{color:#e53935}
.sec-title{font-size:13px;color:var(--accent);font-weight:600;padding:12px 14px 4px}
.fab{position:absolute;right:18px;bottom:84px;width:54px;height:54px;border-radius:50%;background:var(--accent);color:#fff;border:0;font-size:26px;box-shadow:0 4px 14px rgba(0,0,0,.35);cursor:pointer;display:grid;place-items:center}
/* Floating Telegram bottom pill nav */
nav{position:absolute;left:14px;right:14px;bottom:12px;background:var(--nav);backdrop-filter:blur(12px);border-radius:28px;display:flex;padding:6px;box-shadow:0 4px 20px rgba(0,0,0,.35);border:1px solid var(--border)}
nav button{flex:1;background:transparent;border:0;color:var(--muted);padding:7px 4px;border-radius:22px;font:11px/1.2 inherit;cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:3px}
nav button.active{background:var(--card2);color:var(--accent);font-weight:600}
nav svg{width:21px;height:21px;fill:currentColor}
/* Chat room overlay */
#chatroom{position:absolute;inset:0;background:var(--bg);display:none;flex-direction:column;z-index:20}
#chatroom.open{display:flex}
#msgs{flex:1;overflow-y:auto;padding:12px;display:flex;flex-direction:column;gap:6px}
.bubble{background:var(--theirs);padding:8px 12px;border-radius:14px 14px 14px 4px;max-width:82%;align-self:flex-start;box-shadow:0 1px 2px rgba(0,0,0,.18);word-break:break-word}
.bubble.mine{background:var(--mine);align-self:flex-end;border-radius:14px 14px 4px 14px}
.bubble .who{font-size:12px;font-weight:600;color:var(--accent);margin-bottom:2px}
.bubble .foot{font-size:11px;color:var(--muted);text-align:right;margin-top:3px;display:flex;justify-content:flex-end;gap:4px;align-items:center}
.chk.ack{color:#4fc3f7;font-weight:700}
.bar{background:var(--card);padding:8px 10px;display:flex;gap:8px;align-items:center;border-top:1px solid var(--border)}
.bar input{flex:1;background:var(--card2);color:var(--text);border:0;border-radius:20px;padding:10px 14px;font:inherit;outline:none}
.bar button{background:var(--accent);color:#fff;border:0;border-radius:50%;width:40px;height:40px;font-size:17px;cursor:pointer;flex-shrink:0}
.bar button:disabled{opacity:.45}
.toast{text-align:center;font-size:12px;color:var(--warn);padding:4px;min-height:18px}
/* Settings & Profile controls */
.field{padding:12px 14px;border-bottom:1px solid var(--border)}
.field:last-child{border-bottom:0}
.field label{display:flex;justify-content:space-between;font-size:14px;margin-bottom:8px}
.field input[type=range]{width:100%;accent-color:var(--accent)}
.field select,.field input[type=text]{width:100%;background:var(--card2);color:var(--text);border:0;border-radius:12px;padding:10px 12px;font:inherit}
.btn{width:100%;background:var(--accent);color:#fff;border:0;border-radius:14px;padding:12px;font:600 15px inherit;cursor:pointer;margin-top:6px}
.btn.sec{background:var(--card2);color:var(--text)}
.profile-top{text-align:center;padding:20px 14px}
.profile-top .av{width:76px;height:76px;font-size:28px;margin:0 auto 10px}
</style>
</head>
<body>
<div class="app">
  <header>
    <h1 id="hdrTitle">AfetNet<small id="hdrSub">Connecting…</small></h1>
    <button class="icon-btn" id="themeBtn" title="Toggle theme">◐</button>
  </header>

  <!-- CHATS TAB -->
  <div id="v-chats" class="view active">
    <input class="search" id="chatSearch" placeholder="Search chats…">
    <div class="card" id="chatList"></div>
    <button class="fab" id="newChatBtn" title="New Group / Node">+</button>
  </div>

  <!-- CONTACTS TAB -->
  <div id="v-contacts" class="view">
    <div class="card">
      <button class="row" id="scanBtn">
        <div class="av" style="background:#3390ec">📡</div>
        <div class="info"><b>Scan Nearby Nodes</b><span id="scanSub">Tap to ping nodes in range</span></div>
      </button>
      <button class="row" id="addIdBtn">
        <div class="av" style="background:#4fae4e">＋</div>
        <div class="info"><b>Add Node by ID</b><span>Enter 4-digit hex ID manually</span></div>
      </button>
    </div>
    <div class="card">
      <div class="sec-title">Detected Nodes (by last seen)</div>
      <div id="peerList"></div>
    </div>
  </div>

  <!-- SETTINGS TAB -->
  <div id="v-settings" class="view">
    <div class="card">
      <div class="sec-title">LoRa Radio Settings</div>
      <div class="field">
        <label><span>TX Power (SX1262)</span><b id="pwrVal">10 dBm</b></label>
        <input type="range" id="pwrRange" min="-9" max="22" step="1" value="10">
        <small style="color:var(--muted);display:block;margin-top:4px">0–14 dBm: normal/legal · 15–22 dBm: max ~1W (needs 470µF cap)</small>
      </div>
      <div class="field">
        <label><span>Radio Preset (must match on all nodes)</span></label>
        <select id="preSel">
          <option value="0">Fast · SF7 / 250 kHz (short range, quick)</option>
          <option value="1">Balanced · SF9 / 125 kHz (default)</option>
          <option value="2">Long Range · SF11 / 125 kHz (slow, max range)</option>
        </select>
      </div>
      <div class="field">
        <button class="btn" id="saveCfgBtn">Save & Apply Radio Settings</button>
        <div class="toast" id="cfgToast"></div>
      </div>
    </div>
    <div class="card">
      <div class="sec-title">Appearance</div>
      <button class="row" id="themeRow">
        <div class="av" style="background:#f59e0b">◐</div>
        <div class="info"><b>Dark / Light Mode</b><span id="themeLabel">Dark</span></div>
      </button>
    </div>
  </div>

  <!-- PROFILE TAB -->
  <div id="v-profile" class="view">
    <div class="card profile-top">
      <div class="av" id="profAv">AN</div>
      <h2 id="profName" style="margin:0 0 4px;font-size:20px">Node</h2>
      <small id="profId" style="color:var(--muted)">ID: ----</small>
    </div>
    <div class="card">
      <div class="field">
        <label><span>Nickname (saved to node)</span></label>
        <input type="text" id="nickIn" maxlength="20" placeholder="Enter your nickname">
        <button class="btn" id="saveNickBtn">Save Nickname</button>
      </div>
    </div>
    <div class="card">
      <div class="sec-title">Node Telemetry</div>
      <div class="field" id="statsBox" style="font-size:14px;color:var(--muted)">Loading…</div>
    </div>
  </div>

  <!-- FLOATING BOTTOM NAV -->
  <nav>
    <button class="active" data-tab="chats"><svg viewBox="0 0 24 24"><path d="M20 2H4a2 2 0 0 0-2 2v18l4-4h14a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2z"/></svg>Chats</button>
    <button data-tab="contacts"><svg viewBox="0 0 24 24"><path d="M12 12a5 5 0 1 0-5-5 5 5 0 0 0 5 5zm0 2c-4.4 0-8 2.2-8 5v1h16v-1c0-2.8-3.6-5-8-5z"/></svg>Contacts</button>
    <button data-tab="settings"><svg viewBox="0 0 24 24"><path d="M19.4 13a7.7 7.7 0 0 0 0-2l2.1-1.6-2-3.5-2.5 1a7.4 7.4 0 0 0-1.7-1L14.9 3h-4l-.4 2.9a7.4 7.4 0 0 0-1.7 1l-2.5-1-2 3.5L6.4 11a7.7 7.7 0 0 0 0 2l-2.1 1.6 2 3.5 2.5-1a7.4 7.4 0 0 0 1.7 1l.4 2.9h4l.4-2.9a7.4 7.4 0 0 0 1.7-1l2.5 1 2-3.5zM12 15.5A3.5 3.5 0 1 1 15.5 12 3.5 3.5 0 0 1 12 15.5z"/></svg>Settings</button>
    <button data-tab="profile"><svg viewBox="0 0 24 24"><path d="M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm0 4a3 3 0 1 1-3 3 3 3 0 0 1 3-3zm0 14.2a7.2 7.2 0 0 1-6-3.2c.03-2 4-3.1 6-3.1s5.97 1.1 6 3.1a7.2 7.2 0 0 1-6 3.2z"/></svg>Profile</button>
  </nav>

  <!-- CHAT OVERLAY -->
  <div id="chatroom">
    <header>
      <button class="icon-btn" id="backBtn">←</button>
      <h1 id="roomTitle">Mesh<small id="roomSub"></small></h1>
    </header>
    <div id="msgs"></div>
    <div class="toast" id="chatToast"></div>
    <form class="bar" id="sendForm">
      <input id="msgIn" autocomplete="off" placeholder="Message" maxlength="140">
      <button id="sendBtn" type="submit">➤</button>
    </form>
  </div>
</div>

<script>
const $ = s => document.querySelector(s);
let node='', nick='', room='*', online=false, busy=false, cfgLoaded=false;
let messages=[], peers=[], acks=new Set(), rooms=new Set(['*','~']);

// Theme
function setTheme(t){
  document.documentElement.dataset.theme=t;
  localStorage.setItem('afet-theme',t);
  $('#themeLabel').textContent=t==='dark'?'Dark':'Light';
}
setTheme(localStorage.getItem('afet-theme')||'dark');
const toggleTheme=()=>setTheme(document.documentElement.dataset.theme==='dark'?'light':'dark');
$('#themeBtn').onclick=toggleTheme;
$('#themeRow').onclick=toggleTheme;

// Tabs
document.querySelectorAll('nav button').forEach(b=>b.onclick=()=>{
  document.querySelectorAll('nav button').forEach(x=>x.classList.remove('active'));
  document.querySelectorAll('.view').forEach(v=>v.classList.remove('active'));
  b.classList.add('active');
  $('#v-'+b.dataset.tab).classList.add('active');
  const titles={chats:'AfetNet',contacts:'Contacts',settings:'Settings',profile:'Profile'};
  $('#hdrTitle').childNodes[0].textContent=titles[b.dataset.tab];
});

function roomLabel(r){
  if(r==='*') return 'Mesh Chat';
  if(r==='~') return 'Local Hotspot';
  if(r.startsWith('@')){
    const p=peers.find(x=>x.id===r.slice(1));
    return p ? p.nick+' ('+p.id+')' : 'Node '+r.slice(1);
  }
  return r;
}

function lqInfo(rssi, snr){
  const r=Number(rssi), s=Number(snr);
  if(r>-85 && s>2) return {cls:'good', txt:`▂▄▆█ ${r}dBm`};
  if(r>-108 && s>-5) return {cls:'mid', txt:`▂▄▆ ${r}dBm`};
  return {cls:'bad', txt:`▂▄ ${r}dBm`};
}

function openRoom(r){
  rooms.add(r); room=r;
  $('#chatroom').classList.add('open');
  $('#chatToast').textContent='';
  renderChat();
}
$('#backBtn').onclick=()=>$('#chatroom').classList.remove('open');

$('#newChatBtn').onclick=()=>{
  const v=prompt('Enter #group name or 4-digit Node ID:');
  if(!v) return;
  const s=v.trim();
  if(/^[A-Fa-f0-9]{4}$/.test(s) && s.toUpperCase()!==node) openRoom('@'+s.toUpperCase());
  else if(s.startsWith('#') && s.length>1 && !s.includes('|')) openRoom(s);
  else if(!s.includes('|')) openRoom('#'+s);
};

$('#addIdBtn').onclick=()=>{
  const id=prompt('Enter 4-digit hex Node ID:')?.trim().toUpperCase();
  if(id && /^[A-F0-9]{4}$/.test(id) && id!==node) openRoom('@'+id);
  else if(id) alert('Invalid 4-digit hex ID');
};

$('#scanBtn').onclick=async()=>{
  $('#scanSub').textContent='Pinging nearby nodes…';
  try{
    const r=await fetch('/scan',{method:'POST'});
    $('#scanSub').textContent=r.ok?'Scan sent! Waiting for replies…':'Radio busy, try again';
  }catch{$('#scanSub').textContent='Offline'}
  setTimeout(()=>$('#scanSub').textContent='Tap to ping nodes in range',3000);
};

$('#pwrRange').oninput=()=>$('#pwrVal').textContent=$('#pwrRange').value+' dBm';

$('#saveCfgBtn').onclick=async()=>{
  const pwr=$('#pwrRange').value, pre=$('#preSel').value;
  $('#cfgToast').textContent='Applying…';
  try{
    const r=await fetch(`/config?pwr=${pwr}&pre=${pre}`,{method:'POST'});
    $('#cfgToast').textContent=r.ok?'Saved & applied!':'Failed';
  }catch{$('#cfgToast').textContent='Connection error'}
  setTimeout(()=>$('#cfgToast').textContent='',2500);
};

$('#saveNickBtn').onclick=async()=>{
  const v=$('#nickIn').value.trim().replaceAll('|','');
  if(!v) return;
  nick=v;
  await fetch('/config?nick='+encodeURIComponent(nick),{method:'POST'});
  renderAll();
};

$('#chatSearch').oninput=renderChats;

function renderChats(){
  const q=$('#chatSearch').value.trim().toLowerCase();
  const list=$('#chatList');
  list.replaceChildren();
  for(const r of rooms){
    const title=roomLabel(r);
    if(q && !title.toLowerCase().includes(q)) continue;
    const last=messages.filter(m=>m.r===r).pop();
    const btn=document.createElement('button');
    btn.className='row';
    btn.onclick=()=>openRoom(r);
    btn.innerHTML=`<div class="av">${r==='*'?'🌐':r==='~'?'📶':r[0]==='@'?r.slice(1,3):'#'}</div>
      <div class="info"><b></b><span></span></div>`;
    btn.querySelector('b').textContent=title;
    btn.querySelector('span').textContent=last ? `${last.user}: ${last.body}` : 'No messages yet';
    list.append(btn);
  }
}

function renderPeers(){
  const list=$('#peerList');
  list.replaceChildren();
  const sorted=[...peers].sort((a,b)=>a.age-b.age);
  if(!sorted.length){
    list.innerHTML='<div class="field" style="color:var(--muted);text-align:center">No nodes detected yet. Tap Scan above.</div>';
    return;
  }
  for(const p of sorted){
    const lq=lqInfo(p.rssi,p.snr);
    const ago=p.age<60?`${p.age}s ago`:`${Math.floor(p.age/60)}m ago`;
    const btn=document.createElement('button');
    btn.className='row';
    btn.onclick=()=>openRoom('@'+p.id);
    btn.innerHTML=`<div class="av">${p.nick.slice(0,2).toUpperCase()}</div>
      <div class="info"><b></b><span></span></div>
      <div class="meta"><div>${ago}</div><div class="lq ${lq.cls}">${lq.txt}</div></div>`;
    btn.querySelector('b').textContent=`${p.nick} · ${p.id}`;
    btn.querySelector('span').textContent=`SNR ${p.snr} dB · Tap to DM`;
    list.append(btn);
  }
}

function renderChat(){
  $('#roomTitle').childNodes[0].textContent=roomLabel(room);
  let sub=online ? `Node ${node}` : 'Reconnecting…';
  if(room.startsWith('@')){
    const p=peers.find(x=>x.id===room.slice(1));
    if(p) sub=`RSSI ${p.rssi} dBm · SNR ${p.snr} dB`;
  }
  $('#roomSub').textContent=sub;
  const box=$('#msgs');
  box.replaceChildren();
  for(const m of messages.filter(x=>x.r===room)){
    const mine=m.source===node;
    const div=document.createElement('div');
    div.className='bubble'+(mine?' mine':'');
    if(!mine){
      const w=document.createElement('div');
      w.className='who'; w.textContent=`${m.user} · ${m.source}`;
      div.append(w);
    }
    const body=document.createElement('div');
    body.textContent=m.body;
    div.append(body);
    if(mine){
      const f=document.createElement('div');
      f.className='foot';
      const isDm=room.startsWith('@');
      const isAcked=acks.has(m.id);
      f.innerHTML=`<span class="chk ${isAcked?'ack':''}">${isDm?(isAcked?'✓✓':'✓'):'✓'}</span>`;
      div.append(f);
    }
    box.append(div);
  }
  box.scrollTop=box.scrollHeight;
}

function renderAll(){
  renderChats();
  renderPeers();
  if($('#chatroom').classList.contains('open')) renderChat();
  $('#profName').textContent=nick||('Node '+node);
  $('#profAv').textContent=(nick||node||'AN').slice(0,2).toUpperCase();
  $('#profId').textContent='Node ID: '+node;
}

$('#sendForm').onsubmit=async e=>{
  e.preventDefault();
  const body=$('#msgIn').value.trim();
  if(!body || busy || !online) return;
  const sender=nick||('Node-'+node);
  busy=true; $('#sendBtn').disabled=true;
  $('#chatToast').textContent='Sending…';
  try{
    const r=await fetch('/send?node='+node,{method:'POST',body:[room,sender,body].join('|')});
    const txt=await r.text();
    if(!r.ok) throw Error(txt);
    $('#msgIn').value='';
    $('#chatToast').textContent='';
    mergeLine(txt);
    renderAll();
  }catch(err){$('#chatToast').textContent=err.message}
  busy=false; $('#sendBtn').disabled=false;
};

function mergeLine(line){
  const [,source,id,target,user,...rest]=line.split('|');
  if(!id || messages.some(m=>m.id===id && m.source===source)) return false;
  const r=target.startsWith('@') && source!==node ? '@'+source : target;
  rooms.add(r);
  messages.push({source,id,r,user,body:rest.join('|')});
  if(messages.length>200) messages=messages.slice(-200);
  return true;
}

async function sync(){
  try{
    const r=await fetch('/state',{cache:'no-store'});
    if(!r.ok) throw Error();
    const lines=(await r.text()).trim().split('\n');
    const newPeers=[];
    for(const l of lines){
      if(l.startsWith('M|')){
        const [,id,n,pwr,pre,sent,heard,rssi,snr]=l.split('|');
        node=id;
        if(!cfgLoaded){
          nick=n||''; $('#nickIn').value=nick;
          $('#pwrRange').value=pwr; $('#pwrVal').textContent=pwr+' dBm';
          $('#preSel').value=pre;
          cfgLoaded=true;
        }
        $('#hdrSub').textContent=`Node ${id} · ${pwr} dBm`;
        $('#statsBox').textContent=`Sent: ${sent} · Heard: ${heard} · Last RSSI: ${rssi} dBm · SNR: ${snr} dB`;
      } else if(l.startsWith('P|')){
        const [,id,n,rssi,snr,age]=l.split('|');
        newPeers.push({id,nick:n,rssi,snr,age:Number(age)});
      } else if(l.startsWith('K|')){
        acks.add(l.slice(2));
      } else if(l.startsWith('A1|')){
        mergeLine(l);
      }
    }
    peers=newPeers;
    online=true;
    renderAll();
  }catch{
    online=false;
    $('#hdrSub').textContent='Reconnecting…';
  }
  setTimeout(sync,1500);
}
sync();
</script>
</body>
</html>)HTML";
