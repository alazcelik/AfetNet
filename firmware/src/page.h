const char page[] PROGMEM = R"HTML(<!doctype html>
<html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>AfetNet · Chats</title>
<style>
*{box-sizing:border-box}
body{margin:0;background:#e1eae7;color:#173934;font:16px system-ui}
main{max-width:1080px;height:100vh;height:100dvh;margin:auto;background:white;display:grid;grid-template-columns:32% 1fr}
aside,section{min-width:0;display:flex;flex-direction:column;overflow:hidden}
header{background:#075e54;color:white;padding:16px;display:flex;align-items:center;gap:12px;min-height:84px}
h1{font-size:21px;margin:0;overflow-wrap:anywhere}
small{display:block;opacity:.8;font-size:13px}
button,input{font:inherit;border:0;border-radius:24px;padding:11px 16px}
button{cursor:pointer;background:#087b67;color:white}
button:disabled{opacity:.55}
header button{background:#ffffff24;margin-left:auto}
nav{overflow:auto}
nav button{width:100%;display:flex;align-items:center;gap:12px;text-align:left;background:white;color:inherit;border-radius:0;border-bottom:1px solid #eef2f1;padding:16px}
nav button:hover,nav .active{background:#e5f6ef}
i{background:#ccece2;color:#086555;border-radius:50%;padding:10px;min-width:42px;text-align:center;font-style:normal}
span,nav small{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
nav small{margin-top:4px}
footer,form{display:flex;padding:12px;gap:8px;background:#f2f6f5}
footer button,input{flex:1;min-width:0}
section{background:radial-gradient(#d5dfd9 1px, transparent 1px) 0 0/16px 16px,#edf1eb}
article{overflow:auto;flex:1;padding:18px}
p{background:white;padding:10px 14px;width:fit-content;max-width:84%;border-radius:3px 15px 15px;margin:8px 0;box-shadow:0 1px 2px #1434;overflow-wrap:anywhere}
p small{color:#006453;font-weight:600;margin-bottom:4px}
.mine{margin-left:auto;background:#cefacf;border-radius:15px 3px 15px 15px}
output,article>small{text-align:center;padding:8px;font-size:14px}
output:empty,#back{display:none}
@media(max-width:680px){
main{grid-template-columns:100%}
main:not(.open) section,.open aside{display:none}
#back{display:block;margin:0}
}
</style>
<main>
<aside>
<header><div><h1>AfetNet</h1><small id="status">Connecting…</small></div><button id="name">Join</button></header>
<nav></nav>
<footer><button id="direct">+ Node</button><button id="group">+ Group</button></footer>
</aside>
<section>
<header><button id="back" aria-label="All chats">←</button><div><h1 id="title">Mesh</h1><small id="detail"></small></div></header>
<article></article>
<output role="status"></output>
<form><input required autocomplete="off" placeholder="Message" aria-label="Message"><button disabled>Send</button></form>
</section></main>
<script>
const $ = selector => document.querySelector(selector)
const log = $('article'), input = $('input'), notice = $('output')
let node='', room='*', nick='', messages=[], online=false, busy=false
const rooms = new Set(['*','~'])
const bytes = s => new TextEncoder().encode(s).length
function element(tag,text){
  const e=document.createElement(tag)
  e.textContent=text
  return e
}
function label(r){
  if(r==='*') return 'Mesh'
  if(r==='~') return 'Local · '+node
  return r.startsWith('@') ? 'Node '+r.slice(1) : r
}
function chooseName(){
  const value=prompt('Your nickname (20 bytes max)',nick)?.trim()
  if(!value) return
  if(bytes(value)>20 || value.includes('|')) return alert('Use a shorter name without |')
  nick=value
  $('#name').textContent=nick
  render()
}
$('#name').onclick=chooseName
const drafts = new Map()
function openRoom(r){
  if(busy) return
  drafts.set(room,input.value)
  input.value=drafts.get(r)||''
  rooms.add(r)
  room=r
  $('main').classList.add('open')
  notice.textContent=''
  render()
}
$('#back').onclick=()=>$('main').classList.remove('open')
$('#direct').onclick=()=>{
  const id=prompt('Other node ID from its hotspot name')?.trim().toUpperCase()
  if(id && /^[A-F0-9]{4}$/.test(id) && id!==node) openRoom('@'+id)
  else if(id) alert('Enter another four-digit hexadecimal node ID')
}
$('#group').onclick=()=>{
  const name=prompt('Shared group name')?.trim()
  if(name && bytes(name)<=20 && !name.includes('|')) openRoom('#'+name)
  else if(name) alert('Use up to 20 bytes without |')
}
function render(){
  $('#title').textContent=label(room)
  $('#detail').textContent=online ? node+' · '+(room==='~'?'This hotspot only':room.startsWith('@')?'Shared inbox · unencrypted':'Public radio chat') : 'Reconnecting…'
  $('form button').disabled=!online || busy
  $('nav').replaceChildren()
  for(const r of rooms){
    const button=element('button','')
    const last=messages.filter(m=>m.r===r).pop()
    const title=element('span',label(r))
    title.append(element('small',last ? last.user+' · '+last.body : r==='~'?'Only on this hotspot':'Start a conversation'))
    button.append(element('i',r[0]),title)
    button.onclick=()=>openRoom(r)
    if(r===room) button.className='active'
    $('nav').append(button)
  }
  log.replaceChildren()
  for(const m of messages.filter(m=>m.r===room)){
    const bubble=element('p','')
    if(m.source===node && m.user===nick) bubble.className='mine'
    bubble.append(element('small',m.user+' · '+m.source),m.body)
    log.append(bubble)
  }
  if(!log.childElementCount) log.append(element('small','No messages yet'))
  log.scrollTop=log.scrollHeight
}
function merge(lines){
  let changed=false
  for(const line of lines){
    const [,source,id,target,user,...body]=line.split('|')
    if(!id || messages.some(m=>m.id===id && m.source===source)) continue
    const r=target.startsWith('@') && source!==node ? '@'+source : target
    rooms.add(r)
    messages.push({line,source,id,r,user,body:body.join('|')})
    changed=true
  }
  if(changed){
    messages=messages.slice(-200)
    try{localStorage.setItem('afet-'+node,JSON.stringify(messages.map(m=>m.line)))}
    catch{notice.textContent='Browser history unavailable'}
    render()
  }
}
async function sync(){
  try{
    const res=await fetch('/history',{cache:'no-store'})
    if(!res.ok) throw Error()
    const [header,...lines]=(await res.text()).split('\n')
    const id=header.slice(0,4)
    if(!/^[A-F0-9]{4}$/.test(id)) throw Error()
    if(node && id!==node) return location.reload()
    if(!node){
      node=id
      try{merge(JSON.parse(localStorage.getItem('afet-'+node)||'[]'))}catch{}
      chooseName()
    }
    $('#status').textContent='Node '+header
    if(!online){ online=true; render() }
    merge(lines)
  }catch{
    $('#status').textContent='Reconnecting…'
    if(online){online=false;render()}
  }
  setTimeout(sync,2000)
}
$('form').onsubmit=async e=>{
  e.preventDefault()
  if(!nick) chooseName()
  const body=input.value.trim()
  if(!nick || !body || busy || !online) return
  if(bytes(body)>140){notice.textContent='Use up to 140 UTF-8 bytes';return}
  busy=true
  input.disabled=true
  $('form button').disabled=true
  notice.textContent='Sending…'
  try{
    const res=await fetch('/send?node='+node,{method:'POST',body:[room,nick,body].join('|')})
    const line=await res.text()
    if(!res.ok) throw Error(line)
    notice.textContent=''
    merge([line])
    input.value=''
  }catch(error){notice.textContent=error.message}
  busy=false
  input.disabled=false
  $('form button').disabled=!online
  input.focus()
}
sync()
</script></html>)HTML";
